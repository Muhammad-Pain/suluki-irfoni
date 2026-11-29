package tj.suluki.irfoni.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp

object SulukColors {
    val EmeraldDeep = Color(0xFF04241B)
    val EmeraldNight = Color(0xFF021812)
    val Emerald = Color(0xFF0A3327)
    val EmeraldMid = Color(0xFF0F4535)
    val EmeraldLight = Color(0xFF17604A)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF2D16B)
    val GoldDim = Color(0xFF8C7325)
    val Ivory = Color(0xFFF5ECD7)
    val Muted = Color(0xFFB4C6BB)
    val Jade = Color(0xFF2EE58A)
    val Ruby = Color(0xFFE5675B)
}

private val SulukScheme = darkColorScheme(
    primary = SulukColors.Gold,
    onPrimary = Color(0xFF1C1505),
    primaryContainer = Color(0xFF3B3012),
    onPrimaryContainer = SulukColors.GoldLight,
    secondary = SulukColors.Jade,
    onSecondary = Color(0xFF00210F),
    secondaryContainer = Color(0xFF0E4A33),
    onSecondaryContainer = Color(0xFFB9F5D6),
    tertiary = Color(0xFF8FB8F0),
    background = SulukColors.EmeraldDeep,
    onBackground = SulukColors.Ivory,
    surface = SulukColors.Emerald,
    onSurface = SulukColors.Ivory,
    surfaceVariant = SulukColors.EmeraldMid,
    onSurfaceVariant = SulukColors.Muted,
    surfaceContainerLowest = SulukColors.EmeraldNight,
    surfaceContainerLow = Color(0xFF072B21),
    surfaceContainer = Color(0xFF082E23),
    surfaceContainerHigh = Color(0xFF0C3A2C),
    surfaceContainerHighest = Color(0xFF104434),
    outline = SulukColors.GoldDim,
    outlineVariant = Color(0xFF2B5A49),
    error = SulukColors.Ruby,
)

private val Serif = FontFamily.Serif

private val SulukTypography = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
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
    fontFamily = FontFamily.Serif,
    fontSize = (size * scale).sp,
    lineHeight = (size * scale * 1.75f).sp,
    textDirection = TextDirection.Rtl,
    textAlign = TextAlign.Center,
    color = SulukColors.GoldLight,
)

@Composable
fun SulukTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SulukScheme,
        typography = SulukTypography,
        content = content,
    )
}
