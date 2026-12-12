package ru.moyashkola.regional.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.data.regions.RegionsCatalog
import ru.moyashkola.regional.data.repository.DiaryRepository
import java.time.LocalDate

data class DiaryUiState(
    val session: UserSession = UserSession(),
    val settings: AppSettings = AppSettings(),
    val selectedRegion: RegionConfig = RegionsCatalog.regions.first(),
    val students: List<StudentBundle> = emptyList(),
    val selectedStudentIndex: Int = 0,
    val selectedDate: LocalDate = LocalDate.now(),
    val completedHomeworkIds: Set<String> = emptySet(),
    val lessonNotes: Map<String, String> = emptyMap(),
    val customAchievements: List<PortfolioAchievement> = emptyList(),
    val readAnnouncementIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val isLocked: Boolean = false,
    val syncStatus: String = "",
    val webPortalUrlToOpen: String? = null
) {
    val currentStudent: StudentBundle?
        get() = students.getOrNull(selectedStudentIndex) ?: students.firstOrNull()

    val isAuthenticated: Boolean
        get() = session.mode != AuthMode.NONE
}

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = DiaryRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(DiaryUiState())
    val uiState: StateFlow<DiaryUiState> = _uiState.asStateFlow()

    init {
        val savedSession = repo.loadSession()
        val savedSettings = repo.loadSettings()
        val savedRegion = RegionsCatalog.findById(savedSession.regionId)

        _uiState.value = DiaryUiState(
            session = savedSession,
            settings = savedSettings,
            selectedRegion = savedRegion,
            completedHomeworkIds = repo.loadCompletedHomeworks(),
            lessonNotes = repo.loadLessonNotes(),
            customAchievements = repo.loadCustomAchievements(),
            readAnnouncementIds = repo.loadReadAnnouncements(),
            isLocked = savedSession.mode != AuthMode.NONE &&
                savedSettings.pinEnabled &&
                savedSettings.pinCode.length == 4
        )

        if (savedSession.mode != AuthMode.NONE) {
            refreshData()
        }
    }

    fun selectRegion(region: RegionConfig) {
        _uiState.update { it.copy(selectedRegion = region) }
        if (_uiState.value.isAuthenticated) {
            val updatedSession = _uiState.value.session.copy(regionId = region.id)
            repo.saveSession(updatedSession)
            _uiState.update { it.copy(session = updatedSession) }
            refreshData()
        }
    }

    fun enterDemoMode(region: RegionConfig = _uiState.value.selectedRegion) {
        val demoSession = UserSession(
            mode = AuthMode.DEMO,
            regionId = region.id,
            userFullName = "Соколов Дмитрий Александрович",
            userRole = "Родитель (2 ученика)",
            snils = "142-890-331 04",
            email = "sokolov.demo@gosuslugi.example"
        )
        repo.saveSession(demoSession)
        _uiState.update {
            it.copy(
                session = demoSession,
                selectedRegion = region,
                selectedStudentIndex = 0,
                isLocked = false
            )
        }
        refreshData()
    }

    fun completeGosuslugiLogin(
        region: RegionConfig,
        token: String,
        cookies: String,
        userName: String = "Пользователь Госуслуг"
    ) {
        val liveSession = UserSession(
            mode = AuthMode.GOSUSLUGI,
            regionId = region.id,
            accessToken = token,
            cookies = cookies,
            userFullName = userName,
            userRole = "Учётная запись ЕСИА"
        )
        repo.saveSession(liveSession)
        _uiState.update {
            it.copy(
                session = liveSession,
                selectedRegion = region,
                selectedStudentIndex = 0,
                isLocked = false
            )
        }
        refreshData()
    }

    /** Login done on the region's own website (e.g. school.nso.ru) inside the embedded browser. */
    fun completeSiteLogin(region: RegionConfig, cookies: String) {
        val siteSession = UserSession(
            mode = AuthMode.SITE,
            regionId = region.id,
            cookies = cookies,
            userFullName = "Пользователь ${region.systemName}",
            userRole = "Вход на сайте",
            customPortalUrl = region.portalUrl
        )
        repo.saveSession(siteSession)
        _uiState.update {
            it.copy(
                session = siteSession,
                selectedRegion = region,
                selectedStudentIndex = 0,
                isLocked = false,
                // сразу показываем сайт под вошедшим пользователем
                webPortalUrlToOpen = region.portalUrl
            )
        }
        refreshData()
    }

    fun refreshData() {
        val currentSession = _uiState.value.session
        if (currentSession.mode == AuthMode.NONE) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (bundles, status) = repo.loadStudentBundles(currentSession)
            _uiState.update { state ->
                state.copy(
                    students = bundles,
                    selectedStudentIndex = state.selectedStudentIndex.coerceIn(0, (bundles.size - 1).coerceAtLeast(0)),
                    isLoading = false,
                    syncStatus = status
                )
            }
        }
    }

    fun selectStudent(index: Int) {
        _uiState.update { it.copy(selectedStudentIndex = index) }
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
    }

    fun toggleHomeworkCompleted(hwId: String) {
        val updated = repo.toggleHomeworkCompleted(hwId)
        _uiState.update { it.copy(completedHomeworkIds = updated) }
    }

    fun saveLessonNote(lessonId: String, note: String) {
        val updated = repo.saveLessonNote(lessonId, note)
        _uiState.update { it.copy(lessonNotes = updated) }
    }

    fun addAchievement(
        title: String,
        category: PortfolioCategory,
        level: String,
        organizer: String,
        result: String
    ) {
        val points = when (level) {
            "Всероссийский" -> 50
            "Региональный" -> 40
            "Муниципальный" -> 30
            else -> 20
        }
        val item = PortfolioAchievement(
            id = "custom_${System.currentTimeMillis()}",
            title = title.trim(),
            category = category,
            level = level,
            date = "Текущий учебный год",
            organizer = organizer.trim().ifBlank { _uiState.value.selectedRegion.name },
            result = result.trim().ifBlank { "Участник" },
            points = points,
            verified = false
        )
        val updated = repo.addCustomAchievement(item)
        _uiState.update { it.copy(customAchievements = updated) }
    }

    fun markAnnouncementRead(id: String) {
        val updated = repo.markAnnouncementRead(id)
        _uiState.update { it.copy(readAnnouncementIds = updated) }
    }

    private var saveSettingsJob: Job? = null

    /** UI state updates instantly; disk writes are debounced so dragging a slider does not hammer prefs. */
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        saveSettingsJob?.cancel()
        saveSettingsJob = viewModelScope.launch {
            delay(350)
            repo.saveSettings(updated)
        }
    }

    override fun onCleared() {
        // flush a pending debounced write
        repo.saveSettings(_uiState.value.settings)
        super.onCleared()
    }

    fun unlockPin() {
        _uiState.update { it.copy(isLocked = false) }
    }

    fun openWebPortal(url: String) {
        _uiState.update { it.copy(webPortalUrlToOpen = url) }
    }

    fun closeWebPortal() {
        _uiState.update { it.copy(webPortalUrlToOpen = null) }
    }

    fun logout() {
        repo.clearSession()
        runCatching {
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            android.webkit.CookieManager.getInstance().flush()
        }
        _uiState.update {
            it.copy(
                session = UserSession(),
                students = emptyList(),
                isLocked = false,
                syncStatus = ""
            )
        }
    }
}
