package ru.moyashkola.regional.data.model

import java.time.LocalDate

enum class AuthMode {
    NONE,
    GOSUSLUGI,
    DEMO
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Присутствовал"),
    LATE("Опоздал"),
    ABSENT_SICK("Болезнь"),
    ABSENT_EXCUSED("Уваж. причина"),
    ABSENT_UNEXCUSED("Прогул")
}

enum class LessonType(val label: String) {
    REGULAR("Урок"),
    EXTRA("Внеурочная"),
    CLUB("Кружок / Секция"),
    EXAM("Контрольная / ВПР")
}

enum class PortfolioCategory(val title: String) {
    STUDY("Учёба и олимпиады"),
    SCIENCE("Наука и проекты"),
    SPORT("Спорт и ГТО"),
    ART("Творчество"),
    VOLUNTEER("Волонтёрство")
}

enum class RemarkType(val label: String) {
    PRAISE("Похвала"),
    REMARK("Замечание")
}

data class RegionConfig(
    val id: String,
    val code: String,
    val name: String,
    val city: String,
    val portalUrl: String,
    val authUrl: String,
    val apiBaseUrl: String,
    val systemName: String,
    val supportsNativeMesApi: Boolean = true
)

data class UserSession(
    val mode: AuthMode = AuthMode.NONE,
    val regionId: String = "mosreg",
    val accessToken: String = "",
    val cookies: String = "",
    val userFullName: String = "",
    val userRole: String = "Родитель",
    val snils: String = "",
    val email: String = "",
    val customPortalUrl: String = ""
)

data class StudentProfile(
    val id: String,
    val firstName: String,
    val lastName: String,
    val patronymic: String,
    val className: String,
    val schoolName: String,
    val birthDate: String,
    val averageGrade: Double,
    val classRank: Int,
    val classSize: Int,
    val avatarInitials: String,
    val accentSeed: Int
) {
    val fullName: String get() = "$lastName $firstName $patronymic"
    val shortName: String get() = "$firstName $lastName"
}

data class GradeEntry(
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val value: Int, // 2..5
    val weight: Int = 1, // 1..5
    val date: LocalDate,
    val workType: String, // "Контрольная работа", "Ответ на уроке", etc.
    val comment: String = "",
    val isPoint: Boolean = false // точка (задолженность)
)

data class HomeworkAttachment(
    val id: String,
    val title: String,
    val type: String, // "PDF", "ЦОК", "Тест", "Видео", "Ссылка"
    val url: String
)

data class HomeworkItem(
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val dueDate: LocalDate,
    val assignedDate: LocalDate,
    val description: String,
    val isCompleted: Boolean = false,
    val isImportant: Boolean = false,
    val attachments: List<HomeworkAttachment> = emptyList(),
    val personalNote: String = ""
)

data class LessonItem(
    val id: String,
    val number: Int,
    val subjectId: String,
    val subjectName: String,
    val teacherName: String,
    val room: String,
    val startTime: String,
    val endTime: String,
    val date: LocalDate,
    val topic: String,
    val type: LessonType = LessonType.REGULAR,
    val grades: List<GradeEntry> = emptyList(),
    val homework: HomeworkItem? = null,
    val attendance: AttendanceStatus = AttendanceStatus.PRESENT,
    val isCancelled: Boolean = false,
    val isReplaced: Boolean = false,
    val materialsCount: Int = 0,
    val sferumUrl: String = "https://sferum.ru"
)

data class SchoolEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val time: String,
    val location: String,
    val category: String, // "Контрольная", "Собрание", "Олимпиада", "Каникулы", "Мероприятие"
    val description: String
)

data class SubjectSummary(
    val subjectId: String,
    val subjectName: String,
    val teacherName: String,
    val grades: List<GradeEntry>,
    val weightedAverage: Double,
    val previousAverage: Double,
    val quarter1: Int? = null,
    val quarter2: Int? = null,
    val quarter3: Int? = null,
    val quarter4: Int? = null,
    val yearGrade: Int? = null,
    val examGrade: Int? = null,
    val finalGrade: Int? = null
) {
    val trend: Double get() = weightedAverage - previousAverage
}

data class AttendanceRecord(
    val id: String,
    val date: LocalDate,
    val status: AttendanceStatus,
    val lessonsCount: Int,
    val reason: String
)

data class TeacherRemark(
    val id: String,
    val date: LocalDate,
    val subjectName: String,
    val teacherName: String,
    val type: RemarkType,
    val text: String
)

data class PortfolioAchievement(
    val id: String,
    val title: String,
    val category: PortfolioCategory,
    val level: String, // "Школьный", "Муниципальный", "Региональный", "Всероссийский"
    val date: String,
    val organizer: String,
    val result: String, // "Победитель", "Призёр", "Золотой знак ГТО", "Сертификат"
    val points: Int,
    val verified: Boolean = true
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

data class LibraryMaterial(
    val id: String,
    val title: String,
    val subjectName: String,
    val format: String, // "Видеоурок", "Интерактивный тест", "Конспект ЦОК", "Тренажёр ОГЭ"
    val durationMinutes: Int,
    val provider: String, // "ФГИС Библиотека ЦОК", "РЭШ", "Просвещение"
    val topic: String,
    val progressPercent: Int,
    val quiz: List<QuizQuestion> = emptyList()
)

data class MealDish(
    val name: String,
    val weightGrams: Int,
    val calories: Int,
    val priceRub: Int
)

data class MealScheduleDay(
    val date: LocalDate,
    val breakfast: List<MealDish>,
    val lunch: List<MealDish>,
    val balanceRub: Double,
    val dailyLimitRub: Double
)

data class SkudEvent(
    val id: String,
    val date: LocalDate,
    val time: String,
    val isEntry: Boolean,
    val turnstile: String
)

data class SchoolAnnouncement(
    val id: String,
    val title: String,
    val author: String,
    val date: String,
    val body: String,
    val isPinned: Boolean = false,
    val isUnread: Boolean = false,
    val channel: String = "Сферум / Класс"
)

data class TeacherContact(
    val name: String,
    val subject: String,
    val room: String,
    val isClassTeacher: Boolean = false
)

data class BellScheduleRow(
    val number: Int,
    val start: String,
    val end: String,
    val breakMinutes: Int
)

data class HolidayPeriod(
    val title: String,
    val dates: String,
    val daysCount: Int
)

data class SchoolInfo(
    val name: String,
    val shortName: String,
    val address: String,
    val director: String,
    val phone: String,
    val email: String,
    val website: String,
    val regionName: String,
    val teachers: List<TeacherContact>,
    val bells: List<BellScheduleRow>,
    val holidays: List<HolidayPeriod>
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val targetFiveThreshold: Double = 4.6,
    val notifyGrades: Boolean = true,
    val notifyHomework: Boolean = true,
    val notifySkud: Boolean = true,
    val notifySchedule: Boolean = true
)

data class StudentBundle(
    val profile: StudentProfile,
    val lessonsByDate: Map<LocalDate, List<LessonItem>>,
    val homeworks: List<HomeworkItem>,
    val subjectSummaries: List<SubjectSummary>,
    val recentGrades: List<GradeEntry>,
    val events: List<SchoolEvent>,
    val attendance: List<AttendanceRecord>,
    val remarks: List<TeacherRemark>,
    val portfolio: List<PortfolioAchievement>,
    val libraryMaterials: List<LibraryMaterial>,
    val mealDay: MealScheduleDay,
    val skudEvents: List<SkudEvent>,
    val announcements: List<SchoolAnnouncement>,
    val schoolInfo: SchoolInfo
)
