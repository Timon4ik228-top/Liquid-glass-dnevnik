package ru.moyashkola.regional.data.api

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.moyashkola.regional.data.model.GradeEntry
import ru.moyashkola.regional.data.model.HomeworkItem
import ru.moyashkola.regional.data.model.LessonItem
import ru.moyashkola.regional.data.model.RegionConfig
import ru.moyashkola.regional.data.model.StudentProfile
import ru.moyashkola.regional.data.model.UserSession
import java.net.URI
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Клиент мобильного API «Моя Школа» (family/mobile/v1) — тот же, что использует официальное
 * приложение. Схема запросов, заголовки и адреса взяты из открытой библиотеки OctoDiary
 * (https://github.com/OctoDiary, MIT):
 *
 *   1. GET {school}/acl/api/users/profile_info              → id профиля (profile-id)
 *   2. GET {schoolApi}/family/mobile/v1/profile             → ребёнок: id, contingent_guid, класс, школа
 *   3. GET {events}/api/eventcalendar/v1/api/events         → расписание (+ оценки и ДЗ к урокам)
 *   4. GET {schoolApi}/family/mobile/v1/marks               → оценки за период
 *   5. GET {schoolApi}/family/mobile/v1/homeworks/short     → домашние задания
 *
 * Токен — значение cookie aupd_token, полученное после входа через ЕСИА.
 * Для Московской области адреса известны точно; для остальных регионов выполняется
 * попытка по адресу портала региона, а при неудаче в статусе показывается, какой запрос не прошёл.
 */
class RegionalApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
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

    private class Reply(val json: JsonElement?, val error: String)

    private class Hosts(val profileInfo: String, val schoolApi: String, val events: String)

    private fun hostsFor(region: RegionConfig): List<Hosts> {
        if (region.id == "mosreg") {
            return listOf(
                Hosts(
                    profileInfo = "https://myschool.mosreg.ru/acl/api/users/profile_info",
                    schoolApi = "https://api.myschool.mosreg.ru",
                    events = "https://authedu.mosreg.ru"
                )
            )
        }
        val base = region.apiBaseUrl.trimEnd('/')
        val host = runCatching { URI(base).host }.getOrNull().orEmpty()
        return buildList {
            add(Hosts("$base/acl/api/users/profile_info", "$base/api", base))
            if (host.isNotBlank()) add(Hosts("$base/acl/api/users/profile_info", "https://api.$host", base))
        }
    }

    private fun tokenOf(session: UserSession): String {
        if (session.accessToken.isNotBlank()) return session.accessToken
        return TOKEN_COOKIE.find(session.cookies)?.groupValues?.get(2).orEmpty()
    }

    private fun get(url: String, session: UserSession, extra: Map<String, String> = emptyMap()): Reply {
        val parsed = url.toHttpUrlOrNull() ?: return Reply(null, "неверный адрес")
        val token = tokenOf(session)
        val builder = Request.Builder()
            .url(parsed)
            .header("Accept", "application/json, text/plain, */*")
            .header("Accept-Language", "ru-RU,ru;q=0.8,en-US;q=0.5,en;q=0.3")
            .header("User-Agent", USER_AGENT)
            .header("x-mes-subsystem", "familymp")
            .header("client-type", "diary-mobile")
        if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
            builder.header("Auth-Token", token)
        }
        val cookie = buildString {
            if (token.isNotBlank()) append("aupdtoken=$token; aupd_token=$token")
            if (session.cookies.isNotBlank()) {
                if (isNotEmpty()) append("; ")
                append(session.cookies)
            }
        }
        if (cookie.isNotBlank()) builder.header("Cookie", cookie)
        extra.forEach { (k, v) -> builder.header(k, v) }

        return try {
            client.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return Reply(null, "HTTP ${resp.code}")
                val t = body.trimStart()
                if (t.startsWith("{") || t.startsWith("[")) Reply(gson.fromJson(body, JsonElement::class.java), "")
                else Reply(null, "ответ не JSON")
            }
        } catch (e: Exception) {
            Reply(null, e.javaClass.simpleName)
        }
    }

    suspend fun syncWithRegionalApi(
        region: RegionConfig,
        session: UserSession
    ): LiveSyncResult = withContext(Dispatchers.IO) {
        val notes = mutableListOf<String>()
        val token = tokenOf(session)
        if (token.isBlank()) notes += "токен aupd_token не найден в cookies входа"

        var chosen: Hosts? = null
        var profileId = ""
        var family: JsonObject? = null

        for (hosts in hostsFor(region)) {
            // 1) profile-id
            val info = get(hosts.profileInfo, session, mapOf("partner-source-id" to "MOBILE"))
            var pid = ""
            val infoJson = info.json
            if (infoJson != null && infoJson.isJsonArray) {
                val arr = infoJson.asJsonArray
                val preferred = arr.firstOrNull {
                    it.isJsonObject && it.asJsonObject.str("type").lowercase() in setOf("parent", "student")
                } ?: arr.firstOrNull()
                pid = preferred?.takeIf { it.isJsonObject }?.asJsonObject?.str("id").orEmpty()
            } else {
                notes += "profile_info: ${info.error}"
            }

            // 2) family profile
            val headers = if (pid.isNotBlank()) mapOf("profile-id" to pid) else emptyMap()
            val prof = get("${hosts.schoolApi}/family/mobile/v1/profile", session, headers)
            val profJson = prof.json
            if (profJson != null && profJson.isJsonObject) {
                chosen = hosts
                profileId = pid
                family = profJson.asJsonObject
                break
            } else {
                notes += "family/profile: ${prof.error}"
            }
        }

        if (chosen == null || family == null) {
            return@withContext LiveSyncResult(
                connected = false,
                statusMessage = "Вход через ЕСИА выполнен, но данные ${region.systemName} не получены " +
                    "(${notes.distinct().joinToString("; ")}). Откройте портал региона во встроенном браузере."
            )
        }

        val hostsOk: Hosts = chosen
        val familyOk: JsonObject = family
        val mesRole = familyOk.getAsJsonObject("profile")?.str("type").orEmpty().ifBlank { "parent" }
        val headers: Map<String, String> =
            if (profileId.isNotBlank()) mapOf("profile-id" to profileId) else emptyMap()
        val profileObj = familyOk.getAsJsonObject("profile")
        val userName = listOf("last_name", "first_name", "middle_name")
            .mapNotNull { profileObj?.str(it)?.takeIf(String::isNotBlank) }
            .joinToString(" ")
            .ifBlank { session.userFullName }

        // children (a student account sees itself as the only "child" in some regions)
        val childArray: JsonArray = familyOk.getAsJsonArray("children") ?: JsonArray()
        val students = mutableListOf<StudentProfile>()
        val liveData = mutableMapOf<String, StudentLiveData>()

        val today = LocalDate.now()
        childArray.take(5).forEachIndexed { idx, el ->
            if (!el.isJsonObject) return@forEachIndexed
            val c = el.asJsonObject
            val studentId = c.str("id")
            val guid = c.str("contingent_guid").ifBlank { c.str("contract_id") }
            val fn = c.str("first_name").ifBlank { "Ученик" }
            val ln = c.str("last_name")
            val mn = c.str("middle_name")

            // 3) schedule + 4) marks + 5) homeworks
            val lessonsAndEmbedded = fetchEvents(hostsOk.events, guid, mesRole, headers, session, today, notes)
            val marks = fetchMarks(hostsOk.schoolApi, studentId, headers, session, today, notes)
            val short = fetchHomeworks(hostsOk.schoolApi, studentId, headers, session, today, notes)

            val grades = (marks.ifEmpty { lessonsAndEmbedded.grades }).sortedByDescending { it.date }
            val homeworks = short.ifEmpty { lessonsAndEmbedded.homeworks }
            val avg = weighted(grades)

            val sid = studentId.ifBlank { "live_$idx" }
            students += StudentProfile(
                id = sid,
                firstName = fn,
                lastName = ln,
                patronymic = mn,
                className = c.str("class_name").ifBlank { "—" },
                schoolName = c.getAsJsonObject("school")?.let { it.str("short_name").ifBlank { it.str("name") } }
                    ?.ifBlank { null } ?: region.systemName,
                birthDate = c.str("birth_date"),
                averageGrade = avg,
                classRank = 0,
                classSize = 0,
                avatarInitials = "${fn.take(1)}${ln.take(1)}".uppercase().ifBlank { "УЧ" },
                accentSeed = idx
            )
            liveData[sid] = StudentLiveData(
                lessons = lessonsAndEmbedded.lessons,
                grades = grades,
                homeworks = homeworks
            )
        }

        if (students.isEmpty()) {
            return@withContext LiveSyncResult(
                connected = false,
                statusMessage = "Профиль получен, но список учеников пуст (${notes.distinct().joinToString("; ").ifBlank { "нет детей в профиле" }})."
            )
        }

        val lessonsTotal = liveData.values.sumOf { it.lessons.size }
        val gradesTotal = liveData.values.sumOf { it.grades.size }
        val extra = if (notes.isNotEmpty()) " Замечания: ${notes.distinct().joinToString("; ")}." else ""
        LiveSyncResult(
            connected = true,
            userFullName = userName,
            students = students,
            liveData = liveData,
            statusMessage = "Подключено к ${region.systemName}: уроков $lessonsTotal, оценок $gradesTotal.$extra"
        )
    }

    /* ---------------------------------------------------------------- */

    private class EventsResult(
        val lessons: List<LessonItem>,
        val grades: List<GradeEntry>,
        val homeworks: List<HomeworkItem>
    )

    private fun fetchEvents(
        host: String, personId: String, role: String, headers: Map<String, String>,
        session: UserSession, today: LocalDate, notes: MutableList<String>
    ): EventsResult {
        if (personId.isBlank()) {
            notes += "нет person-id ученика"
            return EventsResult(emptyList(), emptyList(), emptyList())
        }
        val begin = today.minusDays(7)
        val end = today.plusDays(21)
        val url = "$host/api/eventcalendar/v1/api/events?person_ids=$personId&begin_date=$begin&end_date=$end" +
            "&expand=marks,homework,absence_reason_id,health_status,nonattendance_reason_id"
        val reply = get(url, session, headers + ("x-mes-role" to role))
        val root = reply.json?.takeIf { it.isJsonObject }?.asJsonObject
        val items = root?.getAsJsonArray("response")
        if (items == null) {
            notes += "расписание: ${reply.error.ifBlank { "пустой ответ" }}"
            return EventsResult(emptyList(), emptyList(), emptyList())
        }

        val lessons = mutableListOf<LessonItem>()
        val grades = mutableListOf<GradeEntry>()
        val homeworks = mutableListOf<HomeworkItem>()

        val byDate = items.mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject }
            .filter { it.str("subject_name").isNotBlank() || it.str("source").uppercase() in setOf("PLAN", "EJ") }
            .groupBy { parseDate(it.str("start_at")) }

        byDate.forEach { (date, dayItems) ->
            if (date == null) return@forEach
            dayItems.sortedBy { it.str("start_at") }.forEachIndexed { idx, e ->
                val id = e.str("id").ifBlank { "${date}_$idx" }
                val subjectName = e.str("subject_name").ifBlank { e.str("lesson_name") }.ifBlank { e.str("title") }.ifBlank { "Урок" }
                val subjectId = e.str("subject_id").ifBlank { subjectName }

                val lessonGrades = (e.getAsJsonArray("marks") ?: JsonArray()).mapNotNull { m ->
                    if (!m.isJsonObject) null else markToGrade(
                        m.asJsonObject, "ev_${id}_${m.asJsonObject.str("id")}", subjectId, subjectName, date
                    )
                }
                grades += lessonGrades

                val hwDescriptions = e.getAsJsonObject("homework")?.getAsJsonArray("descriptions")
                    ?.mapNotNull { d -> d.takeIf { !it.isJsonNull }?.asString?.takeIf(String::isNotBlank) }
                    .orEmpty()
                val hw = if (hwDescriptions.isNotEmpty()) HomeworkItem(
                    id = "hw_ev_$id",
                    subjectId = subjectId,
                    subjectName = subjectName,
                    dueDate = date,
                    assignedDate = date,
                    description = hwDescriptions.joinToString("\n")
                ) else null
                if (hw != null) homeworks += hw

                lessons += LessonItem(
                    id = "live_$id",
                    number = idx + 1,
                    subjectId = subjectId,
                    subjectName = subjectName,
                    teacherName = e.str("author_name"),
                    room = e.str("room_number").ifBlank { e.str("room_name") }.ifBlank { e.str("place_name") },
                    startTime = parseTime(e.str("start_at")),
                    endTime = parseTime(e.str("finish_at")),
                    date = date,
                    topic = e.str("lesson_theme"),
                    grades = lessonGrades,
                    homework = hw,
                    isCancelled = e.bool("cancelled"),
                    isReplaced = e.bool("replaced")
                )
            }
        }
        if (lessons.isEmpty()) notes += "расписание пусто за ${begin}…${end}"
        return EventsResult(lessons, grades, homeworks)
    }

    private fun fetchMarks(
        schoolApi: String, studentId: String, headers: Map<String, String>,
        session: UserSession, today: LocalDate, notes: MutableList<String>
    ): List<GradeEntry> {
        if (studentId.isBlank()) return emptyList()
        val url = "$schoolApi/family/mobile/v1/marks?student_id=$studentId&from=${today.minusDays(120)}&to=$today"
        val reply = get(url, session, headers)
        val payload = reply.json?.takeIf { it.isJsonObject }?.asJsonObject?.getAsJsonArray("payload")
        if (payload == null) {
            notes += "оценки: ${reply.error.ifBlank { "пустой ответ" }}"
            return emptyList()
        }
        return payload.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val date = parseDate(o.str("date")) ?: return@mapNotNull null
            val subjectName = o.str("subject_name").ifBlank { "Предмет" }
            markToGrade(o, "mk_${o.str("id")}", o.str("subject_id").ifBlank { subjectName }, subjectName, date)
        }
    }

    private fun fetchHomeworks(
        schoolApi: String, studentId: String, headers: Map<String, String>,
        session: UserSession, today: LocalDate, notes: MutableList<String>
    ): List<HomeworkItem> {
        if (studentId.isBlank()) return emptyList()
        val url = "$schoolApi/family/mobile/v1/homeworks/short?student_id=$studentId" +
            "&from=${today.minusDays(7)}&to=${today.plusDays(21)}&sort_column=date&sort_direction=asc"
        val reply = get(url, session, headers)
        val payload = reply.json?.takeIf { it.isJsonObject }?.asJsonObject?.getAsJsonArray("payload")
        if (payload == null) {
            notes += "домашка: ${reply.error.ifBlank { "пустой ответ" }}"
            return emptyList()
        }
        return payload.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val due = parseDate(o.str("date")) ?: return@mapNotNull null
            val subjectName = o.str("subject_name").ifBlank { "Предмет" }
            HomeworkItem(
                id = "hw_${o.str("homework_entry_student_id").ifBlank { "${due}_${subjectName.hashCode()}" }}",
                subjectId = o.str("subject_id").ifBlank { subjectName },
                subjectName = subjectName,
                dueDate = due,
                assignedDate = parseDate(o.str("date_assigned_on")) ?: due,
                description = o.str("description").ifBlank { "Без описания" },
                isCompleted = o.bool("is_done")
            )
        }
    }

    /* ---------------------------------------------------------------- */

    private fun markToGrade(o: JsonObject, id: String, subjectId: String, subjectName: String, date: LocalDate): GradeEntry? {
        val five = o.getAsJsonArray("values")?.firstOrNull()
            ?.takeIf { it.isJsonObject }?.asJsonObject
            ?.getAsJsonObject("grade")?.get("five")
            ?.takeIf { !it.isJsonNull }?.asDouble?.toInt()
        val value = five ?: o.str("value").trim().toIntOrNull() ?: return null
        if (value !in 1..5) return null
        return GradeEntry(
            id = id,
            subjectId = subjectId,
            subjectName = subjectName,
            value = value.coerceAtLeast(2),
            weight = o.str("weight").toIntOrNull()?.coerceIn(1, 5) ?: 1,
            date = parseDate(o.str("point_date")).takeIf { o.bool("is_point") } ?: date,
            workType = o.str("control_form_name").ifBlank { "Оценка" },
            comment = o.str("comment"),
            isPoint = o.bool("is_point")
        )
    }

    private fun weighted(grades: List<GradeEntry>): Double {
        val w = grades.sumOf { it.weight }
        return if (w == 0) 0.0 else grades.sumOf { it.value * it.weight }.toDouble() / w
    }

    private fun parseDate(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()

    private fun parseTime(raw: String): String =
        TIME.find(raw)?.value.orEmpty()

    private fun JsonObject.str(key: String): String {
        val el = get(key) ?: return ""
        return if (el.isJsonNull) "" else runCatching { el.asString }.getOrDefault("")
    }

    private fun JsonObject.bool(key: String): Boolean {
        val el = get(key) ?: return false
        return !el.isJsonNull && runCatching { el.asBoolean }.getOrDefault(false)
    }

    companion object {
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        private val TOKEN_COOKIE = Regex("(?:^|;\\s*)(aupd_token|aupdtoken|auth_token|access_token|acc_t)=([^;]+)")
        private val TIME = Regex("\\d{2}:\\d{2}")
    }
}
