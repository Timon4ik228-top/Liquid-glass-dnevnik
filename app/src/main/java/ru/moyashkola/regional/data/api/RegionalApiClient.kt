package ru.moyashkola.regional.data.api

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.moyashkola.regional.data.model.GradeEntry
import ru.moyashkola.regional.data.model.HomeworkItem
import ru.moyashkola.regional.data.model.LessonItem
import ru.moyashkola.regional.data.model.RegionConfig
import ru.moyashkola.regional.data.model.StudentProfile
import ru.moyashkola.regional.data.model.UserSession
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Сетевой клиент регионального API ФГИС «Моя Школа» (РГИС / family/mobile/v1 & acl/api).
 * Работает с токеном и cookies, полученными после прохождения ЕСИА (Госуслуги) в WebView.
 */
class RegionalApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val gson = Gson()

    data class LiveSyncResult(
        val connected: Boolean,
        val userFullName: String? = null,
        val students: List<StudentProfile> = emptyList(),
        val liveLessons: List<LessonItem> = emptyList(),
        val liveGrades: List<GradeEntry> = emptyList(),
        val liveHomeworks: List<HomeworkItem> = emptyList(),
        val statusMessage: String = ""
    )

    private fun buildRequest(url: String, session: UserSession): Request {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("X-Mes-Subsystem", "familymp")
            .header("User-Agent", "MoyaShkolaDnevnik/1.0 (Android 16; Regional)")

        if (session.accessToken.isNotBlank()) {
            builder.header("Auth-Token", session.accessToken)
            builder.header("Authorization", "Bearer ${session.accessToken}")
        }
        if (session.cookies.isNotBlank()) {
            builder.header("Cookie", session.cookies)
        }
        return builder.build()
    }

    private fun executeJson(url: String, session: UserSession): JsonElement? {
        return try {
            client.newCall(buildRequest(url, session)).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                if (body.trimStart().startsWith("{") || body.trimStart().startsWith("[")) {
                    gson.fromJson(body, JsonElement::class.java)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Пытается синхронизировать профиль, расписание и оценки с региональным API «Моя Школа».
     * Если регион использует нестандартный шлюз или токен требует обновления через веб-портал,
     * возвращает диагностическое сообщение без падения клиента.
     */
    suspend fun syncWithRegionalApi(
        region: RegionConfig,
        session: UserSession
    ): LiveSyncResult = withContext(Dispatchers.IO) {
        val base = region.apiBaseUrl.trimEnd('/')

        val profileJson = executeJson("$base/api/family/mobile/v1/profile", session)
            ?: executeJson("$base/acl/api/users/profile_info", session)
            ?: executeJson("$base/lms/api/sessions", session)

        if (profileJson == null || !profileJson.isJsonObject) {
            return@withContext LiveSyncResult(
                connected = false,
                statusMessage = "Сессия ЕСИА сохранена для ${region.name}. Прямой REST-ответ недоступен — используйте встроенный веб-портал или проверьте подключение."
            )
        }

        val root = profileJson.asJsonObject
        val userObj = root.getAsJsonObject("profile") ?: root
        val lastName = userObj.getStringOrEmpty("last_name")
        val firstName = userObj.getStringOrEmpty("first_name")
        val middleName = userObj.getStringOrEmpty("middle_name")
        val resolvedName = listOf(lastName, firstName, middleName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { session.userFullName }

        val parsedStudents = mutableListOf<StudentProfile>()
        val childrenArr = root.getAsJsonArray("children")
        if (childrenArr != null) {
            childrenArr.forEachIndexed { idx, el ->
                if (el.isJsonObject) {
                    val c = el.asJsonObject
                    val fn = c.getStringOrEmpty("first_name").ifBlank { "Ученик" }
                    val ln = c.getStringOrEmpty("last_name")
                    val mn = c.getStringOrEmpty("middle_name")
                    val cls = c.getStringOrEmpty("class_name").ifBlank { "Класс" }
                    val sch = c.getAsJsonObject("school")?.getStringOrEmpty("short_name")
                        ?: region.systemName
                    parsedStudents += StudentProfile(
                        id = c.getStringOrEmpty("id").ifBlank { "live_$idx" },
                        firstName = fn,
                        lastName = ln,
                        patronymic = mn,
                        className = cls,
                        schoolName = sch,
                        birthDate = c.getStringOrEmpty("birth_date"),
                        averageGrade = 0.0,
                        classRank = 0,
                        classSize = 0,
                        avatarInitials = "${fn.take(1)}${ln.take(1)}".uppercase().ifBlank { "УЧ" },
                        accentSeed = idx
                    )
                }
            }
        }

        // Fetch today's schedule if first student is present
        val liveLessons = mutableListOf<LessonItem>()
        val today = LocalDate.now()
        val firstStudent = parsedStudents.firstOrNull()
        if (firstStudent != null) {
            val schedJson = executeJson(
                "$base/api/family/mobile/v1/schedule?student_id=${firstStudent.id}&date=$today",
                session
            )
            if (schedJson != null && schedJson.isJsonObject) {
                val activities = schedJson.asJsonObject.getAsJsonArray("activities")
                activities?.forEachIndexed { idx, item ->
                    if (item.isJsonObject) {
                        val a = item.asJsonObject
                        val lessonObj = a.getAsJsonObject("lesson") ?: a
                        liveLessons += LessonItem(
                            id = "live_l_$idx",
                            number = idx + 1,
                            subjectId = lessonObj.getStringOrEmpty("subject_id").ifBlank { "s_$idx" },
                            subjectName = lessonObj.getStringOrEmpty("subject_name").ifBlank { "Урок" },
                            teacherName = lessonObj.getStringOrEmpty("teacher_name"),
                            room = a.getStringOrEmpty("room_number"),
                            startTime = a.getStringOrEmpty("begin_time").take(5),
                            endTime = a.getStringOrEmpty("end_time").take(5),
                            date = today,
                            topic = lessonObj.getStringOrEmpty("topic")
                        )
                    }
                }
            }
        }

        LiveSyncResult(
            connected = true,
            userFullName = resolvedName,
            students = parsedStudents,
            liveLessons = liveLessons,
            statusMessage = "Подключено к ${region.systemName}"
        )
    }

    private fun JsonObject.getStringOrEmpty(key: String): String {
        val el = this.get(key) ?: return ""
        return if (el.isJsonNull) "" else el.asString
    }
}
