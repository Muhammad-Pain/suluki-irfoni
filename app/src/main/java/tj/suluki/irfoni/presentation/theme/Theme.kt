package tj.suluki.irfoni.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import tj.suluki.irfoni.R

/** The looks of the app. Each one is a full set of colours; the user chooses in the settings. */
enum class SulukPalette(
    val title: String,
    val hint: String,
    val night: Color,
    val deep: Color,
    val base: Color,
    val mid: Color,
    val light: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDim: Color,
    val muted: Color,
    val jade: Color,
) {
    ZUMURRAD(
        "Зумуррад", "сабзи масҷид ва тилло",
        Color(0xFF021812), Color(0xFF04241B), Color(0xFF0A3327), Color(0xFF0F4535), Color(0xFF17604A),
        Color(0xFFD4AF37), Color(0xFFF2D16B), Color(0xFF8C7325), Color(0xFFB4C6BB), Color(0xFF2EE58A),
    ),
    BUKHORO(
        "Шаби Бухоро", "кабуди шаб ва моҳтоб",
        Color(0xFF050A1C), Color(0xFF0A1230), Color(0xFF131E47), Color(0xFF1B2B61), Color(0xFF2A3F86),
        Color(0xFFDDB457), Color(0xFFF7DA8E), Color(0xFF8C7439), Color(0xFFB4BEDB), Color(0xFF66DDD0),
    ),
    FIRUZA(
        "Фирӯзаи Самарқанд", "кошинҳои осмонранг",
        Color(0xFF02191F), Color(0xFF042730), Color(0xFF083A47), Color(0xFF0C5061), Color(0xFF14708A),
        Color(0xFFE0B85A), Color(0xFFF8DE97), Color(0xFF8E783C), Color(0xFFB0CCD2), Color(0xFF4BE3C6),
    ),
    ANOR(
        "Анори Хуҷанд", "сурхи анор ва заъфарон",
        Color(0xFF17040A), Color(0xFF260912), Color(0xFF3C111E), Color(0xFF541B2C), Color(0xFF75293F),
        Color(0xFFE0AE5E), Color(0xFFF9D99C), Color(0xFF8F6D3C), Color(0xFFD6B9B9), Color(0xFF7FE3A6),
    ),
    ZAFARON(
        "Заъфарони Ҳисор", "гарм, мисли чароғи равғанӣ",
        Color(0xFF150D05), Color(0xFF22160A), Color(0xFF362514), Color(0xFF4B341D), Color(0xFF6A4B2B),
        Color(0xFFE6A93F), Color(0xFFFBD585), Color(0xFF94702F), Color(0xFFD3C3AC), Color(0xFF93DC8B),
    ),
    SUKUT(
        "Сукути шаб", "сиёҳи пурра — батареяро сарфа мекунад",
        Color(0xFF000000), Color(0xFF040404), Color(0xFF111212), Color(0xFF1B1D1C), Color(0xFF2A2E2C),
        Color(0xFFCDB06C), Color(0xFFEAD6A2), Color(0xFF7D6C43), Color(0xFFA8ABA6), Color(0xFF7BD8A4),
    );

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: ZUMURRAD
    }
}

/** Colours of the chosen palette. The names stay from the first, emerald look; reading them in a composable follows the choice. */
object SulukColors {
    var palette by mutableStateOf(SulukPalette.ZUMURRAD)

    val EmeraldDeep get() = palette.deep
    val EmeraldNight get() = palette.night
    val Emerald get() = palette.base
    val EmeraldMid get() = palette.mid
    val EmeraldLight get() = palette.light
    val Gold get() = palette.gold
    val GoldLight get() = palette.goldLight
    val GoldDim get() = palette.goldDim
    val Ivory = Color(0xFFF5ECD7)
    val Muted get() = palette.muted
    val Jade get() = palette.jade
    val Ruby = Color(0xFFE5675B)
}

private fun schemeOf(p: SulukPalette) = darkColorScheme(
    primary = p.gold,
    onPrimary = p.night,
    primaryContainer = p.gold.copy(alpha = 0.22f),
    onPrimaryContainer = p.goldLight,
    secondary = p.jade,
    onSecondary = p.night,
    secondaryContainer = p.light,
    onSecondaryContainer = SulukColors.Ivory,
    tertiary = Color(0xFF8FB8F0),
    background = p.deep,
    onBackground = SulukColors.Ivory,
    surface = p.base,
    onSurface = SulukColors.Ivory,
    surfaceVariant = p.mid,
    onSurfaceVariant = p.muted,
    surfaceContainerLowest = p.night,
    surfaceContainerLow = p.deep,
    surfaceContainer = p.deep,
    surfaceContainerHigh = p.base,
    surfaceContainerHighest = p.mid,
    outline = p.goldDim,
    outlineVariant = p.light,
    error = SulukColors.Ruby,
)

/** Alegreya (OFL): a calligraphic serif with all Tajik letters, for titles; the figures are the lining ones. */
val HeadingFont = FontFamily(Font(R.font.alegreya_semibold, FontWeight.SemiBold))

/** Scheherazade New (OFL): a clear naskh with well separated vowel marks, for the Quran, zikr and lessons. */
val ArabicFont = FontFamily(Font(R.font.scheherazade_new, FontWeight.Normal))

private fun heading(size: Int, line: Int) = TextStyle(
    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = size.sp, lineHeight = line.sp,
)

private val SulukTypography = Typography(
    displaySmall = heading(38, 44),
    headlineLarge = heading(33, 39),
    headlineMedium = heading(28, 34),
    headlineSmall = heading(24, 29),
    titleLarge = heading(22, 27),
    titleMedium = heading(18, 23),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

/** Style for Quranic / Arabic text: right-to-left, generous line height. */
fun arabicStyle(scale: Float = 1f, size: Float = 26f) = TextStyle(
    fontFamily = ArabicFont,
    fontSize = (size * 1.12f * scale).sp,
    lineHeight = (size * scale * 1.95f).sp,
    textDirection = TextDirection.Rtl,
    textAlign = TextAlign.Center,
    color = SulukColors.GoldLight,
)

@Composable
fun SulukTheme(content: @Composable () -> Unit) {
    val palette = SulukColors.palette
    MaterialTheme(
        colorScheme = remember(palette) { schemeOf(palette) },
        typography = SulukTypography,
        content = content,
    )
}
