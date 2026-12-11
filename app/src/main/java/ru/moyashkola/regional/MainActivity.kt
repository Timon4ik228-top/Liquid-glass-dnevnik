package ru.moyashkola.regional

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.moyashkola.regional.ui.glass.*
import ru.moyashkola.regional.ui.components.ChildSwitcherSheet
import ru.moyashkola.regional.ui.components.ModePillBadge
import ru.moyashkola.regional.ui.components.PinLockScreen
import ru.moyashkola.regional.ui.screens.*
import ru.moyashkola.regional.ui.theme.MoyaShkolaTheme
import ru.moyashkola.regional.ui.viewmodel.DiaryViewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    DIARY("Дневник", Icons.Rounded.CalendarMonth),
    HOMEWORK("Задания", Icons.Rounded.Assignment),
    GRADES("Оценки", Icons.Rounded.Grade),
    PORTFOLIO("Портфолио", Icons.Rounded.EmojiEvents),
    SERVICES("Сервисы", Icons.Rounded.Widgets)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: DiaryViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            MoyaShkolaTheme(
                themeMode = state.settings.themeMode,
                dynamicColor = state.settings.dynamicColor
            ) {
                when {
                    !state.isAuthenticated -> {
                        OnboardingScreen(
                            selectedRegion = state.selectedRegion,
                            onSelectRegion = vm::selectRegion,
                            onGosuslugiSuccess = { region, token, cookies ->
                                vm.completeGosuslugiLogin(region, token, cookies)
                            },
                            onEnterDemo = vm::enterDemoMode
                        )
                    }

                    state.isLocked -> {
                        PinLockScreen(
                            expectedPin = state.settings.pinCode,
                            onUnlocked = vm::unlockPin
                        )
                    }

                    state.webPortalUrlToOpen != null -> {
                        GosuslugiWebAuthStep(
                            title = "Портал «Моя Школа»",
                            subtitle = state.selectedRegion.name,
                            startUrl = state.webPortalUrlToOpen!!,
                            portalHost = state.selectedRegion.portalUrl,
                            onBack = vm::closeWebPortal,
                            onComplete = { _, _ -> vm.closeWebPortal() }
                        )
                    }

                    else -> {
                        MainDiaryShell(vm = vm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainDiaryShell(vm: DiaryViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(MainTab.DIARY) }
    var showChildSwitcher by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val bundle = state.currentStudent
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val insets = GlassInsets(
        top = statusTop + GlassTopBarHeight,
        bottom = navBottom + GlassBottomBarHeight
    )

    GlassScene(
        overlay = {
            GlassTopBar {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (state.students.size > 1) showChildSwitcher = true
                            else showProfileSheet = true
                        }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bundle?.profile?.avatarInitials ?: "МШ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = bundle?.profile?.shortName ?: "Моя Школа",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.students.size > 1) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Сменить ребёнка",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "${bundle?.profile?.className.orEmpty()} • ${state.selectedRegion.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                ModePillBadge(
                    mode = state.session.mode,
                    regionCode = state.selectedRegion.code
                )
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Настройки",
                    onClick = { showProfileSheet = true },
                    modifier = Modifier.size(40.dp)
                )
            }

            GlassBottomBar(
                tabs = MainTab.entries.map { GlassTab(it.label, it.icon) },
                selectedIndex = currentTab.ordinal,
                onSelect = { currentTab = MainTab.entries[it] }
            )
        }
    ) {
        CompositionLocalProvider(LocalGlassInsets provides insets) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (state.isLoading || bundle == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            strokeWidth = 4.dp
                        )
                        Text(
                            text = "Синхронизация дневника...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "mainTabContent"
                    ) { tab ->
                        when (tab) {
                            MainTab.DIARY -> DiaryScreen(
                                bundle = bundle,
                                selectedDate = state.selectedDate,
                                completedHomeworkIds = state.completedHomeworkIds,
                                lessonNotes = state.lessonNotes,
                                onSelectDate = vm::selectDate,
                                onToggleHomework = vm::toggleHomeworkCompleted,
                                onSaveLessonNote = vm::saveLessonNote,
                                onOpenWebPortal = { vm.openWebPortal(state.selectedRegion.portalUrl) }
                            )

                            MainTab.HOMEWORK -> HomeworkScreen(
                                bundle = bundle,
                                completedIds = state.completedHomeworkIds,
                                onToggleHomework = vm::toggleHomeworkCompleted
                            )

                            MainTab.GRADES -> GradesScreen(
                                bundle = bundle,
                                targetFiveThreshold = state.settings.targetFiveThreshold
                            )

                            MainTab.PORTFOLIO -> PortfolioScreen(
                                bundle = bundle,
                                customAchievements = state.customAchievements,
                                onAddAchievement = vm::addAchievement
                            )

                            MainTab.SERVICES -> ServicesScreen(
                                bundle = bundle,
                                region = state.selectedRegion,
                                readAnnouncementIds = state.readAnnouncementIds,
                                onMarkAnnouncementRead = vm::markAnnouncementRead,
                                onOpenWebPortal = vm::openWebPortal
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChildSwitcher) {
        ChildSwitcherSheet(
            students = state.students.map { it.profile },
            selectedIndex = state.selectedStudentIndex,
            onSelect = vm::selectStudent,
            onDismiss = { showChildSwitcher = false }
        )
    }

    if (showProfileSheet) {
        ProfileSettingsSheet(
            session = state.session,
            region = state.selectedRegion,
            settings = state.settings,
            syncStatus = state.syncStatus,
            onSelectRegion = vm::selectRegion,
            onUpdateSettings = vm::updateSettings,
            onOpenWebPortal = vm::openWebPortal,
            onSwitchToDemo = { vm.enterDemoMode(state.selectedRegion) },
            onLogout = vm::logout,
            onDismiss = { showProfileSheet = false }
        )
    }
}
