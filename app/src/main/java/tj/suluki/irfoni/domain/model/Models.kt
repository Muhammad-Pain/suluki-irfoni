package tj.suluki.irfoni.domain.model

/** The four Sufi paths (силсилаҳо) supported by the app. */
enum class Tariqa(
    val title: String,
    val arabicTitle: String,
    val founder: String,
    val lessonCount: Int,
    /** Lessons below this number start as completed; this lesson starts as the active one. */
    val defaultCurrent: Int,
    val accent: Long,
) {
    NAQSHBANDI("Нақшбандия", "النقشبندية", "Ҳазрати Баҳоуддини Нақшбанд (қ.с.)", 36, 24, 0xFFD4AF37),
    QADIRI("Қодирия", "القادرية", "Ҳазрати Шайх Абдулқодири Гелонӣ (р.)", 12, 5, 0xFF4FC3A1),
    CHISHTI("Чиштия", "الچشتية", "Ҳазрати Хоҷа Муъинуддини Чиштӣ (р.)", 10, 1, 0xFFE39B5B),
    SUHRAWARDI("Суҳравардия", "السهروردية", "Ҳазрати Шайх Шаҳобуддини Суҳравардӣ (р.)", 10, 1, 0xFF8FB8F0);

    companion object {
        fun fromName(name: String?): Tariqa = entries.firstOrNull { it.name == name } ?: NAQSHBANDI
    }
}

/** The seven subtle centres (латоифи сабъа). Colours follow the book. */
enum class Latifa(
    val title: String,
    val arabic: String,
    val place: String,
    val colorName: String,
    val color: Long,
    val prophet: String,
    val maqom: String,
    val asl: String,
) {
    QALB("Қалб", "قَلْب", "Зери пистони чап, ба фосилаи ду ангушт моил ба паҳлу (Қалби санавбарӣ)", "Зард", 0xFFFFD54F, "Ҳазрати Одам (а)", "Малакутӣ", "Нафс"),
    RUH("Рӯҳ", "رُوح", "Зери пистони рост, ба фосилаи ду ангушт моил ба паҳлу", "Сурх", 0xFFFF5252, "Ҳазрати Нӯҳ ва Иброҳим (а)", "Ҷабарутӣ", "Бод"),
    SIRR("Сирр", "سِرّ", "Муқобили пистони чап, миёни қалб ва васати сина", "Сафед", 0xFFFFFFFF, "Ҳазрати Мӯсо (а)", "Лоҳутӣ", "Об"),
    KHAFI("Хафӣ", "خَفِي", "Муқобили пистони рост, миёни рӯҳ ва васати сина", "Сиёҳ", 0xFF101010, "Ҳазрати Исо (а)", "Боҳутӣ", "Оташ"),
    AKHFO("Ахфо", "أَخْفَى", "Дар васати сина, ки марказ аст", "Сабз", 0xFF2EE58A, "Ҳазрати Муҳаммад (с)", "Шоҳутӣ", "Хок"),
    NAFS("Нафсӣ", "نَفْس", "Дар пешонӣ, миёни ду абрӯ", "Акдар (тира)", 0xFF9FB4C7, "—", "Олами халқ", "—"),
    QOLAB("Қолабӣ", "قَالَب", "Болои сар (Султон-ул-азкор) — тамоми бадан", "Нури ҳамарангӣ", 0xFFE1BEE7, "—", "Олами халқ", "—");
}

/** Where the light particle travels on each zikr strike. */
enum class StrikePath { NAFI_ISBOT, TO_LATIFA }

data class Lesson(
    val tariqa: Tariqa,
    val number: Int,
    val title: String,
    val stage: String,
    val arabic: String,
    val reading: String,
    val niyyah: String,
    val description: String,
    val method: String,
    val target: Int,
    val latifa: Latifa? = null,
    val path: StrikePath = StrikePath.NAFI_ISBOT,
)

