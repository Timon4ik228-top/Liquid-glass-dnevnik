package ru.moyashkola.regional.data.demo

import ru.moyashkola.regional.data.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Генератор реалистичных демонстрационных данных для региональной системы ФГИС «Моя Школа».
 * Все функции работают точно так же, как в реальном аккаунте, но данные ненастоящие
 * и автоматически подстраиваются под выбранный пользователем регион РФ.
 */
object DemoDataRepository {

    fun buildDemoStudents(region: RegionConfig): List<StudentBundle> {
        return listOf(
            buildArtemBundle(region),
            buildMariaBundle(region)
        )
    }

    private fun currentMonday(): LocalDate =
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun buildArtemBundle(region: RegionConfig): StudentBundle {
        val monday = currentMonday()
        val schoolShort = "МБОУ «Гимназия №14» г. ${region.city}"
        val schoolFull = "Муниципальное бюджетное общеобразовательное учреждение «Гимназия №14 им. К.Д. Ушинского» (${region.name}, г. ${region.city})"

        val profile = StudentProfile(
            id = "demo_artem",
            firstName = "Артём",
            lastName = "Соколов",
            patronymic = "Дмитриевич",
            className = "9 «А»",
            schoolName = schoolShort,
            birthDate = "14.05.2011",
            averageGrade = 4.68,
            classRank = 4,
            classSize = 28,
            avatarInitials = "АС",
            accentSeed = 0
        )

        val grades = listOf(
            GradeEntry("g1", "alg", "Алгебра", 5, 3, monday.minusDays(5), "Контрольная работа", "Отличное решение систем неравенств"),
            GradeEntry("g2", "alg", "Алгебра", 4, 2, monday.minusDays(3), "Самостоятельная работа", "Небольшая арифметическая ошибка в 3-м задании"),
            GradeEntry("g3", "alg", "Алгебра", 5, 1, monday, "Ответ у доски", "Грамотное объяснение хода решения"),
            GradeEntry("g4", "alg", "Алгебра", 5, 2, monday.plusDays(2), "Тест ЦОК", "100% верных ответов"),

            GradeEntry("g5", "geom", "Геометрия", 4, 2, monday.minusDays(6), "Проверочная работа", "Теорема синусов"),
            GradeEntry("g6", "geom", "Геометрия", 5, 1, monday.minusDays(1), "Домашняя работа", ""),
            GradeEntry("g7", "geom", "Геометрия", 4, 3, monday.plusDays(1), "Контрольная работа", "Не полностью доказан пункт б"),

            GradeEntry("g8", "rus", "Русский язык", 5, 2, monday.minusDays(4), "Изложение (ОГЭ)", "Сжатие текста выполнено без потери смысла"),
            GradeEntry("g9", "rus", "Русский язык", 4, 1, monday.minusDays(2), "Словарный диктант", "1 пунктуационная ошибка"),
            GradeEntry("g10", "rus", "Русский язык", 5, 3, monday, "Сочинение 13.3", "Высокий уровень аргументации"),

            GradeEntry("g11", "lit", "Литература", 5, 2, monday.minusDays(5), "Анализ произведения", "«Евгений Онегин» — образ Татьяны"),
            GradeEntry("g12", "lit", "Литература", 5, 1, monday.plusDays(1), "Выразительное чтение", "Наизусть без запинок"),

            GradeEntry("g13", "phys", "Физика", 5, 3, monday.minusDays(6), "Лабораторная работа", "Измерение ускорения свободного падения"),
            GradeEntry("g14", "phys", "Физика", 4, 2, monday.minusDays(2), "Решение задач", "Законы Ньютона"),
            GradeEntry("g15", "phys", "Физика", 5, 1, monday.plusDays(2), "Устный опрос", ""),

            GradeEntry("g16", "inf", "Информатика", 5, 3, monday.minusDays(4), "Практическая работа (Python)", "Алгоритмы обработки массивов"),
            GradeEntry("g17", "inf", "Информатика", 5, 2, monday, "Пробник ОГЭ", "18 из 19 баллов!"),
            GradeEntry("g18", "inf", "Информатика", 5, 1, monday.plusDays(3), "Работа на уроке", ""),

            GradeEntry("g19", "eng", "Английский язык", 5, 2, monday.minusDays(5), "Аудирование", "Unit 4: Technology & Future"),
            GradeEntry("g20", "eng", "Английский язык", 4, 1, monday.minusDays(1), "Диалог", "Небольшие неточности в артиклях"),
            GradeEntry("g21", "eng", "Английский язык", 5, 2, monday.plusDays(1), "Письмо другу", "Отличная лексика"),

            GradeEntry("g22", "hist", "История", 4, 2, monday.minusDays(7), "Тестирование", "Россия в XIX веке"),
            GradeEntry("g23", "hist", "История", 5, 1, monday.minusDays(2), "Доклад", "Реформы Александра II"),

            GradeEntry("g24", "chem", "Химия", 4, 2, monday.minusDays(4), "Практическая работа", "Реакции ионного обмена"),
            GradeEntry("g25", "chem", "Химия", 4, 1, monday.plusDays(2), "Уравнения реакций", ""),
            GradeEntry("g26", "chem", "Химия", 5, 2, monday.plusDays(3), "Самостоятельная работа", "Окислительно-восстановительные реакции"),

            GradeEntry("g27", "bio", "Биология", 5, 1, monday.minusDays(3), "Конспект", "Строение клетки"),
            GradeEntry("g28", "bio", "Биология", 5, 2, monday.plusDays(1), "Тест", "Обмен веществ"),

            GradeEntry("g29", "soc", "Обществознание", 5, 2, monday.minusDays(5), "Эссе", "Правовое государство"),
            GradeEntry("g30", "pe", "Физкультура", 5, 1, monday.minusDays(1), "Норматив", "Челночный бег 3×10 м")
        )

        val homeworks = listOf(
            HomeworkItem(
                id = "hw_a1",
                subjectId = "alg",
                subjectName = "Алгебра",
                dueDate = monday,
                assignedDate = monday.minusDays(3),
                description = "§14, №342 (а, б), №346. Повторить формулу корней квадратного уравнения и метод интервалов.",
                isCompleted = true,
                attachments = listOf(
                    HomeworkAttachment("att1", "Памятка: Метод интервалов.pdf", "PDF", "https://myschool.edu.ru/cok/alg14"),
                    HomeworkAttachment("att2", "Интерактивный тренажёр ЦОК", "ЦОК", "https://myschool.edu.ru/cok/test342")
                )
            ),
            HomeworkItem(
                id = "hw_a2",
                subjectId = "rus",
                subjectName = "Русский язык",
                dueDate = monday.plusDays(1),
                assignedDate = monday.minusDays(2),
                description = "Написать сжатое изложение по аудиозаписи (вариант №7 из сборника ОГЭ). Выполнить упр. 184 письменно.",
                isCompleted = false,
                isImportant = true,
                attachments = listOf(
                    HomeworkAttachment("att3", "Критерии оценивания ОГЭ 2026", "PDF", "https://myschool.edu.ru/cok/oge-rus")
                )
            ),
            HomeworkItem(
                id = "hw_a3",
                subjectId = "phys",
                subjectName = "Физика",
                dueDate = monday.plusDays(1),
                assignedDate = monday.minusDays(1),
                description = "Задачи №215–218 из сборника Лукашика. Подготовиться к лабораторной работе №4 «Исследование равноускоренного движения».",
                isCompleted = false,
                attachments = listOf(
                    HomeworkAttachment("att4", "Видеоразбор задач по динамике", "Видео", "https://myschool.edu.ru/cok/phys-dyn")
                )
            ),
            HomeworkItem(
                id = "hw_a4",
                subjectId = "eng",
                subjectName = "Английский язык",
                dueDate = monday.plusDays(2),
                assignedDate = monday,
                description = "Student's Book p. 64 ex. 3, 4 (Conditionals Type 2 & 3). Выучить 15 новых слов из модуля 4b.",
                isCompleted = false
            ),
            HomeworkItem(
                id = "hw_a5",
                subjectId = "inf",
                subjectName = "Информатика",
                dueDate = monday.plusDays(2),
                assignedDate = monday,
                description = "Решить 3 задачи на циклы и списки на Python (задание 15.2 ОГЭ). Загрузить файл .py в личный кабинет ЦОК.",
                isCompleted = false,
                isImportant = true,
                attachments = listOf(
                    HomeworkAttachment("att5", "Набор задач Python (ОГЭ 15.2)", "Тест", "https://myschool.edu.ru/cok/py-152")
                )
            ),
            HomeworkItem(
                id = "hw_a6",
                subjectId = "hist",
                subjectName = "История",
                dueDate = monday.plusDays(3),
                assignedDate = monday,
                description = "§21 «Отмена крепостного права 1861 года». Составить сравнительную таблицу итогов реформы.",
                isCompleted = false
            ),
            HomeworkItem(
                id = "hw_a7",
                subjectId = "chem",
                subjectName = "Химия",
                dueDate = monday.plusDays(3),
                assignedDate = monday.plusDays(1),
                description = "§28, расставить коэффициенты методом электронного баланса в 5 уравнениях (карточка в приложении).",
                isCompleted = false
            ),
            HomeworkItem(
                id = "hw_a8",
                subjectId = "lit",
                subjectName = "Литература",
                dueDate = monday.plusDays(4),
                assignedDate = monday.plusDays(1),
                description = "Прочитать главы 1–3 романа М.Ю. Лермонтова «Герой нашего времени». Выписать цитаты к портрету Печорина.",
                isCompleted = false
            )
        )

        val hwBySubjectAndDay = homeworks.associateBy { "${it.subjectId}_${it.dueDate}" }

        fun makeDay(offset: Long, items: List<LessonItem>): Pair<LocalDate, List<LessonItem>> =
            monday.plusDays(offset) to items

        val lessonsByDate = mapOf(
            makeDay(0, listOf(
                LessonItem("la_0_1", 1, "alg", "Алгебра", "Иванова Е.В.", "Каб. 304", "08:30", "09:15", monday, "Решение систем квадратных неравенств", LessonType.REGULAR, grades.filter { it.id == "g3" }, hwBySubjectAndDay["alg_$monday"], AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_0_2", 2, "rus", "Русский язык", "Петрова О.Н.", "Каб. 212", "09:25", "10:10", monday, "Сложноподчинённые предложения с несколькими придаточными", LessonType.EXAM, grades.filter { it.id == "g10" }, null, AttendanceStatus.PRESENT, materialsCount = 1),
                LessonItem("la_0_3", 3, "inf", "Информатика", "Смирнов А.С.", "Каб. 401 (ИТ)", "10:30", "11:15", monday, "Пробное тестирование ОГЭ: алгоритмизация на Python", LessonType.REGULAR, grades.filter { it.id == "g17" }, null, AttendanceStatus.PRESENT, materialsCount = 3),
                LessonItem("la_0_4", 4, "phys", "Физика", "Кузнецов В.П.", "Каб. 310", "11:35", "12:20", monday, "Закон всемирного тяготения. Искусственные спутники", LessonType.REGULAR, emptyList(), null, AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_0_5", 5, "eng", "Английский язык", "Волкова Т.А.", "Каб. 205", "12:30", "13:15", monday, "Future Technology: Reading & Speaking", LessonType.REGULAR, emptyList(), null, AttendanceStatus.PRESENT, materialsCount = 1),
                LessonItem("la_0_6", 6, "pe", "Физкультура", "Морозов И.И.", "Спортзал", "13:25", "14:10", monday, "Волейбол: отработка подачи и приёма", LessonType.REGULAR),
                LessonItem("la_0_7", 7, "club_rob", "Робототехника и Arduino", "Смирнов А.С.", "Технопарк 102", "15:00", "16:30", monday, "Сборка автономного робота-исследователя", LessonType.CLUB)
            )),
            makeDay(1, listOf(
                LessonItem("la_1_1", 1, "geom", "Геометрия", "Иванова Е.В.", "Каб. 304", "08:30", "09:15", monday.plusDays(1), "Контрольная работа №3: Соотношения в треугольнике", LessonType.EXAM, grades.filter { it.id == "g7" }, null, AttendanceStatus.PRESENT, materialsCount = 1),
                LessonItem("la_1_2", 2, "rus", "Русский язык", "Петрова О.Н.", "Каб. 212", "09:25", "10:10", monday.plusDays(1), "Подготовка к сжатому изложению (ОГЭ)", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["rus_${monday.plusDays(1)}"], AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_1_3", 3, "phys", "Физика", "Кузнецов В.П.", "Каб. 310", "10:30", "11:15", monday.plusDays(1), "Лабораторная работа №4: Равноускоренное движение", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["phys_${monday.plusDays(1)}"], AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_1_4", 4, "lit", "Литература", "Петрова О.Н.", "Каб. 212", "11:35", "12:20", monday.plusDays(1), "Лирика М.Ю. Лермонтова: мотивы одиночества", LessonType.REGULAR, grades.filter { it.id == "g12" }, null, AttendanceStatus.PRESENT),
                LessonItem("la_1_5", 5, "bio", "Биология", "Николаева С.М.", "Каб. 315", "12:30", "13:15", monday.plusDays(1), "Энергетический обмен в клетке", LessonType.REGULAR, grades.filter { it.id == "g28" }, null, AttendanceStatus.PRESENT, materialsCount = 1),
                LessonItem("la_1_6", 6, "eng", "Английский язык", "Волкова Т.А.", "Каб. 205", "13:25", "14:10", monday.plusDays(1), "Writing: Personal Email (OGE Format)", LessonType.REGULAR, grades.filter { it.id == "g21" }, null, AttendanceStatus.PRESENT),
                LessonItem("la_1_7", 7, "extra_oge", "Практикум ОГЭ по математике", "Иванова Е.В.", "Каб. 304", "14:30", "15:15", monday.plusDays(1), "Разбор задач №20–22 повышенной сложности", LessonType.EXTRA)
            )),
            makeDay(2, listOf(
                LessonItem("la_2_1", 1, "alg", "Алгебра", "Иванова Е.В.", "Каб. 304", "08:30", "09:15", monday.plusDays(2), "Арифметическая прогрессия: формула n-го члена", LessonType.REGULAR, grades.filter { it.id == "g4" }, null, AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_2_2", 2, "eng", "Английский язык", "Волкова Т.А.", "Каб. 205", "09:25", "10:10", monday.plusDays(2), "Grammar: Conditionals Type 2 & 3", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["eng_${monday.plusDays(2)}"], AttendanceStatus.PRESENT),
                LessonItem("la_2_3", 3, "inf", "Информатика", "Смирнов А.С.", "Каб. 401 (ИТ)", "10:30", "11:15", monday.plusDays(2), "Обработка последовательностей чисел в Python", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["inf_${monday.plusDays(2)}"], AttendanceStatus.PRESENT, materialsCount = 3),
                LessonItem("la_2_4", 4, "chem", "Химия", "Фёдорова Л.Г.", "Каб. 318", "11:35", "12:20", monday.plusDays(2), "Окислительно-восстановительные реакции", LessonType.REGULAR, grades.filter { it.id == "g25" }, null, AttendanceStatus.PRESENT, materialsCount = 1),
                LessonItem("la_2_5", 5, "phys", "Физика", "Кузнецов В.П.", "Каб. 310", "12:30", "13:15", monday.plusDays(2), "Импульс тела. Закон сохранения импульса", LessonType.REGULAR, grades.filter { it.id == "g15" }, null, AttendanceStatus.PRESENT),
                LessonItem("la_2_6", 6, "soc", "Обществознание", "Громов Д.А.", "Каб. 208", "13:25", "14:10", monday.plusDays(2), "Конституция РФ и права гражданина", LessonType.REGULAR, isReplaced = true)
            )),
            makeDay(3, listOf(
                LessonItem("la_3_1", 1, "hist", "История", "Громов Д.А.", "Каб. 208", "08:30", "09:15", monday.plusDays(3), "Великие реформы 1860–1870-х гг.", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["hist_${monday.plusDays(3)}"], AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_3_2", 2, "chem", "Химия", "Фёдорова Л.Г.", "Каб. 318", "09:25", "10:10", monday.plusDays(3), "Самостоятельная работа: Электронный баланс", LessonType.EXAM, grades.filter { it.id == "g26" }, hwBySubjectAndDay["chem_${monday.plusDays(3)}"], AttendanceStatus.PRESENT),
                LessonItem("la_3_3", 3, "alg", "Алгебра", "Иванова Е.В.", "Каб. 304", "10:30", "11:15", monday.plusDays(3), "Сумма первых n членов арифметической прогрессии", LessonType.REGULAR),
                LessonItem("la_3_4", 4, "inf", "Информатика", "Смирнов А.С.", "Каб. 401 (ИТ)", "11:35", "12:20", monday.plusDays(3), "Табличные процессоры: формулы и диаграммы (ОГЭ 14)", LessonType.REGULAR, grades.filter { it.id == "g18" }, null, AttendanceStatus.PRESENT, materialsCount = 2),
                LessonItem("la_3_5", 5, "bio", "Биология", "Николаева С.М.", "Каб. 315", "12:30", "13:15", monday.plusDays(3), "Деление клетки: митоз и мейоз", LessonType.REGULAR),
                LessonItem("la_3_6", 6, "club_swim", "Секция плавания", "Морозов И.И.", "Бассейн «Дельфин»", "15:30", "16:30", monday.plusDays(3), "Тренировка выносливости (кроль на груди)", LessonType.CLUB)
            )),
            makeDay(4, listOf(
                LessonItem("la_4_1", 1, "rus", "Русский язык", "Петрова О.Н.", "Каб. 212", "08:30", "09:15", monday.plusDays(4), "Бессоюзное сложное предложение: двоеточие и тире", LessonType.REGULAR, materialsCount = 1),
                LessonItem("la_4_2", 2, "lit", "Литература", "Петрова О.Н.", "Каб. 212", "09:25", "10:10", monday.plusDays(4), "«Герой нашего времени»: композиция романа", LessonType.REGULAR, emptyList(), hwBySubjectAndDay["lit_${monday.plusDays(4)}"], AttendanceStatus.PRESENT),
                LessonItem("la_4_3", 3, "geom", "Геометрия", "Иванова Е.В.", "Каб. 304", "10:30", "11:15", monday.plusDays(4), "Правильные многоугольники и длина окружности", LessonType.REGULAR, materialsCount = 2),
                LessonItem("la_4_4", 4, "eng", "Английский язык", "Волкова Т.А.", "Каб. 205", "11:35", "12:20", monday.plusDays(4), "Listening & Vocabulary Quiz", LessonType.REGULAR),
                LessonItem("la_4_5", 5, "pe", "Физкультура", "Морозов И.И.", "Спортзал", "12:30", "13:15", monday.plusDays(4), "Подготовка к сдаче нормативов ГТО", LessonType.REGULAR),
                LessonItem("la_4_6", 6, "extra_rvg", "Разговоры о важном / Профориентация", "Иванова Е.В.", "Каб. 304", "13:25", "14:10", monday.plusDays(4), "Профессии будущего в ИТ и инженерии", LessonType.EXTRA)
            )),
            makeDay(5, listOf(
                LessonItem("la_5_1", 1, "club_olymp", "Олимпиадная информатика", "Смирнов А.С.", "Каб. 401 (ИТ)", "10:00", "11:30", monday.plusDays(5), "Графы и динамическое программирование (подготовка к ВсОШ)", LessonType.CLUB)
            ))
        )

        val subjectSummaries = buildSubjectSummaries(grades, mapOf(
            "alg" to ("Иванова Е.В." to listOf(5, 5, null, null)),
            "geom" to ("Иванова Е.В." to listOf(4, 4, null, null)),
            "rus" to ("Петрова О.Н." to listOf(5, 5, null, null)),
            "lit" to ("Петрова О.Н." to listOf(5, 5, null, null)),
            "phys" to ("Кузнецов В.П." to listOf(5, 4, null, null)),
            "inf" to ("Смирнов А.С." to listOf(5, 5, null, null)),
            "eng" to ("Волкова Т.А." to listOf(5, 5, null, null)),
            "hist" to ("Громов Д.А." to listOf(4, 5, null, null)),
            "chem" to ("Фёдорова Л.Г." to listOf(4, 4, null, null)),
            "bio" to ("Николаева С.М." to listOf(5, 5, null, null)),
            "soc" to ("Громов Д.А." to listOf(5, 5, null, null)),
            "pe" to ("Морозов И.И." to listOf(5, 5, null, null))
        ))

        val events = listOf(
            SchoolEvent("ev1", "Пробный ОГЭ по математике", monday.plusDays(4), "09:00", "Актовый зал / Каб. 301–306", "Контрольная", "Обязательное тренировочное тестирование в формате ОГЭ. При себе иметь паспорт и чёрную гелевую ручку."),
            SchoolEvent("ev2", "Родительское собрание 9 «А»", monday.plusDays(3), "18:30", "Каб. 304 / Онлайн в Сферум", "Собрание", "Выбор предметов ОГЭ, итоги полугодия и вопросы профориентации."),
            SchoolEvent("ev3", "Муниципальный этап ВсОШ по информатике", monday.plusDays(6), "10:00", "Лицей №2, г. ${region.city}", "Олимпиада", "Очный тур для участников, набравших проходной балл школьного этапа."),
            SchoolEvent("ev4", "Зимние каникулы", monday.plusDays(22), "Весь день", "Все классы", "Каникулы", "Плановые зимние каникулы продолжительностью 14 календарных дней.")
        )

        val attendance = listOf(
            AttendanceRecord("at1", monday.minusDays(12), AttendanceStatus.ABSENT_SICK, 6, "Справка от педиатра (ОРВИ)"),
            AttendanceRecord("at2", monday.minusDays(11), AttendanceStatus.ABSENT_SICK, 6, "Справка от педиатра (ОРВИ)"),
            AttendanceRecord("at3", monday.minusDays(4), AttendanceStatus.LATE, 1, "Опоздание на 1-й урок (7 мин)")
        )

        val remarks = listOf(
            TeacherRemark("rm1", monday, "Информатика", "Смирнов А.С.", RemarkType.PRAISE, "Лучший результат в классе на пробнике ОГЭ (18/19 баллов). Молодец!"),
            TeacherRemark("rm2", monday.minusDays(3), "Русский язык", "Петрова О.Н.", RemarkType.PRAISE, "Отличная подготовка к сочинению и активная работа на уроке."),
            TeacherRemark("rm3", monday.minusDays(6), "Геометрия", "Иванова Е.В.", RemarkType.REMARK, "Забыл циркуль и транспортир на урок построения.")
        )

        val portfolio = listOf(
            PortfolioAchievement("pf1", "ВсОШ по информатике — школьный этап", PortfolioCategory.STUDY, "Школьный", "Октябрь 2026", "Департамент образования (${region.name})", "Победитель (1 место)", 45, true),
            PortfolioAchievement("pf2", "Региональный хакатон «Юный инженер»", PortfolioCategory.SCIENCE, "Региональный", "Ноябрь 2026", "Технопарк «Кванториум» г. ${region.city}", "Призёр (2 место)", 60, true),
            PortfolioAchievement("pf3", "Комплекс ГТО — IV ступень", PortfolioCategory.SPORT, "Всероссийский", "Сентябрь 2026", "Минспорт РФ", "Золотой знак отличия", 50, true),
            PortfolioAchievement("pf4", "Образовательная смена «Сириус.Курсы: Python»", PortfolioCategory.STUDY, "Всероссийский", "Август 2026", "ОЦ «Сириус»", "Сертификат с отличием", 40, true),
            PortfolioAchievement("pf5", "Экологическая акция «Чистый берег»", PortfolioCategory.VOLUNTEER, "Муниципальный", "Май 2026", "Волонтёры Подмосковья / РФ", "Благодарность", 20, true)
        )

        val libraryMaterials = listOf(
            LibraryMaterial(
                id = "lib1",
                title = "Алгоритмы на Python: задание 15.2 ОГЭ",
                subjectName = "Информатика",
                format = "Интерактивный тест",
                durationMinutes = 15,
                provider = "ФГИС Библиотека ЦОК",
                topic = "Циклы while/for и обработка последовательностей",
                progressPercent = 75,
                quiz = listOf(
                    QuizQuestion(
                        "Какой оператор в Python находит остаток от деления числа на 4?",
                        listOf("a // 4", "a % 4", "a / 4", "mod(a, 4)"),
                        1
                    ),
                    QuizQuestion(
                        "Что выведет цикл for i in range(1, 5): print(i)?",
                        listOf("1 2 3 4 5", "0 1 2 3 4", "1 2 3 4", "2 3 4 5"),
                        2
                    ),
                    QuizQuestion(
                        "Как проверить, что число x оканчивается на цифру 6?",
                        listOf("x % 10 == 6", "x // 10 == 6", "x % 6 == 0", "x == 6"),
                        0
                    )
                )
            ),
            LibraryMaterial(
                id = "lib2",
                title = "Законы Ньютона и импульс тела",
                subjectName = "Физика",
                format = "Видеоурок + тест",
                durationMinutes = 20,
                provider = "ФГИС Библиотека ЦОК",
                topic = "Динамика материальной точки",
                progressPercent = 40,
                quiz = listOf(
                    QuizQuestion(
                        "В каких единицах СИ измеряется импульс тела?",
                        listOf("Н·м", "кг·м/с", "Дж/с", "кг·м/с²"),
                        1
                    ),
                    QuizQuestion(
                        "Формула второго закона Ньютона:",
                        listOf("F = m · a", "p = m · v", "A = F · s", "E = m · g · h"),
                        0
                    )
                )
            ),
            LibraryMaterial(
                id = "lib3",
                title = "Сжатое изложение: 3 приёма компрессии текста",
                subjectName = "Русский язык",
                format = "Конспект ЦОК",
                durationMinutes = 12,
                provider = "РЭШ / Просвещение",
                topic = "Подготовка к ОГЭ (Задание 1)",
                progressPercent = 100
            ),
            LibraryMaterial(
                id = "lib4",
                title = "Арифметическая и геометрическая прогрессии",
                subjectName = "Алгебра",
                format = "Тренажёр ОГЭ",
                durationMinutes = 25,
                provider = "ФГИС Библиотека ЦОК",
                topic = "Числовые последовательности",
                progressPercent = 20,
                quiz = listOf(
                    QuizQuestion(
                        "Найдите 5-й член арифметической прогрессии, если a₁ = 3, d = 4:",
                        listOf("15", "19", "23", "16"),
                        1
                    )
                )
            )
        )

        val mealDay = MealScheduleDay(
            date = LocalDate.now(),
            breakfast = listOf(
                MealDish("Каша овсяная молочная с ягодами", 200, 245, 78),
                MealDish("Сырник творожный со сметаной", 100, 210, 65),
                MealDish("Какао на молоке", 200, 140, 42)
            ),
            lunch = listOf(
                MealDish("Борщ со сметаной и зеленью", 250, 165, 85),
                MealDish("Котлета куриная паровая с пюре", 240, 390, 145),
                MealDish("Салат из свежей капусты с морковью", 80, 55, 35),
                MealDish("Компот из сухофруктов", 200, 95, 30)
            ),
            balanceRub = 1480.50,
            dailyLimitRub = 350.00
        )

        val skudEvents = listOf(
            SkudEvent("sk1", LocalDate.now(), "08:14", true, "Главный вход (Турникет №2)"),
            SkudEvent("sk2", LocalDate.now().minusDays(1), "14:42", false, "Главный вход (Турникет №1)"),
            SkudEvent("sk3", LocalDate.now().minusDays(1), "08:19", true, "Главный вход (Турникет №2)"),
            SkudEvent("sk4", LocalDate.now().minusDays(2), "15:20", false, "Выход «Технопарк»"),
            SkudEvent("sk5", LocalDate.now().minusDays(2), "08:11", true, "Главный вход (Турникет №1)")
        )

        val announcements = listOf(
            SchoolAnnouncement(
                id = "ann1",
                title = "Запись на пробный ОГЭ по математике",
                author = "Иванова Е.В. (Классный руководитель)",
                date = "Сегодня, 10:15",
                body = "Уважаемые родители и ребята! В пятницу в 09:00 состоится тренировочный ОГЭ по математике. Просьба прийти за 20 минут, иметь при себе паспорт и две чёрные гелевые ручки.",
                isPinned = true,
                isUnread = true,
                channel = "Сферум • 9 «А» класс"
            ),
            SchoolAnnouncement(
                id = "ann2",
                title = "Изменение расписания в среду (6-й урок)",
                author = "Учебная часть",
                date = "Вчера, 16:40",
                body = "В среду 6-й урок «Обществознание» пройдёт в кабинете 208 вместо 214. Замена преподавателя не требуется.",
                isPinned = false,
                isUnread = true,
                channel = "Объявления школы"
            ),
            SchoolAnnouncement(
                id = "ann3",
                title = "Открыта регистрация на региональный этап ВсОШ",
                author = "Завуч по научной работе",
                date = "3 дня назад",
                body = "Поздравляем победителей школьного этапа! Подтвердить участие в муниципальном и региональном турах необходимо в личном кабинете до конца недели.",
                isPinned = false,
                isUnread = false,
                channel = "ФГИС «Моя школа»"
            )
        )

        val schoolInfo = SchoolInfo(
            name = schoolFull,
            shortName = schoolShort,
            address = "г. ${region.city}, ул. Школьная, д. 14, корп. 1",
            director = "Александрова Наталья Сергеевна",
            phone = "+7 (495) 555-14-00",
            email = "gymnasium14@${region.id}.edu.ru",
            website = region.portalUrl,
            regionName = region.name,
            teachers = listOf(
                TeacherContact("Иванова Елена Викторовна", "Алгебра, Геометрия", "Каб. 304", isClassTeacher = true),
                TeacherContact("Петрова Ольга Николаевна", "Русский язык, Литература", "Каб. 212"),
                TeacherContact("Смирнов Алексей Сергеевич", "Информатика, Робототехника", "Каб. 401"),
                TeacherContact("Кузнецов Владимир Павлович", "Физика", "Каб. 310"),
                TeacherContact("Волкова Татьяна Андреевна", "Английский язык", "Каб. 205"),
                TeacherContact("Фёдорова Людмила Георгиевна", "Химия", "Каб. 318"),
                TeacherContact("Николаева Светлана Михайловна", "Биология", "Каб. 315"),
                TeacherContact("Громов Дмитрий Александрович", "История, Обществознание", "Каб. 208"),
                TeacherContact("Морозов Игорь Иванович", "Физическая культура", "Спортзал")
            ),
            bells = listOf(
                BellScheduleRow(1, "08:30", "09:15", 10),
                BellScheduleRow(2, "09:25", "10:10", 20),
                BellScheduleRow(3, "10:30", "11:15", 20),
                BellScheduleRow(4, "11:35", "12:20", 10),
                BellScheduleRow(5, "12:30", "13:15", 10),
                BellScheduleRow(6, "13:25", "14:10", 15),
                BellScheduleRow(7, "14:25", "15:10", 10)
            ),
            holidays = listOf(
                HolidayPeriod("Осенние каникулы", "28 октября – 4 ноября", 8),
                HolidayPeriod("Зимние каникулы", "29 декабря – 11 января", 14),
                HolidayPeriod("Весенние каникулы", "23 марта – 31 марта", 9),
                HolidayPeriod("Летние каникулы", "1 июня – 31 августа", 92)
            )
        )

        return StudentBundle(
            profile = profile,
            lessonsByDate = lessonsByDate,
            homeworks = homeworks,
            subjectSummaries = subjectSummaries,
            recentGrades = grades.sortedByDescending { it.date },
            events = events,
            attendance = attendance,
            remarks = remarks,
            portfolio = portfolio,
            libraryMaterials = libraryMaterials,
            mealDay = mealDay,
            skudEvents = skudEvents,
            announcements = announcements,
            schoolInfo = schoolInfo
        )
    }

    private fun buildMariaBundle(region: RegionConfig): StudentBundle {
        val monday = currentMonday()
        val schoolShort = "МБОУ «Гимназия №14» г. ${region.city}"
        val artem = buildArtemBundle(region)

        val profile = StudentProfile(
            id = "demo_maria",
            firstName = "Мария",
            lastName = "Соколова",
            patronymic = "Дмитриевна",
            className = "5 «Б»",
            schoolName = schoolShort,
            birthDate = "22.09.2015",
            averageGrade = 4.89,
            classRank = 2,
            classSize = 26,
            avatarInitials = "МС",
            accentSeed = 1
        )

        val grades = listOf(
            GradeEntry("mg1", "math", "Математика", 5, 3, monday.minusDays(4), "Контрольная работа", "Дроби и уравнения — без ошибок!"),
            GradeEntry("mg2", "math", "Математика", 5, 1, monday, "Устный счёт", ""),
            GradeEntry("mg3", "rus5", "Русский язык", 5, 2, monday.minusDays(3), "Диктант", "Аккуратное оформление"),
            GradeEntry("mg4", "rus5", "Русский язык", 4, 1, monday.plusDays(1), "Разбор слова", "1 помарка"),
            GradeEntry("mg5", "lit5", "Литература", 5, 2, monday.minusDays(2), "Стих наизусть", "«Бородино» — выразительно"),
            GradeEntry("mg6", "eng5", "Английский язык", 5, 2, monday.minusDays(1), "Тест", "Present Simple & Continuous"),
            GradeEntry("mg7", "hist5", "История Древнего мира", 5, 2, monday.minusDays(5), "Презентация", "Древняя Греция"),
            GradeEntry("mg8", "bio5", "Биология", 5, 1, monday, "Работа с микроскопом", "Отлично!"),
            GradeEntry("mg9", "art5", "ИЗО", 5, 1, monday.minusDays(2), "Акварель", "Пейзаж родного края")
        )

        val homeworks = listOf(
            HomeworkItem("hw_m1", "math", "Математика", monday, monday.minusDays(2), "№412, №415 — задачи на движение.", isCompleted = true),
            HomeworkItem("hw_m2", "rus5", "Русский язык", monday.plusDays(1), monday, "Упр. 231, выучить правило о чередующихся гласных в корне.", isCompleted = false, isImportant = true),
            HomeworkItem("hw_m3", "eng5", "Английский язык", monday.plusDays(2), monday, "Рабочая тетрадь стр. 32 упр. 1–3.", isCompleted = false),
            HomeworkItem("hw_m4", "hist5", "История Древнего мира", monday.plusDays(3), monday, "§34, ответить на вопросы после параграфа.", isCompleted = false)
        )

        val lessonsByDate = mapOf(
            monday to listOf(
                LessonItem("lm_0_1", 1, "math", "Математика", "Соколова Н.В.", "Каб. 108", "08:30", "09:15", monday, "Обыкновенные дроби: сравнение и сложение", LessonType.REGULAR, grades.filter { it.id == "mg2" }, homeworks[0]),
                LessonItem("lm_0_2", 2, "rus5", "Русский язык", "Белова М.А.", "Каб. 112", "09:25", "10:10", monday, "Правописание приставок пре- и при-", LessonType.REGULAR),
                LessonItem("lm_0_3", 3, "bio5", "Биология", "Николаева С.М.", "Каб. 315", "10:30", "11:15", monday, "Практикум: клетки кожицы лука под микроскопом", LessonType.REGULAR, grades.filter { it.id == "mg8" }),
                LessonItem("lm_0_4", 4, "art5", "ИЗО", "Краснова Е.Ю.", "Каб. 104", "11:35", "12:20", monday, "Народные промыслы России: Гжель и Хохлома", LessonType.REGULAR),
                LessonItem("lm_0_5", 5, "club_art", "Изостудия «Палитра»", "Краснова Е.Ю.", "Каб. 104", "13:30", "14:45", monday, "Рисунок гуашью на конкурс", LessonType.CLUB)
            ),
            monday.plusDays(1) to listOf(
                LessonItem("lm_1_1", 1, "rus5", "Русский язык", "Белова М.А.", "Каб. 112", "08:30", "09:15", monday.plusDays(1), "Морфемный разбор слова", LessonType.REGULAR, grades.filter { it.id == "mg4" }, homeworks[1]),
                LessonItem("lm_1_2", 2, "math", "Математика", "Соколова Н.В.", "Каб. 108", "09:25", "10:10", monday.plusDays(1), "Смешанные числа", LessonType.REGULAR),
                LessonItem("lm_1_3", 3, "lit5", "Литература", "Белова М.А.", "Каб. 112", "10:30", "11:15", monday.plusDays(1), "Сказки и былины", LessonType.REGULAR),
                LessonItem("lm_1_4", 4, "eng5", "Английский язык", "Волкова Т.А.", "Каб. 205", "11:35", "12:20", monday.plusDays(1), "My School Day", LessonType.REGULAR)
            ),
            monday.plusDays(2) to listOf(
                LessonItem("lm_2_1", 1, "eng5", "Английский язык", "Волкова Т.А.", "Каб. 205", "08:30", "09:15", monday.plusDays(2), "Reading & Speaking", LessonType.REGULAR, emptyList(), homeworks[2]),
                LessonItem("lm_2_2", 2, "math", "Математика", "Соколова Н.В.", "Каб. 108", "09:25", "10:10", monday.plusDays(2), "Решение текстовых задач", LessonType.REGULAR),
                LessonItem("lm_2_3", 3, "hist5", "История Древнего мира", "Громов Д.А.", "Каб. 208", "10:30", "11:15", monday.plusDays(2), "Олимпийские игры в Древней Греции", LessonType.REGULAR),
                LessonItem("lm_2_4", 4, "club_dance", "Хореография", "Лебедева А.П.", "Зал танцев", "13:00", "14:00", monday.plusDays(2), "Подготовка к школьному концерту", LessonType.CLUB)
            )
        )

        val summaries = buildSubjectSummaries(grades, mapOf(
            "math" to ("Соколова Н.В." to listOf(5, 5, null, null)),
            "rus5" to ("Белова М.А." to listOf(5, 5, null, null)),
            "lit5" to ("Белова М.А." to listOf(5, 5, null, null)),
            "eng5" to ("Волкова Т.А." to listOf(5, 5, null, null)),
            "hist5" to ("Громов Д.А." to listOf(5, 5, null, null)),
            "bio5" to ("Николаева С.М." to listOf(5, 5, null, null)),
            "art5" to ("Краснова Е.Ю." to listOf(5, 5, null, null))
        ))

        return artem.copy(
            profile = profile,
            lessonsByDate = lessonsByDate,
            homeworks = homeworks,
            subjectSummaries = summaries,
            recentGrades = grades.sortedByDescending { it.date },
            attendance = emptyList(),
            remarks = listOf(
                TeacherRemark("mrm1", monday, "Биология", "Николаева С.М.", RemarkType.PRAISE, "Очень аккуратная работа с микроскопом и подробные зарисовки!")
            ),
            portfolio = listOf(
                PortfolioAchievement("mpf1", "Конкурс рисунков «Краски моего края»", PortfolioCategory.ART, "Муниципальный", "Ноябрь 2026", "Управление культуры г. ${region.city}", "Победитель (1 место)", 40, true),
                PortfolioAchievement("mpf2", "Олимпиада «Учи.ру» по математике", PortfolioCategory.STUDY, "Всероссийский", "Октябрь 2026", "Учи.ру / ФГИС Моя школа", "Диплом победителя", 35, true)
            )
        )
    }

    private fun buildSubjectSummaries(
        grades: List<GradeEntry>,
        meta: Map<String, Pair<String, List<Int?>>>
    ): List<SubjectSummary> {
        return grades.groupBy { it.subjectId }.map { (subId, list) ->
            val weightedSum = list.sumOf { it.value * it.weight }.toDouble()
            val totalWeight = list.sumOf { it.weight }.coerceAtLeast(1)
            val avg = ((weightedSum / totalWeight) * 100.0).roundToInt() / 100.0
            val (teacher, quarters) = meta[subId] ?: ("Преподаватель" to listOf(null, null, null, null))
            val prevAvg = (avg - 0.08 + ((subId.hashCode() % 3) * 0.06)).coerceIn(3.5, 5.0)
            SubjectSummary(
                subjectId = subId,
                subjectName = list.first().subjectName,
                teacherName = teacher,
                grades = list.sortedByDescending { it.date },
                weightedAverage = avg,
                previousAverage = (prevAvg * 100.0).roundToInt() / 100.0,
                quarter1 = quarters.getOrNull(0),
                quarter2 = quarters.getOrNull(1),
                quarter3 = quarters.getOrNull(2),
                quarter4 = quarters.getOrNull(3)
            )
        }.sortedBy { it.subjectName }
    }
}
