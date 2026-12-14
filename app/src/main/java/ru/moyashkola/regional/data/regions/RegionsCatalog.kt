package ru.moyashkola.regional.data.regions

import ru.moyashkola.regional.data.model.LoginKind
import ru.moyashkola.regional.data.model.RegionConfig

/**
 * Каталог региональных подсистем ФГИС «Моя Школа» (РГИС).
 * Намеренно исключает московскую МЭШ (г. Москва — school.mos.ru),
 * так как клиент предназначен именно для регионов РФ.
 */
object RegionsCatalog {
    const val GOSUSLUGI_REGISTRATION_URL = "https://esia.gosuslugi.ru/login/registration"
    const val FEDERAL_MYSCHOOL_URL = "https://myschool.edu.ru/"

    val regions: List<RegionConfig> = listOf(
        // «Госуслуги. Моя школа» — один вход для всех регионов: ЕСИА на www.gosuslugi.ru/school/feed,
        // данные — www.gosuslugi.ru/api/myschool/v1/datamart.
        RegionConfig(
            id = "gosuslugi_myschool",
            code = "RU",
            name = "Госуслуги Моя школа (все регионы)",
            city = "Россия",
            portalUrl = "https://www.gosuslugi.ru/school/feed",
            authUrl = "https://www.gosuslugi.ru/school/feed",
            apiBaseUrl = "https://www.gosuslugi.ru",
            systemName = "Госуслуги. Моя школа",
            supportsNativeMesApi = true,
            loginKind = LoginKind.GOSUSLUGI
        ),
        // Электронная школа НСО: вход на самом сайте.
        RegionConfig(
            id = "nso_school",
            code = "54",
            name = "Новосибирская область — Электронная школа НСО",
            city = "Новосибирск",
            portalUrl = "https://school.nso.ru/",
            authUrl = "https://school.nso.ru/",
            apiBaseUrl = "https://school.nso.ru",
            systemName = "Электронная школа НСО",
            supportsNativeMesApi = false,
            loginKind = LoginKind.SITE
        )
    )

    fun findById(id: String): RegionConfig =
        regions.firstOrNull { it.id == id } ?: regions.first()
}
