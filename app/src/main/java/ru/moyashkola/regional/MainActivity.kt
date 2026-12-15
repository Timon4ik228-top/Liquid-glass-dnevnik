package ru.moyashkola.regional

import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import ru.moyashkola.regional.ui.screens.CustomizationScreen
import ru.moyashkola.regional.data.model.AuthMode
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.Capsule
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import ru.moyashkola.regional.ui.viewmodel.DiaryUiState
import ru.moyashkola.regional.ui.viewmodel.DiaryViewModel
import ru.moyashkola.regional.data.model.GlassQuality
import ru.moyashkola.regional.data.model.StudentBundle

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

            var showCustomization by rememberSaveable { mutableStateOf(false) }
            val style = remember(state.settings) { state.settings.toGlassStyle() }

            MoyaShkolaTheme(
                themeMode = state.settings.themeMode,
                dynamicColor = state.settings.dynamicColor,
                accentArgb = state.settings.accentArgb
            ) {
                val sysDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalGlassStyle provides style,
                    LocalDensity provides Density(sysDensity.density, sysDensity.fontScale * state.settings.fontScale)
                ) {
                    when {
                        !state.isAuthenticated -> {
                            OnboardingScreen(
                                selectedRegion = state.selectedRegion,
                                onSelectRegion = vm::selectRegion,
                                onGosuslugiSuccess = { region, token, cookies ->
                                    vm.completeGosuslugiLogin(region, token, cookies)
                                },
                                onSiteSuccess = { region, cookies, name, cls -> vm.completeSiteLogin(region, cookies, name, cls) },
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
                                title = state.selectedRegion.systemName,
                                subtitle = state.selectedRegion.portalUrl.removePrefix("https://").trimEnd('/'),
                                startUrl = state.webPortalUrlToOpen!!,
                                portalHost = state.selectedRegion.portalUrl,
                                autoDetectToken = false,
                                onBack = vm::closeWebPortal,
                                onComplete = { _, _ -> vm.closeWebPortal() }
                            )
                        }

                        showCustomization -> {
                            BackHandler { showCustomization = false }
                            CustomizationScreen(
                                settings = state.settings,
                                onUpdate = vm::updateSettings,
                                onBack = { showCustomization = false }
                            )
                        }

                        else -> {
                            MainDiaryShell(vm = vm, onOpenCustomization = { showCustomization = true })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainDiaryShell(vm: DiaryViewModel, onOpenCustomization: () -> Unit) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(MainTab.DIARY) }
    var showChildSwitcher by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val bundle = state.currentStudent
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val style = LocalGlassStyle.current
    val insets = GlassInsets(
        top = statusTop + if (style.showTopBar) GlassTopBarHeight else 0.dp,
        bottom = navBottom + GlassBottomBarHeight
    )

    GlassScene(
        overlay = {
            if (style.showTopBar) GlassTopBar {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(glassRadius(20))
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
                if (state.session.mode == AuthMode.SITE) {
                    Spacer(Modifier.width(6.dp))
                    GlassIconButton(
                        icon = Icons.Rounded.Language,
                        contentDescription = "Открыть сайт",
                        onClick = { vm.openWebPortal(state.selectedRegion.portalUrl) }
                    )
                }
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Настройки",
                    onClick = { showProfileSheet = true }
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
                    val animateTabs = style.quality == GlassQuality.MAX
                    if (animateTabs) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(90)) },
                            label = "mainTabContent"
                        ) { tab -> TabBody(tab, vm, state, bundle) }
                    } else {
                        TabBody(currentTab, vm, state, bundle)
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
            onOpenCustomization = {
                showProfileSheet = false
                onOpenCustomization()
            },
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun TabBody(tab: MainTab, vm: DiaryViewModel, state: DiaryUiState, bundle: StudentBundle) {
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
