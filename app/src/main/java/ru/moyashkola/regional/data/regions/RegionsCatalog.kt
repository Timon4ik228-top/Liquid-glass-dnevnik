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
        // Электронная школа НСО: вход на самом сайте, без Госуслуг-шлюза и REST-синхронизации.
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
        ),
        RegionConfig(
            id = "mosreg",
            code = "50",
            name = "Московская область",
            city = "Подольск",
            portalUrl = "https://myschool.mosreg.ru/",
            authUrl = "https://authedu.mosreg.ru/",
            apiBaseUrl = "https://myschool.mosreg.ru",
            systemName = "ФГИС «Моя школа» (Московская область)"
        ),
        RegionConfig(
            id = "tatarstan",
            code = "16",
            name = "Республика Татарстан",
            city = "Казань",
            portalUrl = "https://ms-edu.tatar.ru/",
            authUrl = "https://ms-edu.tatar.ru/",
            apiBaseUrl = "https://ms-edu.tatar.ru",
            systemName = "Моя школа (Республика Татарстан)"
        ),
        RegionConfig(
            id = "kaluga",
            code = "40",
            name = "Калужская область",
            city = "Калуга",
            portalUrl = "https://education.admoblkaluga.ru/",
            authUrl = "https://education.admoblkaluga.ru/",
            apiBaseUrl = "https://education.admoblkaluga.ru",
            systemName = "Моя школа (Калужская область)"
        ),
        RegionConfig(
            id = "tyumen",
            code = "72",
            name = "Тюменская область",
            city = "Тюмень",
            portalUrl = "https://myschool.72to.ru/",
            authUrl = "https://myschool.72to.ru/",
            apiBaseUrl = "https://myschool.72to.ru",
            systemName = "Моя школа (Тюменская область)"
        ),
        RegionConfig(
            id = "dagestan",
            code = "05",
            name = "Республика Дагестан",
            city = "Махачкала",
            portalUrl = "https://myschool.05edu.ru/",
            authUrl = "https://myschool.05edu.ru/",
            apiBaseUrl = "https://myschool.05edu.ru",
            systemName = "Моя школа (Республика Дагестан)"
        ),
        RegionConfig(
            id = "bashkortostan",
            code = "02",
            name = "Республика Башкортостан",
            city = "Уфа",
            portalUrl = "https://dnevnik.edurb.ru/",
            authUrl = "https://dnevnik.edurb.ru/",
            apiBaseUrl = "https://dnevnik.edurb.ru",
            systemName = "Моя школа (Республика Башкортостан)"
        ),
        RegionConfig(
            id = "vologda",
            code = "35",
            name = "Вологодская область",
            city = "Вологда",
            portalUrl = "https://dnevnik.edu35.ru/",
            authUrl = "https://dnevnik.edu35.ru/",
            apiBaseUrl = "https://dnevnik.edu35.ru",
            systemName = "Моя школа (Вологодская область)"
        ),
        RegionConfig(
            id = "yanao",
            code = "89",
            name = "Ямало-Ненецкий АО",
            city = "Салехард",
            portalUrl = "https://school.yanao.ru/",
            authUrl = "https://school.yanao.ru/esia/",
            apiBaseUrl = "https://school.yanao.ru",
            systemName = "Моя школа (ЯНАО)"
        ),
        RegionConfig(
            id = "karelia",
            code = "10",
            name = "Республика Карелия",
            city = "Петрозаводск",
            portalUrl = "https://karelia.minedu.ru/",
            authUrl = "https://karelia.minedu.ru/",
            apiBaseUrl = "https://karelia.minedu.ru",
            systemName = "Моя школа (Карелия)"
        ),
        RegionConfig(
            id = "tver",
            code = "69",
            name = "Тверская область",
            city = "Тверь",
            portalUrl = "https://dnevnik.tvobr.ru/",
            authUrl = "https://dnevnik.tvobr.ru/esia/",
            apiBaseUrl = "https://dnevnik.tvobr.ru",
            systemName = "Моя школа (Тверская область)"
        ),
        RegionConfig(
            id = "murmansk",
            code = "51",
            name = "Мурманская область",
            city = "Мурманск",
            portalUrl = "https://edu.mso51.ru/",
            authUrl = "https://edu.mso51.ru/",
            apiBaseUrl = "https://edu.mso51.ru",
            systemName = "Моя школа (Мурманская область)"
        ),
        RegionConfig(
            id = "sverdlovsk",
            code = "66",
            name = "Свердловская область",
            city = "Екатеринбург",
            portalUrl = "https://dnevnik.egov66.ru/",
            authUrl = "https://dnevnik.egov66.ru/",
            apiBaseUrl = "https://dnevnik.egov66.ru",
            systemName = "ФГИС Моя школа (Свердловская обл.)"
        ),
        RegionConfig(
            id = "krasnodar",
            code = "23",
            name = "Краснодарский край",
            city = "Краснодар",
            portalUrl = "https://sgo.rso23.ru/",
            authUrl = "https://sgo.rso23.ru/",
            apiBaseUrl = "https://sgo.rso23.ru",
            systemName = "РГИС Моя школа (Краснодарский край)"
        ),
        RegionConfig(
            id = "novosibirsk",
            code = "54",
            name = "Новосибирская область",
            city = "Новосибирск",
            portalUrl = "https://schools54.ru/",
            authUrl = "https://schools54.ru/",
            apiBaseUrl = "https://schools54.ru",
            systemName = "Моя школа (Новосибирская область)"
        ),
        RegionConfig(
            id = "samara",
            code = "63",
            name = "Самарская область",
            city = "Самара",
            portalUrl = "https://asurso.ru/",
            authUrl = "https://asurso.ru/",
            apiBaseUrl = "https://asurso.ru",
            systemName = "АСУ РСО / Моя школа (Самара)"
        ),
        RegionConfig(
            id = "nizhny",
            code = "52",
            name = "Нижегородская область",
            city = "Нижний Новгород",
            portalUrl = "https://edu.gounn.ru/",
            authUrl = "https://edu.gounn.ru/",
            apiBaseUrl = "https://edu.gounn.ru",
            systemName = "Моя школа (Нижегородская обл.)"
        ),
        RegionConfig(
            id = "chelyabinsk",
            code = "74",
            name = "Челябинская область",
            city = "Челябинск",
            portalUrl = "https://sgo.edu-74.ru/",
            authUrl = "https://sgo.edu-74.ru/",
            apiBaseUrl = "https://sgo.edu-74.ru",
            systemName = "Моя школа (Челябинская область)"
        ),
        RegionConfig(
            id = "perm",
            code = "59",
            name = "Пермский край",
            city = "Пермь",
            portalUrl = "https://epos.permkrai.ru/",
            authUrl = "https://epos.permkrai.ru/",
            apiBaseUrl = "https://epos.permkrai.ru",
            systemName = "ЭПОС.Школа / ФГИС (Пермский край)"
        ),
        RegionConfig(
            id = "lenobl",
            code = "47",
            name = "Ленинградская область",
            city = "Гатчина",
            portalUrl = "https://giseo.loiro.ru/",
            authUrl = "https://giseo.loiro.ru/",
            apiBaseUrl = "https://giseo.loiro.ru",
            systemName = "ГИС СОЛО / Моя школа (Ленобласть)"
        ),
        RegionConfig(
            id = "rostov",
            code = "61",
            name = "Ростовская область",
            city = "Ростов-на-Дону",
            portalUrl = "https://bars.donland.ru/",
            authUrl = "https://bars.donland.ru/",
            apiBaseUrl = "https://bars.donland.ru",
            systemName = "БАРС / Моя школа (Ростовская обл.)"
        ),
        RegionConfig(
            id = "voronezh",
            code = "36",
            name = "Воронежская область",
            city = "Воронеж",
            portalUrl = "https://dnevnik.vrn.ru/",
            authUrl = "https://dnevnik.vrn.ru/",
            apiBaseUrl = "https://dnevnik.vrn.ru",
            systemName = "Моя школа (Воронежская область)"
        ),
        RegionConfig(
            id = "saratov",
            code = "64",
            name = "Саратовская область",
            city = "Саратов",
            portalUrl = "https://dnevnik.saratov.gov.ru/",
            authUrl = "https://dnevnik.saratov.gov.ru/",
            apiBaseUrl = "https://dnevnik.saratov.gov.ru",
            systemName = "Моя школа (Саратовская область)"
        ),
        RegionConfig(
            id = "kaliningrad",
            code = "39",
            name = "Калининградская область",
            city = "Калининград",
            portalUrl = "https://edu.gov39.ru/",
            authUrl = "https://edu.gov39.ru/",
            apiBaseUrl = "https://edu.gov39.ru",
            systemName = "Моя школа (Калининградская обл.)"
        ),
        RegionConfig(
            id = "belgorod",
            code = "31",
            name = "Белгородская область",
            city = "Белгород",
            portalUrl = "https://vsopen.ru/",
            authUrl = "https://vsopen.ru/",
            apiBaseUrl = "https://vsopen.ru",
            systemName = "Виртуальная школа / Моя школа"
        ),
        RegionConfig(
            id = "tula",
            code = "71",
            name = "Тульская область",
            city = "Тула",
            portalUrl = "https://sgo1.edu71.ru/",
            authUrl = "https://sgo1.edu71.ru/",
            apiBaseUrl = "https://sgo1.edu71.ru",
            systemName = "Моя школа (Тульская область)"
        ),
        RegionConfig(
            id = "krasnoyarsk",
            code = "24",
            name = "Красноярский край",
            city = "Красноярск",
            portalUrl = "https://dnevnik.krasn.ru/",
            authUrl = "https://dnevnik.krasn.ru/",
            apiBaseUrl = "https://dnevnik.krasn.ru",
            systemName = "Моя школа (Красноярский край)"
        ),
        RegionConfig(
            id = "primorye",
            code = "25",
            name = "Приморский край",
            city = "Владивосток",
            portalUrl = "https://sgo.prim-edu.ru/",
            authUrl = "https://sgo.prim-edu.ru/",
            apiBaseUrl = "https://sgo.prim-edu.ru",
            systemName = "Моя школа (Приморский край)"
        ),
        RegionConfig(
            id = "yakutia",
            code = "14",
            name = "Республика Саха (Якутия)",
            city = "Якутск",
            portalUrl = "https://sgo.e-yakutia.ru/",
            authUrl = "https://sgo.e-yakutia.ru/",
            apiBaseUrl = "https://sgo.e-yakutia.ru",
            systemName = "Моя школа (Якутия)"
        ),
        RegionConfig(
            id = "altai",
            code = "22",
            name = "Алтайский край",
            city = "Барнаул",
            portalUrl = "https://netschool.edu22.info/",
            authUrl = "https://netschool.edu22.info/",
            apiBaseUrl = "https://netschool.edu22.info",
            systemName = "Моя школа (Алтайский край)"
        ),
        RegionConfig(
            id = "omsk",
            code = "55",
            name = "Омская область",
            city = "Омск",
            portalUrl = "https://dnevnik.omskportal.ru/",
            authUrl = "https://dnevnik.omskportal.ru/",
            apiBaseUrl = "https://dnevnik.omskportal.ru",
            systemName = "Моя школа (Омская область)"
        ),
        RegionConfig(
            id = "federal",
            code = "РФ",
            name = "Федеральный портал ФГИС «Моя школа»",
            city = "Россия",
            portalUrl = "https://www.gosuslugi.ru/myschool",
            authUrl = "https://myschool.edu.ru/",
            apiBaseUrl = "https://myschool.edu.ru",
            systemName = "ФГИС «Моя школа» (Госуслуги)"
        )
    )

    fun findById(id: String): RegionConfig =
        regions.firstOrNull { it.id == id } ?: regions.first()
}
