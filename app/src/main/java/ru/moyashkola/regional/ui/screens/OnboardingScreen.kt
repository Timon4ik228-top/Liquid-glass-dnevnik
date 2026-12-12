package ru.moyashkola.regional.ui.screens

import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.Capsule
import ru.moyashkola.regional.ui.glass.*
import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ru.moyashkola.regional.data.model.LoginKind
import ru.moyashkola.regional.data.model.RegionConfig
import ru.moyashkola.regional.data.regions.RegionsCatalog

private enum class OnboardingStep {
    WELCOME,
    REGION_PICKER,
    GOSUSLUGI_AUTH,
    GOSUSLUGI_REGISTER,
    SITE_AUTH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    selectedRegion: RegionConfig,
    onSelectRegion: (RegionConfig) -> Unit,
    onGosuslugiSuccess: (region: RegionConfig, token: String, cookies: String) -> Unit,
    onSiteSuccess: (region: RegionConfig, cookies: String) -> Unit,
    onEnterDemo: (RegionConfig) -> Unit
) {
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var showTokenDialog by remember { mutableStateOf(false) }

    GlassScene {
    AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "onboardingStep"
    ) { currentStep ->
        when (currentStep) {
            OnboardingStep.WELCOME -> {
                WelcomeHeroStep(
                    selectedRegion = selectedRegion,
                    onPickRegion = { step = OnboardingStep.REGION_PICKER },
                    onLoginGosuslugi = { step = OnboardingStep.GOSUSLUGI_AUTH },
                    onLoginSite = { step = OnboardingStep.SITE_AUTH },
                    onRegisterGosuslugi = { step = OnboardingStep.GOSUSLUGI_REGISTER },
                    onManualToken = { showTokenDialog = true },
                    onEnterDemo = { onEnterDemo(selectedRegion) }
                )
            }

            OnboardingStep.REGION_PICKER -> {
                RegionPickerStep(
                    selectedRegion = selectedRegion,
                    onPick = { region ->
                        onSelectRegion(region)
                        step = OnboardingStep.WELCOME
                    },
                    onBack = { step = OnboardingStep.WELCOME }
                )
            }

            OnboardingStep.GOSUSLUGI_AUTH -> {
                GosuslugiWebAuthStep(
                    title = "Вход через Госуслуги (ЕСИА)",
                    subtitle = selectedRegion.name,
                    startUrl = selectedRegion.authUrl,
                    portalHost = selectedRegion.portalUrl,
                    onBack = { step = OnboardingStep.WELCOME },
                    onComplete = { token, cookies ->
                        onGosuslugiSuccess(selectedRegion, token, cookies)
                    }
                )
            }

            OnboardingStep.SITE_AUTH -> {
                GosuslugiWebAuthStep(
                    title = "Вход на сайте",
                    subtitle = selectedRegion.portalUrl.removePrefix("https://").trimEnd('/'),
                    startUrl = selectedRegion.portalUrl,
                    portalHost = selectedRegion.portalUrl,
                    autoDetectToken = false,
                    doneLabel = "Я вошёл(а)",
                    onBack = { step = OnboardingStep.WELCOME },
                    onComplete = { _, cookies -> onSiteSuccess(selectedRegion, cookies) }
                )
            }

            OnboardingStep.GOSUSLUGI_REGISTER -> {
                GosuslugiWebAuthStep(
                    title = "Регистрация на Госуслугах",
                    subtitle = "Создание учётной записи ЕСИА",
                    startUrl = RegionsCatalog.GOSUSLUGI_REGISTRATION_URL,
                    portalHost = selectedRegion.portalUrl,
                    onBack = { step = OnboardingStep.WELCOME },
                    onComplete = { token, cookies ->
                        onGosuslugiSuccess(selectedRegion, token, cookies)
                    }
                )
            }
        }
    }
    }

    if (showTokenDialog) {
        var tokenInput by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { showTokenDialog = false },
            shape = glassRadius(28),
            title = { Text("Вход по токену сессии") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Для продвинутых пользователей: вставьте aupd_token / Bearer-токен регионального портала ${selectedRegion.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
 colors = glassTextFieldColors(),
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Токен доступа") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GlassPrimaryButton(
                    onClick = {
                        if (tokenInput.isNotBlank()) {
                            showTokenDialog = false
                            onGosuslugiSuccess(selectedRegion, tokenInput.trim(), "")
                        }
                    }
                ) { Text("Войти") }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun WelcomeHeroStep(
    selectedRegion: RegionConfig,
    onPickRegion: () -> Unit,
    onLoginGosuslugi: () -> Unit,
    onLoginSite: () -> Unit,
    onRegisterGosuslugi: () -> Unit,
    onManualToken: () -> Unit,
    onEnterDemo: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero Expressive Header Card
                GlassSurface(
                    shape = glassRadius(32),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(glassRadius(20))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column {
                                GlassSurface(
                                    shape = Capsule(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = "ФГИС • РЕГИОНЫ РФ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Моя Школа Дневник",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Text(
                            text = "Нативный клиент для региональных электронных дневников «Моя Школа» (кроме МЭШ Москвы). Расписание, средневзвешенный балл, ДЗ, ЦОК, портфолио, Сферум, питание и СКУД.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            item {
                // Region Selector Card
                Text(
                    text = "1. Выберите ваш регион",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(glassRadius(24))
                        .clickable(onClick = onPickRegion),
                    shape = glassRadius(24),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(glassRadius(16))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = selectedRegion.code,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedRegion.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedRegion.authUrl.removePrefix("https://").trimEnd('/'),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                if (selectedRegion.loginKind == LoginKind.SITE) {
                    // Вход прямо на сайте региональной системы (например school.nso.ru)
                    val host = selectedRegion.portalUrl.removePrefix("https://").trimEnd('/')
                    Text(
                        text = "2. Вход на сайте $host",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassPrimaryButton(
                        onClick = onLoginSite,
                        modifier = Modifier.fillMaxWidth().height(58.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Войти на сайте $host",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassTonalButton(
                        onClick = onLoginGosuslugi,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Войти через Госуслуги (ЕСИА)")
                    }
                } else {
                    Text(
                        text = "2. Авторизация через Госуслуги",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassPrimaryButton(
                        onClick = onLoginGosuslugi,
                        modifier = Modifier.fillMaxWidth().height(58.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Войти через Госуслуги (ЕСИА)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassTonalButton(
                        onClick = onRegisterGosuslugi,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Регистрация на Госуслугах")
                    }
                }
            }

            item {
                // Demo Mode Expressive Card
                GlassSurface(
                    shape = glassRadius(28),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(glassRadius(14))
                                    .background(MaterialTheme.colorScheme.tertiary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary
                                )
                            }
                            Column {
                                Text(
                                    text = "Попробовать Демо-режим",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Все функции работают с тестовыми данными",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Text(
                            text = "2 профиля детей (9 «А» и 5 «Б»), расписание с кружками, средневзвешенный балл, калькулятор оценок, портфолио с QR, тесты ЦОК, столовая, СКУД и адаптация под «${selectedRegion.name}».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                        )

                        GlassPrimaryButton(
                            onClick = onEnterDemo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = glassRadius(18),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Запустить демо-режим")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onManualToken) {
                        Icon(Icons.Rounded.Key, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Вход по токену сессии (для разработчиков)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegionPickerStep(
    selectedRegion: RegionConfig,
    onPick: (RegionConfig) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) RegionsCatalog.regions
        else RegionsCatalog.regions.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.code.contains(query, ignoreCase = true) ||
                it.city.contains(query, ignoreCase = true) ||
                it.portalUrl.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                title = { Text("Выбор региона РФ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
 colors = glassTextFieldColors(),
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск региона, города или кода (например, 50, 16, 72)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = glassRadius(20),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            GlassSurface(
                shape = glassRadius(16),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Показаны региональные подсистемы ФГИС «Моя Школа» (г. Москва / МЭШ исключена).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { region ->
                    val isSelected = region.id == selectedRegion.id
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(glassRadius(20))
                            .clickable { onPick(region) },
                        shape = glassRadius(20),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(glassRadius(13))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = region.code,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = region.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = region.portalUrl.removePrefix("https://").trimEnd('/'),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GosuslugiWebAuthStep(
    title: String,
    subtitle: String,
    startUrl: String,
    portalHost: String,
    onBack: () -> Unit,
    onComplete: (token: String, cookies: String) -> Unit,
    autoDetectToken: Boolean = true,
    doneLabel: String = "Готово"
) {
    var currentUrl by remember { mutableStateOf(startUrl) }
    var isPageLoading by remember { mutableStateOf(true) }
    var capturedCookies by remember { mutableStateOf("") }
    var capturedToken by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                },
                actions = {
                    GlassTonalButton(
                        onClick = {
                            val cm = CookieManager.getInstance()
                            val finalCookies = cm.getCookie(currentUrl).orEmpty()
                                .ifBlank { cm.getCookie(portalHost).orEmpty() }
                                .ifBlank { capturedCookies }
                            onComplete(capturedToken, finalCookies)
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(doneLabel)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean = false

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isPageLoading = false
                                if (url != null) {
                                    currentUrl = url
                                    val cookieStr = CookieManager.getInstance().getCookie(url).orEmpty()
                                    if (cookieStr.isNotBlank()) {
                                        capturedCookies = cookieStr
                                        val tokenRegex = Regex("(aupd_token|auth_token|access_token)=([^;]+)")
                                        val match = tokenRegex.find(cookieStr)
                                        if (match != null) {
                                            capturedToken = match.groupValues[2]
                                            if (autoDetectToken) onComplete(capturedToken, cookieStr)
                                        }
                                    }
                                }
                            }
                        }
                        loadUrl(startUrl)
                    }
                }
            )

            if (isPageLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassSurface(
                        shape = Capsule(),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Загрузка шлюза ЕСИА...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
