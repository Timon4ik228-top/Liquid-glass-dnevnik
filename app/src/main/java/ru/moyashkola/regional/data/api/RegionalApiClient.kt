package ru.moyashkola.regional.data.api

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ru.moyashkola.regional.data.model.GradeEntry
import ru.moyashkola.regional.data.model.HomeworkItem
import ru.moyashkola.regional.data.model.LessonItem
import ru.moyashkola.regional.data.model.RegionConfig
import ru.moyashkola.regional.data.model.StudentProfile
import ru.moyashkola.regional.data.model.UserSession
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.util.concurrent.TimeUnit

/**
 * Клиент «Госуслуги. Моя школа» (www.gosuslugi.ru/school) — те же запросы, что делает веб-версия
 * под сессией самого пользователя (cookie после входа через ЕСИА). Только чтение.
 *
 *   GET  /api/myschool/v2/auth/student?role=STUDENT   → ученики аккаунта
 *   GET  /api/myschool/v1/current_year                → текущий учебный год
 *   POST /api/myschool/v1/datamart                    → [{student_id, interval_id, obj_type}, ...]
 *        obj_type: student_classes (interval = год), student_lessons / student_homeworks_materials /
 *        student_marks (interval = «НННГГГГ»: ISO-неделя + год; ДЗ — по неделе срока сдачи)
 *
 * Формат запросов подтверждён журналом работающего приложения и открытым клиентом
 * OpenSchool-Bridge (https://github.com/Xomel45/OpenSchool-Bridge).
 */
class RegionalApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)   // редирект на страницу входа = сессия не принята
        .build()

    private val gson = Gson()

    class StudentLiveData(
        val lessons: List<LessonItem> = emptyList(),
        val grades: List<GradeEntry> = emptyList(),
        val homeworks: List<HomeworkItem> = emptyList()
    )

    data class LiveSyncResult(
        val connected: Boolean,
        val userFullName: String? = null,
        val students: List<StudentProfile> = emptyList(),
        /** keyed by StudentProfile.id */
        val liveData: Map<String, StudentLiveData> = emptyMap(),
        val statusMessage: String = ""
    )

    private class Reply(val code: Int, val json: JsonElement?, val error: String)

    /* ---------------------------------------------------------------- */
    /*  Transport                                                        */
    /* ---------------------------------------------------------------- */

    private fun call(path: String, cookies: String, body: String? = null): Reply {
        val builder = Request.Builder()
            .url(BASE + path)
            .header("Accept", "application/json")
            .header("Accept-Language", "ru-RU,ru;q=0.9")
            .header("User-Agent", USER_AGENT)
            .header("Referer", "$BASE/school/feed")
            .header("Origin", BASE)
        if (cookies.isNotBlank()) builder.header("Cookie", cookies)
        if (body != null) builder.post(body.toRequestBody("application/json".toMediaType()))

        return try {
            client.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val code = resp.code
                if (code in 300..399) return Reply(code, null, "HTTP $code — нужен вход")
                if (code == 401 || code == 403) {
                    return Reply(code, null, "HTTP $code — сессия не принята (или доступ закрыт для вашей сети/страны)")
                }
                if (code !in 200..299) return Reply(code, null, "HTTP $code ${text.take(80)}")
                val t = text.trimStart()
                if (t.startsWith("{") || t.startsWith("[")) Reply(code, gson.fromJson(text, JsonElement::class.java), "")
                else Reply(code, null, "ответ не JSON")
            }
        } catch (e: Exception) {
            Reply(0, null, e.javaClass.simpleName)
        }
    }

    /** Проверка: принимает ли портал cookies этой сессии. */
    suspend fun checkSession(cookies: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (cookies.isBlank()) return@withContext false to "cookies пустые"
        val r = call("/api/myschool/v2/auth/student?role=STUDENT", cookies)
        if (r.json != null && r.json.isJsonArray) true to "" else false to r.error.ifBlank { "пустой ответ" }
    }

    /* ---------------------------------------------------------------- */
    /*  Sync                                                             */
    /* ---------------------------------------------------------------- */

    suspend fun syncWithRegionalApi(
        region: RegionConfig,
        session: UserSession
    ): LiveSyncResult = withContext(Dispatchers.IO) {
        val cookies = session.cookies
        val notes = mutableListOf<String>()

        // 1) ученики (ученик — STUDENT; родитель — PARENT)
        val studentRows = mutableListOf<JsonObject>()
        for (role in listOf("STUDENT", "PARENT")) {
            val r = call("/api/myschool/v2/auth/student?role=$role", cookies)
            val arr = r.json?.takeIf { it.isJsonArray }?.asJsonArray
            if (arr == null) {
                if (role == "STUDENT") notes += "список учеников: ${r.error.ifBlank { "пустой ответ" }}"
                continue
            }
            arr.forEach { if (it.isJsonObject) studentRows += it.asJsonObject }
            if (studentRows.isNotEmpty()) break
        }
        if (studentRows.isEmpty()) {
            return@withContext LiveSyncResult(
                connected = false,
                statusMessage = "Вход выполнен, но «Госуслуги. Моя школа» не вернула учеников " +
                    "(${notes.distinct().joinToString("; ").ifBlank { "у аккаунта нет привязанного ученика" }}). " +
                    "Войдите заново: меню → Выйти."
            )
        }

        // 2) учебный год
        val today = LocalDate.now()
        val yearReply = call("/api/myschool/v1/current_year", cookies)
        val year = yearReply.json?.takeIf { it.isJsonObject }?.asJsonObject?.str("current_year")?.toIntOrNull()
            ?: today.year

        val students = mutableListOf<StudentProfile>()
        val liveData = mutableMapOf<String, StudentLiveData>()

        studentRows.take(5).forEachIndexed { idx, row ->
            val sid = row.str("student_id")
            if (sid.isBlank()) return@forEachIndexed

            val queries = buildQueries(sid, year, today)
            val items = datamart(queries, cookies, notes)

            val classRow = items.firstRowOf("student_classes")
            val className = (classRow?.str("class_num").orEmpty() + classRow?.str("class_letter").orEmpty())
                .ifBlank { classRow?.str("short_name").orEmpty() }
                .ifBlank { "—" }

            val marks = items.rowsOf("student_marks")
                .distinctBy { it.str("marks_id").ifBlank { it.toString() } }
                .mapNotNull { markToGrade(it) }
                .sortedByDescending { it.date }
            val marksByLesson = items.rowsOf("student_marks")
                .groupBy { it.str("lesson_id") }
                .mapValues { (_, rows) -> rows.mapNotNull { markToGrade(it) } }

            val homeworks = items.rowsOf("student_homeworks_materials")
                .distinctBy { it.str("homeworks_id") }
                .mapNotNull { hwToItem(it) }
                .sortedBy { it.dueDate }
            val hwByIssueLesson = items.rowsOf("student_homeworks_materials")
                .distinctBy { it.str("homeworks_id") }
                .filter { it.str("issue_lesson_id").isNotBlank() }
                .groupBy { it.str("issue_lesson_id") }

            val lessonRows = items.rowsOf("student_lessons")
                .distinctBy { it.str("lesson_id") }
                .sortedBy { it.str("start_datetime") }
            val lessons = lessonRows
                .groupBy { parseDate(it.str("start_datetime")) }
                .flatMap { (date, rows) ->
                    if (date == null) return@flatMap emptyList<LessonItem>()
                    rows.mapIndexed { i, r ->
                        val lid = r.str("lesson_id")
                        val subjectName = r.str("subject_name").ifBlank { "Урок" }
                        val subjectId = r.str("subject_id").ifBlank { subjectName }
                        LessonItem(
                            id = lid,
                            number = i + 1,
                            subjectId = subjectId,
                            subjectName = subjectName,
                            teacherName = listOf("lastname", "firstname", "patronymic")
                                .map { r.str(it) }.filter { it.isNotBlank() }.joinToString(" "),
                            room = r.str("room").takeIf { it != "-" }.orEmpty(),
                            startTime = parseTime(r.str("start_datetime")),
                            endTime = parseTime(r.str("end_datetime")),
                            date = date,
                            topic = r.str("theme"),
                            grades = marksByLesson[lid].orEmpty(),
                            homework = hwByIssueLesson[lid]?.firstNotNullOfOrNull { hwToItem(it) }
                        )
                    }
                }

            if (lessons.isEmpty()) notes += "уроков в расписании нет (±2 недели)"

            val fn = row.str("student_first_name").titleCase().ifBlank { "Ученик" }
            val ln = row.str("student_last_name").titleCase()
            val mn = row.str("student_middle_name").titleCase()
            val avg = weighted(marks)

            students += StudentProfile(
                id = sid,
                firstName = fn,
                lastName = ln,
                patronymic = mn,
                className = className,
                schoolName = region.systemName,
                birthDate = row.str("student_birth_date"),
                averageGrade = avg,
                classRank = 0,
                classSize = 0,
                avatarInitials = "${fn.take(1)}${ln.take(1)}".uppercase().ifBlank { "УЧ" },
                accentSeed = idx
            )
            liveData[sid] = StudentLiveData(lessons = lessons, grades = marks, homeworks = homeworks)
        }

        if (students.isEmpty()) {
            return@withContext LiveSyncResult(connected = false, statusMessage = "Список учеников пуст.")
        }

        val lessonsTotal = liveData.values.sumOf { it.lessons.size }
        val gradesTotal = liveData.values.sumOf { it.grades.size }
        val hwTotal = liveData.values.sumOf { it.homeworks.size }
        val extra = if (notes.isNotEmpty()) " Замечания: ${notes.distinct().joinToString("; ")}." else ""
        LiveSyncResult(
            connected = true,
            userFullName = students.first().let { listOf(it.lastName, it.firstName, it.patronymic).filter(String::isNotBlank).joinToString(" ") },
            students = students,
            liveData = liveData,
            statusMessage = "Подключено к ${region.systemName}: уроков $lessonsTotal, оценок $gradesTotal, заданий $hwTotal.$extra"
        )
    }

    /* ---------------------------------------------------------------- */
    /*  datamart                                                         */
    /* ---------------------------------------------------------------- */

    private class Query(val studentId: String, val intervalId: String, val objType: String)

    private fun weekInterval(date: LocalDate): String {
        val week = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        val year = date.get(IsoFields.WEEK_BASED_YEAR)
        return "%02d%d".format(week, year)
    }

    private fun buildQueries(studentId: String, year: Int, today: LocalDate): List<Query> {
        val monday = today.with(DayOfWeek.MONDAY)
        val q = LinkedHashSet<Pair<String, String>>()   // (obj_type, interval)
        q += "student_classes" to year.toString()
        // расписание: неделя назад … две вперёд
        for (w in -1..2) q += "student_lessons" to weekInterval(monday.plusWeeks(w.toLong()))
        // ДЗ: интервал = неделя срока сдачи
        for (w in -1..3) q += "student_homeworks_materials" to weekInterval(monday.plusWeeks(w.toLong()))
        // оценки: с 1 сентября учебного года по текущую неделю
        val schoolYearStart = LocalDate.of(if (today.monthValue >= 9) today.year else today.year - 1, 9, 1)
        var w = schoolYearStart.with(DayOfWeek.MONDAY)
        var guard = 0
        while (!w.isAfter(monday) && guard++ < 45) {
            q += "student_marks" to weekInterval(w)
            w = w.plusWeeks(1)
        }
        return q.map { (type, interval) -> Query(studentId, interval, type) }
    }

    private suspend fun datamart(queries: List<Query>, cookies: String, notes: MutableList<String>): List<JsonObject> {
        val out = mutableListOf<JsonObject>()
        for (chunk in queries.chunked(8)) {
            val body = JsonArray().apply {
                chunk.forEach { qq ->
                    add(JsonObject().apply {
                        addProperty("interval_id", qq.intervalId)
                        addProperty("obj_type", qq.objType)
                        addProperty("student_id", qq.studentId)
                    })
                }
            }.toString()

            var reply = call("/api/myschool/v1/datamart", cookies, body)
            // 202 = данные ещё собираются: повторяем запрос, пока не придут строки
            var tries = 0
            while (reply.code == 202 && tries < 3 && reply.json.rowsCount() == 0) {
                delay(1200)
                reply = call("/api/myschool/v1/datamart", cookies, body)
                tries++
            }
            val arr = reply.json?.takeIf { it.isJsonArray }?.asJsonArray
            if (arr == null) {
                notes += "datamart: ${reply.error.ifBlank { "пустой ответ" }}"
                continue
            }
            arr.forEach { if (it.isJsonObject) out += it.asJsonObject }
        }
        return out
    }

    private fun JsonElement?.rowsCount(): Int {
        val arr = this?.takeIf { it.isJsonArray }?.asJsonArray ?: return 0
        return arr.sumOf { el ->
            if (!el.isJsonObject) 0 else (el.asJsonObject.get("data")?.takeIf { it.isJsonArray }?.asJsonArray?.size() ?: 0)
        }
    }

    private fun List<JsonObject>.rowsOf(objType: String): List<JsonObject> =
        filter { it.str("obj_type") == objType }
            .flatMap { item ->
                item.get("data")?.takeIf { it.isJsonArray }?.asJsonArray
                    ?.mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject }
                    .orEmpty()
            }

    private fun List<JsonObject>.firstRowOf(objType: String): JsonObject? = rowsOf(objType).firstOrNull()

    /* ---------------------------------------------------------------- */
    /*  Mapping                                                          */
    /* ---------------------------------------------------------------- */

    private fun markToGrade(o: JsonObject): GradeEntry? {
        val value = o.str("mark_value1").trim().toIntOrNull() ?: return null
        if (value !in 1..5) return null
        val date = parseDate(o.str("mark_date")) ?: return null
        val subjectName = o.str("subject_name").ifBlank { "Предмет" }
        return GradeEntry(
            id = "mk_${o.str("marks_id").ifBlank { "${date}_${subjectName.hashCode()}_$value" }}",
            subjectId = o.str("subject_id").ifBlank { subjectName },
            subjectName = subjectName,
            value = value.coerceAtLeast(2),
            weight = o.str("weight").toDoubleOrNull()?.toInt()?.coerceIn(1, 5) ?: 1,
            date = date,
            workType = o.str("work_name").ifBlank { o.str("work_type_description") }.ifBlank { "Оценка" },
            comment = o.str("comment"),
            isPoint = false
        )
    }

    private fun hwToItem(o: JsonObject): HomeworkItem? {
        val due = parseDate(o.str("plan_ready_date")) ?: parseDate(o.str("issue_date")) ?: return null
        val subjectName = o.str("subject_name").ifBlank { "Предмет" }
        return HomeworkItem(
            id = "hw_${o.str("homeworks_id").ifBlank { "${due}_${subjectName.hashCode()}" }}",
            subjectId = o.str("subject_id").ifBlank { subjectName },
            subjectName = subjectName,
            dueDate = due,
            assignedDate = parseDate(o.str("issue_date")) ?: due,
            description = o.str("description").ifBlank { "Без описания" }
        )
    }

    private fun weighted(grades: List<GradeEntry>): Double {
        val w = grades.sumOf { it.weight }
        return if (w == 0) 0.0 else grades.sumOf { it.value * it.weight }.toDouble() / w
    }

    private fun String.titleCase(): String =
        lowercase().split("-").joinToString("-") { part -> part.replaceFirstChar { it.uppercase() } }

    private fun parseDate(raw: String): LocalDate? = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()

    private fun parseTime(raw: String): String = TIME.find(raw)?.value.orEmpty()

    private fun JsonObject.str(key: String): String {
        val el = get(key) ?: return ""
        return if (el.isJsonNull) "" else runCatching { el.asString }.getOrDefault("")
    }

    companion object {
        private const val BASE = "https://www.gosuslugi.ru"
        private const val USER_AGENT = "MoyaShkolaDnevnik/2.4 (Android; read-only client)"
        private val TIME = Regex("\\d{2}:\\d{2}")
    }
}
