package tj.suluki.irfoni.domain.model

/** The four Sufi paths (силсилаҳо) supported by the app. */
enum class Tariqa(
    val title: String,
    val arabicTitle: String,
    val founder: String,
    /** Lessons 1..coreCount form the basic path; the rank is measured on them. Later lessons are higher stations. */
    val coreCount: Int,
    /** Lessons below this number start as completed; this lesson starts as the active one. */
    val defaultCurrent: Int,
    val accent: Long,
) {
    NAQSHBANDI("Нақшбандия", "النقشبندية", "Ҳазрати Баҳоуддини Нақшбанд (қ.с.)", 36, 1, 0xFFD4AF37),
    QADIRI("Қодирия", "القادرية", "Ҳазрати Шайх Абдулқодири Гелонӣ (р.)", 44, 1, 0xFF4FC3A1),
    CHISHTI("Чиштия", "الچشتية", "Ҳазрати Хоҷа Муъинуддини Чиштӣ (р.)", 20, 1, 0xFFE39B5B),
    SUHRAWARDI("Суҳравардия", "السهروردية", "Ҳазрати Шайх Шаҳобуддини Суҳравардӣ (р.)", 19, 1, 0xFF8FB8F0);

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
    private val core: List<LessonState> get() = states.filter { it.lesson.number <= tariqa.coreCount }
    /** Share of the core path completed; the rank is based on this. */
    val fraction: Float
        get() {
            val c = core
            return if (c.isEmpty()) 0f else c.count { it.completed }.toFloat() / c.size
        }
    val coreCompleted: Int get() = states.count { it.completed && it.lesson.number <= tariqa.coreCount }
    val highCompleted: Int get() = states.count { it.completed && it.lesson.number > tariqa.coreCount }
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
    /** Thematic group shown as a section header (e.g. "Шифо ва беморӣ"). */
    val group: String = "",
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
    PATH("Роҳи наздикӣ"),
    NAMAZ("Намоз ва таҳорат"),
    QURAN("Қуръон ва таҷвид"),
    SHEIKHS("Машоих ва силсила"),
    FIQH("Фиқҳи ҳанафӣ"),
    MASTERS("Китобҳои бузургон"),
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

/** One of the 99 Beautiful Names. [count] follows the abjad value, as is customary among the masters. */
data class AsmaName(
    val n: Int,
    val arabic: String,
    val reading: String,
    val meaning: String,
    val count: Int,
    val benefit: String,
)

enum class NamazKind(val title: String) {
    FARD("Фарз"), WAJIB("Воҷиб"), SUNNAT_M("Суннати муаккада"), SUNNAT_G("Суннати ғайримуаккада"), NAFL("Нафл"), SPECIAL("Намозҳои махсус")
}

data class NamazType(
    val id: String,
    val kind: NamazKind,
    val title: String,
    val rakats: String,
    val time: String,
    val situation: String,
    val surahs: String,
    val niyyah: String,
    val method: String,
)

data class NamazStep(
    val title: String,
    val arabic: String,
    val reading: String,
    val meaning: String,
    val note: String = "",
)

data class SilsilaLink(val name: String, val years: String, val note: String = "")

data class Silsila(val tariqa: Tariqa, val title: String, val intro: String, val links: List<SilsilaLink>)

data class Sheikh(val name: String, val years: String, val place: String, val tariqa: String, val bio: String, val saying: String = "")

data class ArabicLetter(val arabic: String, val name: String, val sound: String, val makhraj: String, val heavy: Boolean = false)

data class TajwidLesson(val id: String, val title: String, val body: String, val examples: List<Pair<String, String>> = emptyList())

data class HijriEvent(val month: Int, val day: Int, val title: String, val note: String)

data class RiteSection(
    val title: String,
    val text: String,
    val arabic: String = "",
    val reading: String = "",
    val meaning: String = "",
    val quran: String = ""
)

data class Rite(val id: String, val title: String, val summary: String, val sections: List<RiteSection>)

/** One cell of the reading course: Arabic, Tajik reading, note; [say] overrides what TTS reads, [word] holds Quran word-audio keys (space-separated). */
data class CourseItem(
    val arabic: String,
    val reading: String = "",
    val note: String = "",
    val say: String = "",
    val word: String = "",
    val mute: Boolean = false,
    /** Traditional «ҳиҷо» spelling (Muallimi Soni), e.g. «Хо-забар · Лом-забар · Қоф-забар». */
    val hijo: String = "",
)

data class CourseBlock(
    val title: String,
    val text: String,
    val columns: Int,
    /** Quran reference for a "reciter" button under the block (e.g. "1:2"). */
    val quran: String,
    val items: List<CourseItem>,
)

data class CourseLesson(
    val id: String,
    val number: Int,
    val title: String,
    val goal: String,
    val blocks: List<CourseBlock>,
    val practice: String,
    val quiz: Boolean,
)