data class LessonState(
    val lesson: Lesson,
    val count: Int,
    val completed: Boolean,
    val unlocked: Boolean,
) {
    val progress: Float get() = (count.toFloat() / lesson.target.coerceAtLeast(1)).coerceIn(0f, 1f)
}

enum class Rank(val title: String, val arabic: String, val description: String, val threshold: Float) {
    TOLIB("Толиб", "طالب", "Ҷӯяндаи роҳ — қадамҳои аввал дар сулук", 0f),
    SOLIK("Солик", "سالك", "Раҳрави роҳ — бо зикр ва адаб пеш меравад", 0.25f),
    MURID("Мурид", "مريد", "Иродатманд — дил ба роҳнамоии муршид супурдааст", 0.5f),
    ORIF("Ориф", "عارف", "Шиносандаи ҳақиқат — ба мақомҳои олӣ расидааст", 0.8f);

    val next: Rank? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun forFraction(f: Float): Rank = entries.last { f >= it.threshold }
    }
}

data class TariqaProgress(
    val tariqa: Tariqa,
    val states: List<LessonState>,
) {
    val completedCount: Int get() = states.count { it.completed }
    val fraction: Float get() = if (states.isEmpty()) 0f else completedCount.toFloat() / states.size
    val rank: Rank get() = Rank.forFraction(fraction)
    val current: LessonState?
        get() = states.firstOrNull { it.unlocked && !it.completed } ?: states.lastOrNull { it.unlocked }
    val totalZikr: Int get() = states.sumOf { it.count }
}

enum class PrayerCategory(val title: String) { DUROOD("Дурудҳо"), DUA("Дуоҳо"), ZIKR("Зикрҳо") }

data class PrayerItem(
    val id: String,
    val category: PrayerCategory,
    val title: String,
    val arabic: String,
    val reading: String,
    val meaning: String,
    val origin: String,
    val purpose: String,
    val recommendedCount: Int,
)

data class KhatmStep(
    val title: String,
    val arabic: String,
    val reading: String,
    val count: Int,
)

data class Khatm(
    val id: String,
    val title: String,
    val origin: String,
    val purpose: String,
    val steps: List<KhatmStep>,
) {
    val totalCount: Int get() = steps.sumOf { it.count }
}

data class KhatmProgress(
    val khatmId: String,
    val stepIndex: Int,
    val stepCount: Int,
    val completedTimes: Int,
)

enum class ArticleCategory(val title: String) {
    BASICS("Асосҳо"),
    HISTORY("Таърих"),
    ADAB("Одоб"),
    PRACTICE("Амалия"),
    DUAS("Дуоҳо"),
}

data class Article(
    val id: String,
    val category: ArticleCategory,
    val title: String,
    val summary: String,
    val body: String,
    val arabic: String = "",
)

data class Wird(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val isCustom: Boolean,
    val sortOrder: Int,
)

data class WirdToday(
    val wird: Wird,
    val done: Boolean,
    val count: Int,
)

data class JournalEntry(
    val id: Long,
    val createdAt: Long,
    val title: String,
    val body: String,
    val state: String,
    val tariqa: Tariqa,
    val lessonNumber: Int,
    val lessonTitle: String,
)

enum class AutoSpeed(val title: String, val intervalMs: Long) {
    SLOW("Оҳиста", 2200L),
    MEDIUM("Миёна", 1300L),
    FAST("Тез", 750L);

    companion object {
        fun fromName(name: String?): AutoSpeed = entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val activeTariqa: Tariqa = Tariqa.NAQSHBANDI,
    val autoSpeed: AutoSpeed = AutoSpeed.MEDIUM,
    val arabicScale: Float = 1f,
    val showReading: Boolean = true,
)

/** The states (аҳвол) a murid can tag a journal entry with. */
val JournalStates = listOf("Хушӯъ", "Шавқ", "Қабз", "Баст", "Рӯё", "Ҳайрат", "Оромиш", "Гиря", "Муҳосаба")
