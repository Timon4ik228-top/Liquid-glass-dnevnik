package ru.moyashkola.regional.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import ru.moyashkola.regional.data.api.RegionalApiClient
import ru.moyashkola.regional.data.demo.DemoDataRepository
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.data.regions.RegionsCatalog

/**
 * Единый репозиторий приложения: хранит сессию (Госуслуги или Демо), выбранный регион,
 * локальные пометки выполнения ДЗ, личные заметки, добавленные достижения и настройки.
 */
class DiaryRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("moya_shkola_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val apiClient = RegionalApiClient()

    fun loadSession(): UserSession {
        val json = prefs.getString(KEY_SESSION, null) ?: return UserSession()
        return try {
            val saved = gson.fromJson(json, UserSession::class.java) ?: UserSession()
            // Вход через сайт школы больше не поддерживается — просим войти заново через Госуслуги.
            if (saved.mode == AuthMode.SITE) {
                prefs.edit().remove(KEY_SESSION).apply()
                UserSession()
            } else saved
        } catch (_: Exception) {
            UserSession()
        }
    }

    fun saveSession(session: UserSession) {
        prefs.edit().putString(KEY_SESSION, gson.toJson(session)).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    fun loadSettings(): AppSettings {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            gson.fromJson(json, AppSettings::class.java) ?: AppSettings()
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS, gson.toJson(settings)).apply()
    }

    fun loadCompletedHomeworks(): Set<String> =
        prefs.getStringSet(KEY_COMPLETED_HW, emptySet())?.toSet() ?: emptySet()

    fun toggleHomeworkCompleted(hwId: String): Set<String> {
        val current = loadCompletedHomeworks().toMutableSet()
        if (current.contains(hwId)) current.remove(hwId) else current.add(hwId)
        prefs.edit().putStringSet(KEY_COMPLETED_HW, current).apply()
        return current
    }

    fun loadLessonNotes(): Map<String, String> {
        val json = prefs.getString(KEY_LESSON_NOTES, null) ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(json, type) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveLessonNote(lessonId: String, note: String): Map<String, String> {
        val map = loadLessonNotes().toMutableMap()
        if (note.isBlank()) map.remove(lessonId) else map[lessonId] = note
        prefs.edit().putString(KEY_LESSON_NOTES, gson.toJson(map)).apply()
        return map
    }

    fun loadCustomAchievements(): List<PortfolioAchievement> {
        val json = prefs.getString(KEY_CUSTOM_PORTFOLIO, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<PortfolioAchievement>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addCustomAchievement(item: PortfolioAchievement): List<PortfolioAchievement> {
        val updated = listOf(item) + loadCustomAchievements()
        prefs.edit().putString(KEY_CUSTOM_PORTFOLIO, gson.toJson(updated)).apply()
        return updated
    }

    fun loadReadAnnouncements(): Set<String> =
        prefs.getStringSet(KEY_READ_ANN, emptySet())?.toSet() ?: emptySet()

    fun markAnnouncementRead(id: String): Set<String> {
        val updated = loadReadAnnouncements() + id
        prefs.edit().putStringSet(KEY_READ_ANN, updated).apply()
        return updated
    }

    suspend fun loadStudentBundles(session: UserSession): Pair<List<StudentBundle>, String> {
        val region = RegionsCatalog.findById(session.regionId)
        val demoBundles = DemoDataRepository.buildDemoStudents(region)

        if (session.mode == AuthMode.DEMO) {
            return demoBundles to "Демо-режим • ${region.name}"
        }

        // Site mode (e.g. school.nso.ru): there is no REST gateway we can read, the site itself
        // is shown in the embedded browser, so skip the sync and show an explanatory stub.
        val isSite = session.mode == AuthMode.SITE || !region.supportsNativeMesApi
        val sync = if (isSite) {
            ru.moyashkola.regional.data.api.RegionalApiClient.LiveSyncResult(
                connected = false,
                statusMessage = "Вход выполнен на сайте ${region.portalUrl.removePrefix("https://").trimEnd('/')}. " +
                    "Данные открываются во встроенном браузере — нажмите «Открыть портал»."
            )
        } else {
            // Real Gosuslugi mode: try live API sync with the selected regional portal
            apiClient.syncWithRegionalApi(region, session)
        }
        if (sync.connected && sync.students.isNotEmpty()) {
            val base = demoBundles.first()
            val liveBundles = sync.students.map { liveStudent ->
                val data = sync.liveData[liveStudent.id] ?: RegionalApiClient.StudentLiveData()
                // Start from the empty shell (no demo content) and fill it with real data only.
                base.copy(
                    profile = liveStudent,
                    lessonsByDate = data.lessons.groupBy { it.date },
                    homeworks = data.homeworks,
                    recentGrades = data.grades,
                    subjectSummaries = summariesFrom(data.grades),
                    events = emptyList(),
                    attendance = emptyList(),
                    remarks = emptyList(),
                    portfolio = emptyList(),
                    skudEvents = emptyList(),
                    announcements = listOf(
                        SchoolAnnouncement(
                            id = "live_info",
                            title = "Данные загружены",
                            author = region.systemName,
                            date = "Сейчас",
                            body = sync.statusMessage,
                            isPinned = true,
                            isUnread = false,
                            channel = "Региональный шлюз"
                        )
                    )
                )
            }
            return liveBundles to sync.statusMessage
        }

        // If regional gateway uses browser-only session cookies or returns HTML,
        // keep user signed in and clearly show status + direct embedded web portal access
        val emptyLiveProfile = StudentProfile(
            id = "live_user",
            firstName = session.userFullName.split(" ").getOrNull(1)?.ifBlank { "Пользователь" } ?: "Пользователь",
            lastName = session.userFullName.split(" ").firstOrNull()?.ifBlank { "Госуслуги" } ?: "Госуслуги",
            patronymic = session.userFullName.split(" ").getOrNull(2) ?: "",
            className = session.className.ifBlank { if (isSite) "Сайт" else "ЕСИА" },
            schoolName = region.systemName,
            birthDate = "",
            averageGrade = 0.0,
            classRank = 0,
            classSize = 0,
            avatarInitials = session.userFullName.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.take(1).uppercase() }
                .ifBlank { if (isSite) "ЭШ" else "ГУ" },
            accentSeed = 0
        )
        val fallbackLiveBundle = demoBundles.first().copy(
            profile = emptyLiveProfile,
            lessonsByDate = emptyMap(),
            homeworks = emptyList(),
            subjectSummaries = emptyList(),
            recentGrades = emptyList(),
            events = emptyList(),
            attendance = emptyList(),
            remarks = emptyList(),
            portfolio = emptyList(),
            skudEvents = emptyList(),
            announcements = listOf(
                SchoolAnnouncement(
                    id = "live_info",
                    title = if (isSite) "Вход на сайте выполнен" else "Авторизация через Госуслуги выполнена",
                    author = region.systemName,
                    date = "Сейчас",
                    body = sync.statusMessage,
                    isPinned = true,
                    isUnread = false,
                    channel = if (isSite) "Сайт школы" else "Региональный шлюз"
                )
            )
        )
        return listOf(fallbackLiveBundle) to sync.statusMessage
    }

    /** Per-subject averages built from real marks (weighted by mark weight). */
    private fun summariesFrom(grades: List<GradeEntry>): List<SubjectSummary> {
        fun avg(list: List<GradeEntry>): Double {
            val w = list.sumOf { it.weight }
            return if (w == 0) 0.0 else list.sumOf { it.value * it.weight }.toDouble() / w
        }
        return grades.groupBy { it.subjectName }.map { (name, list) ->
            val sorted = list.sortedBy { it.date }
            val cutoff = sorted.last().date.minusDays(14)
            val older = sorted.filter { it.date.isBefore(cutoff) }
            SubjectSummary(
                subjectId = sorted.first().subjectId,
                subjectName = name,
                teacherName = "",
                grades = sorted.sortedByDescending { it.date },
                weightedAverage = avg(sorted),
                previousAverage = if (older.isEmpty()) avg(sorted) else avg(older)
            )
        }.sortedBy { it.subjectName }
    }

    companion object {
        private const val KEY_SESSION = "user_session_v1"
        private const val KEY_SETTINGS = "app_settings_v1"
        private const val KEY_COMPLETED_HW = "completed_hw_v1"
        private const val KEY_LESSON_NOTES = "lesson_notes_v1"
        private const val KEY_CUSTOM_PORTFOLIO = "custom_portfolio_v1"
        private const val KEY_READ_ANN = "read_announcements_v1"
    }
}
