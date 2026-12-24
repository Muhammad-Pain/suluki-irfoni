package tj.suluki.irfoni.domain.practice

/** Places on the body (and around it) that a lesson speaks about. The salik's right is on the viewer's left. */
enum class Spot {
    NAVEL, CROWN, R_SHOULDER, L_SHOULDER, R_KNEE, L_KNEE,
    QALB, RUH, SIRR, KHAFI, AKHFO, NAFS, QOLAB,
    CHEST, THROAT, NECK, NOSE, NOSIYA, MOUTH, BACK, FOOT_R, FOOT_L, SKY,

    /** Groups. */
    FIVE, KNEES, FEET, WHOLE;

    val members: List<Spot>
        get() = when (this) {
            FIVE -> listOf(QALB, RUH, SIRR, KHAFI, AKHFO)
            KNEES -> listOf(R_KNEE, L_KNEE)
            FEET -> listOf(FOOT_R, FOOT_L)
            else -> listOf(this)
        }
}

enum class Act {
    /** Light goes from one place to another with a word of the zikr. */
    SEND,

    /** The same, but it strikes the place. */
    STRIKE,

    /** The place itself says the word, silently or aloud. */
    PULSE,

    /** Attention rests on a place. */
    GLOW,
    INHALE, HOLD, EXHALE,

    /** Fayz comes down from above to a place. */
    FAYZ,
    LOOK, CLOSE, OPEN,
    DUA, READ,

    /** The scene around the salik does something (the world becomes water, a lamp is lit…). */
    SCENE,

    /** The light of the whole body goes up; the light of a latifa comes down to a station. */
    RISE, DESCEND,

    /** The body is lost in light, and comes back. */
    FANA, REST,
}

/** What surrounds the salik. */
enum class Scene {
    MIHRAB, CLEANSING, LAMPS, BODY_ZIKR, UNITY, NUR_NABI, MAIYAT, NEAR, THREAD, QAWS, ZOHIR, SADR, ELEMENTS, WINGS,
    FLOWERS, ONE_BODY, MOUNTAINS, KAABA, MUSHAF, SALAT, HORIZON, KHULLAT, TUR, GREEN_NUR, AHMAD, HAYRAT, LADDER, WORLDS,
    BOWS, QUNUT, ASCENT, DESCENT, MALAKUT, HEART_LAMP, DUROOD, CROWD, EIGHT, MANY_ONE, FACES, CHAIN_OF_BEING, DUST,
    ZOHIR_BOTIN, CONSTELLATION, MAJESTY, EARTH, WATER, AIR, FIRE, NUR, FOUR_NAMES, WARM, TANUR, RABITA, DARK_TO_LIGHT,
    GARDEN, RING, LINKS, MOON, SUN, LETTER,
}

/** The eight stations to which a latifa comes down in the high maqoms. */
enum class Station(val title: String) {
    ARSH("Арш"), KURSI("Курсӣ"), LAWH("Лавҳи маҳфуз"), QALAM("Қалам"), SIDRA("Сидрат-ул-мунтаҳо"),
    JANNAT("Ҷаннот"), SAMO("Само"), KAABA("Каъбаи раббонӣ"),
}

data class PracticeStep(
    val act: Act,
    val at: Spot,
    /** The word that is said at this moment, or "". */
    val say: String,
    /** What the salik does, in one short sentence. */
    val tell: String,
    val ms: Int,
    val from: Spot? = null,
)

/** How one lesson is done, step by step; the animation repeats it in a loop. */
data class Practice(
    val steps: List<PracticeStep>,
    val scene: Scene = Scene.MIHRAB,
    /** 1 = the head moves with the zikr (ҷаҳр), 0 = the body stays still (хафӣ). */
    val motion: Float = 0f,
    val station: Station? = null,
    /** Colour of the light, ARGB. */
    val hue: Long = 0xFFF2D16B,
    /** 0..10: which high maqom the lesson belongs to; changes the pattern of the sky. */
    val maqom: Int = 0,
    /** Colour of the heavens behind the salik in the high maqoms, ARGB. */
    val sky: Long = 0xFFF2D16B,
    /** A letter or word written with light. */
    val glyph: String = "",
    val beads: Boolean = true,
) {
    val totalMs: Int = steps.sumOf { it.ms }.coerceAtLeast(1)

    /** Index of the step at [ms] of the cycle, and how far (0..1) it has gone. */
    fun at(ms: Float): Pair<Int, Float> {
        var t = ms.coerceIn(0f, totalMs - 0.01f)
        steps.forEachIndexed { i, s ->
            if (t < s.ms) return i to t / s.ms
            t -= s.ms
        }
        return steps.lastIndex to 1f
    }

    fun startOf(step: Int): Int = steps.take(step).sumOf { it.ms }

    /** Where the letter of a "letter" lesson is written. */
    val letterAt: Spot by lazy { steps.firstOrNull { it.act == Act.PULSE }?.at ?: steps.getOrNull(1)?.at ?: Spot.QALB }

    /** The part of the practice that belongs to one bead: only the moves of the light. */
    val beadSteps: List<PracticeStep> by lazy {
        val moves = steps.filter { it.act == Act.SEND || it.act == Act.STRIKE }
        moves.ifEmpty {
            val target = steps.firstOrNull { it.act == Act.PULSE }?.at
                ?: steps.lastOrNull { it.act == Act.FAYZ || it.act == Act.EXHALE || it.act == Act.INHALE || it.act == Act.GLOW }?.at
                ?: Spot.QALB
            listOf(PracticeStep(Act.STRIKE, target, "", "", 1000, Spot.SKY))
        }
    }

    /** One bead of the tasbih as a small practice of its own: the moves of the light, then rest. */
    val bead: Practice by lazy {
        val moves = beadSteps
        copy(steps = moves + PracticeStep(Act.REST, moves.last().at, "", "", 600), beads = true)
    }

    /** Length of the moves of one bead, without the rest. */
    val beadMs: Int by lazy { beadSteps.sumOf { it.ms } }
}
