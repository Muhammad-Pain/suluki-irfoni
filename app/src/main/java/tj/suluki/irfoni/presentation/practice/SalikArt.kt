package tj.suluki.irfoni.presentation.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The salik, seated on both knees on a prayer rug, seen from the front.
 * Everything is drawn in a fixed design space of 400 x 480 units, so paths and brushes are built once
 * and only the canvas is scaled. The figure's right side is on the viewer's left.
 */
const val ART_W = 400f
const val ART_H = 480f

/** Clothes of the salik; each tariqa has its own colours. */
class SalikStyle(
    val robeLight: Color,
    val robe: Color,
    val robeDark: Color,
    val stripe: Color,
    val trim: Color,
    val sash: Color,
    val sashDark: Color,
    val turban: Color,
    val turbanShade: Color,
    val rug: Color,
    val rugDark: Color,
) {
    companion object {
        private val Linen = Color(0xFFFDFAF1)
        private val LinenShade = Color(0xFFCFC6AE)
        val Naqshbandi = SalikStyle(
            Color(0xFF2F9A78), Color(0xFF176350), Color(0xFF08302A), Color(0xFFF2D16B), Color(0xFFE9C65A),
            Color(0xFFB8862F), Color(0xFF6E4A14), Linen, LinenShade, Color(0xFF8E2B2F), Color(0xFF3F0F18),
        )
        val Qadiri = SalikStyle(
            Color(0xFFF1E6CC), Color(0xFFCDB98F), Color(0xFF6E5B3A), Color(0xFF1F7A5C), Color(0xFF1F7A5C),
            Color(0xFF1F7A5C), Color(0xFF0B3D2E), Color(0xFF2B8C69), Color(0xFF0E4B38), Color(0xFF1E5B50), Color(0xFF0A2A26),
        )
        val Chishti = SalikStyle(
            Color(0xFFE9A55C), Color(0xFFB8672A), Color(0xFF552710), Color(0xFFFFE0A6), Color(0xFFFFD68A),
            Color(0xFF7A2E2A), Color(0xFF3B1110), Color(0xFFFBE7C0), Color(0xFFC79B58), Color(0xFF6B2B4B), Color(0xFF2C0D22),
        )
        val Suhrawardi = SalikStyle(
            Color(0xFF6E9AD2), Color(0xFF34598F), Color(0xFF13233F), Color(0xFFDCE8F7), Color(0xFFE6D08A),
            Color(0xFFD8C48C), Color(0xFF7C6833), Linen, Color(0xFFB9C3CF), Color(0xFF274D6B), Color(0xFF0C1C2C),
        )
    }
}

/** How the salik holds himself at one moment. Angles in degrees, offsets in design units. */
data class Pose(
    /** Head leaning to the viewer's right (+) or left (-). */
    val tilt: Float = 0f,
    /** Head bowed forward (+) or raised (-). */
    val nod: Float = 0f,
    /** Face turned to the viewer's right (+1) or left (-1). */
    val turn: Float = 0f,
    val lean: Float = 0f,
    /** 0 = lungs empty, 1 = full. */
    val breath: Float = 0f,
    /** 0 = eyes closed, 1 = open. */
    val eyes: Float = 0f,
    /** 0 = hands on the knees, 1 = hands raised in dua. */
    val dua: Float = 0f,
    /** Moves the beads through the fingers, one bead per whole number. */
    val bead: Float = 0f,
    val beads: Boolean = true,
)

fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

fun lerpPose(a: Pose, b: Pose, t: Float) = Pose(
    lerpF(a.tilt, b.tilt, t), lerpF(a.nod, b.nod, t), lerpF(a.turn, b.turn, t), lerpF(a.lean, b.lean, t),
    lerpF(a.breath, b.breath, t), lerpF(a.eyes, b.eyes, t), lerpF(a.dua, b.dua, t), lerpF(a.bead, b.bead, t), if (t < 0.5f) a.beads else b.beads,
)

private val NeckPivot = Offset(200f, 184f)
private val WaistPivot = Offset(200f, 348f)

private fun turnAround(p: Offset, pivot: Offset, degrees: Float): Offset {
    val a = degrees * PI.toFloat() / 180f
    val dx = p.x - pivot.x
    val dy = p.y - pivot.y
    return Offset(pivot.x + dx * cos(a) - dy * sin(a), pivot.y + dx * sin(a) + dy * cos(a))
}

/** Where a point of the resting body goes in this pose. [part]: 2 = head, 1 = torso, 0 = legs. */
fun posed(p: Offset, part: Int, pose: Pose): Offset {
    var q = p
    if (part == 2) {
        q = Offset(q.x + pose.turn * 5f, q.y + pose.nod)
        q = turnAround(q, NeckPivot, pose.tilt)
    }
    if (part >= 1) q = turnAround(q, WaistPivot, pose.lean)
    return q
}

private inline fun path(block: Path.() -> Unit): Path = Path().apply(block)

// --- fixed shapes -------------------------------------------------------------------------

private val RugShape = path {
    moveTo(70f, 398f); lineTo(330f, 398f); lineTo(384f, 462f); lineTo(16f, 462f); close()
}
private val RugField = path {
    moveTo(84f, 404f); lineTo(316f, 404f); lineTo(360f, 455f); lineTo(40f, 455f); close()
}
private val RugMihrab = path {
    moveTo(112f, 455f); lineTo(134f, 424f); quadraticBezierTo(150f, 410f, 200f, 406f); quadraticBezierTo(250f, 410f, 266f, 424f); lineTo(288f, 455f)
}

/** Folded legs under the robe. */
private val Legs = path {
    moveTo(160f, 312f)
    cubicTo(136f, 326f, 104f, 342f, 86f, 372f)
    cubicTo(70f, 398f, 68f, 424f, 88f, 434f)
    cubicTo(120f, 444f, 160f, 441f, 200f, 441f)
    cubicTo(240f, 441f, 280f, 444f, 312f, 434f)
    cubicTo(332f, 424f, 330f, 398f, 314f, 372f)
    cubicTo(296f, 342f, 264f, 326f, 240f, 312f)
    close()
}
private val InnerSkirt = path {
    moveTo(188f, 322f)
    cubicTo(180f, 356f, 160f, 400f, 146f, 440f)
    cubicTo(182f, 443f, 218f, 443f, 254f, 440f)
    cubicTo(240f, 400f, 220f, 356f, 212f, 322f)
    close()
}
private val KneeLeftShade = path {
    moveTo(100f, 372f); cubicTo(88f, 398f, 94f, 420f, 120f, 426f); cubicTo(138f, 428f, 150f, 414f, 158f, 392f)
}
private val KneeRightShade = path {
    moveTo(300f, 372f); cubicTo(312f, 398f, 306f, 420f, 280f, 426f); cubicTo(262f, 428f, 250f, 414f, 242f, 392f)
}

private val Torso = path {
    moveTo(200f, 176f)
    cubicTo(180f, 180f, 160f, 186f, 146f, 193f)
    cubicTo(134f, 199f, 130f, 210f, 132f, 226f)
    cubicTo(136f, 262f, 146f, 292f, 152f, 330f)
    cubicTo(182f, 340f, 218f, 340f, 248f, 330f)
    cubicTo(254f, 292f, 264f, 262f, 268f, 226f)
    cubicTo(270f, 210f, 266f, 199f, 254f, 193f)
    cubicTo(240f, 186f, 220f, 180f, 200f, 176f)
    close()
}
private val Shirt = path {
    moveTo(178f, 178f); lineTo(200f, 262f); lineTo(222f, 178f); cubicTo(214f, 172f, 186f, 172f, 178f, 178f); close()
}
private val LapelLeft = path {
    moveTo(180f, 177f); cubicTo(170f, 181f, 164f, 184f, 162f, 188f); cubicTo(170f, 226f, 186f, 262f, 192f, 306f); lineTo(203f, 306f); cubicTo(202f, 268f, 190f, 222f, 180f, 177f); close()
}
private val LapelRight = path {
    moveTo(220f, 177f); cubicTo(230f, 181f, 236f, 184f, 238f, 188f); cubicTo(230f, 226f, 214f, 262f, 208f, 306f); lineTo(197f, 306f); cubicTo(198f, 268f, 210f, 222f, 220f, 177f); close()
}
private val Sash = path {
    moveTo(147f, 298f)
    cubicTo(180f, 310f, 220f, 310f, 253f, 298f)
    lineTo(251f, 325f)
    cubicTo(220f, 336f, 180f, 336f, 149f, 325f)
    close()
}
private val SashTail = path {
    moveTo(192f, 320f); cubicTo(184f, 340f, 180f, 356f, 182f, 376f); lineTo(197f, 380f); cubicTo(198f, 356f, 201f, 340f, 206f, 322f); close()
}
private val SashTail2 = path {
    moveTo(200f, 320f); cubicTo(206f, 338f, 210f, 350f, 210f, 366f); lineTo(222f, 363f); cubicTo(220f, 346f, 214f, 332f, 210f, 319f); close()
}

private val Neck = path {
    moveTo(184f, 150f); lineTo(184f, 176f); cubicTo(190f, 186f, 210f, 186f, 216f, 176f); lineTo(216f, 150f); close()
}
private val Face = path {
    moveTo(172f, 108f)
    cubicTo(169f, 128f, 174f, 148f, 184f, 158f)
    cubicTo(192f, 166f, 208f, 166f, 216f, 158f)
    cubicTo(226f, 148f, 231f, 128f, 228f, 108f)
    cubicTo(222f, 92f, 178f, 92f, 172f, 108f)
    close()
}
private val Beard = path {
    moveTo(171f, 122f)
    cubicTo(170f, 146f, 174f, 166f, 184f, 180f)
    cubicTo(190f, 189f, 196f, 196f, 200f, 200f)
    cubicTo(204f, 196f, 210f, 189f, 216f, 180f)
    cubicTo(226f, 166f, 230f, 146f, 229f, 122f)
    cubicTo(226f, 134f, 221f, 141f, 213f, 143f)
    cubicTo(208f, 139f, 192f, 139f, 187f, 143f)
    cubicTo(179f, 141f, 174f, 134f, 171f, 122f)
    close()
}
private val Moustache = path {
    moveTo(200f, 139f)
    cubicTo(194f, 135.5f, 186f, 137f, 181f, 145f)
    cubicTo(187f, 145.5f, 195f, 145.5f, 200f, 143.5f)
    cubicTo(205f, 145.5f, 213f, 145.5f, 219f, 145f)
    cubicTo(214f, 137f, 206f, 135.5f, 200f, 139f)
    close()
}
private val Lips = path {
    moveTo(193.5f, 146.5f); cubicTo(197f, 145.2f, 203f, 145.2f, 206.5f, 146.5f); cubicTo(203f, 149.6f, 197f, 149.6f, 193.5f, 146.5f); close()
}
private val Nose = path {
    moveTo(199f, 114f); cubicTo(198f, 122f, 195.5f, 128f, 194f, 131.5f); cubicTo(196f, 135f, 204f, 135f, 206f, 131.5f)
}

private val TurbanBase = path {
    moveTo(163f, 106f)
    cubicTo(155f, 84f, 164f, 58f, 186f, 50f)
    cubicTo(196f, 46f, 208f, 46f, 217f, 50f)
    cubicTo(238f, 59f, 245f, 84f, 237f, 106f)
    cubicTo(226f, 98f, 214f, 95.5f, 200f, 95.5f)
    cubicTo(186f, 95.5f, 174f, 98f, 163f, 106f)
    close()
}
private val TurbanTop = path {
    moveTo(181f, 56f); cubicTo(184f, 40f, 216f, 40f, 219f, 56f); cubicTo(210f, 62f, 190f, 62f, 181f, 56f); close()
}
private val TurbanFolds = listOf(
    path { moveTo(162f, 101f); cubicTo(176f, 84f, 212f, 74f, 240f, 88f) },
    path { moveTo(160f, 90f); cubicTo(178f, 72f, 212f, 62f, 238f, 74f) },
    path { moveTo(163f, 77f); cubicTo(180f, 62f, 208f, 54f, 230f, 61f) },
    path { moveTo(238f, 101f); cubicTo(222f, 86f, 196f, 78f, 166f, 80f) },
    path { moveTo(170f, 66f); cubicTo(186f, 55f, 204f, 51f, 219f, 53f) },
)
/** The turban's tail: its top is tied to the head, its end lies on the shoulder. */
private fun turbanTail(pose: Pose): Path {
    val pts = arrayOf(
        Offset(230f, 98f), Offset(244f, 116f), Offset(246f, 146f), Offset(243f, 172f),
        Offset(242f, 188f), Offset(244f, 206f), Offset(248f, 224f),
        Offset(264f, 219f), Offset(258f, 200f), Offset(257f, 184f), Offset(258f, 166f),
        Offset(260f, 136f), Offset(256f, 108f), Offset(240f, 90f),
    )
    val torsoFree = pose.copy(lean = 0f)
    val q = pts.map { o ->
        val w = ((205f - o.y) / 100f).coerceIn(0f, 1f)
        val h = posed(o, 2, torsoFree)
        Offset(lerpF(o.x, h.x, w), lerpF(o.y, h.y, w))
    }
    return path {
        moveTo(q[0].x, q[0].y)
        cubicTo(q[1].x, q[1].y, q[2].x, q[2].y, q[3].x, q[3].y)
        cubicTo(q[4].x, q[4].y, q[5].x, q[5].y, q[6].x, q[6].y)
        lineTo(q[7].x, q[7].y)
        cubicTo(q[8].x, q[8].y, q[9].x, q[9].y, q[10].x, q[10].y)
        cubicTo(q[11].x, q[11].y, q[12].x, q[12].y, q[13].x, q[13].y)
        close()
    }
}
private val RestingTail = turbanTail(Pose())

// --- arms -----------------------------------------------------------------------------------
// The viewer's right arm as control points: resting on the knee, and raised in dua. The other arm is its mirror.

private val ArmRest = floatArrayOf(
    240f, 190f, 262f, 190f, 276f, 204f, 283f, 228f, 292f, 262f, 303f, 292f, 304f, 318f, 303f, 338f, 288f, 352f, 268f, 362f,
    252f, 344f, 262f, 334f, 266f, 322f, 262f, 306f, 256f, 284f, 246f, 262f, 244f, 236f, 242f, 218f, 238f, 204f, 240f, 190f,
)
private val ArmDua = floatArrayOf(
    240f, 190f, 262f, 190f, 276f, 204f, 284f, 230f, 292f, 256f, 304f, 282f, 304f, 302f, 303f, 320f, 288f, 324f, 272f, 318f,
    258f, 308f, 256f, 300f, 256f, 296f, 254f, 290f, 252f, 280f, 246f, 262f, 244f, 236f, 242f, 218f, 238f, 204f, 240f, 190f,
)

private fun armPath(dua: Float, mirror: Boolean): Path = path {
    fun x(i: Int): Float { val v = lerpF(ArmRest[i], ArmDua[i], dua); return if (mirror) 400f - v else v }
    fun y(i: Int): Float = lerpF(ArmRest[i], ArmDua[i], dua)
    moveTo(x(0), y(1))
    cubicTo(x(2), y(3), x(4), y(5), x(6), y(7))
    cubicTo(x(8), y(9), x(10), y(11), x(12), y(13))
    cubicTo(x(14), y(15), x(16), y(17), x(18), y(19))
    lineTo(x(20), y(21))
    cubicTo(x(22), y(23), x(24), y(25), x(26), y(27))
    cubicTo(x(28), y(29), x(30), y(31), x(32), y(33))
    cubicTo(x(34), y(35), x(36), y(37), x(38), y(39))
    close()
}

private val ArmRestRight = armPath(0f, false)
private val ArmRestLeft = armPath(0f, true)
private val ArmDuaRight = armPath(1f, false)
private val ArmDuaLeft = armPath(1f, true)

/** A hand lying on the knee: palm down, fingers towards the viewer (viewer's right hand; mirrored for the other). */
private fun restHand(m: Boolean) = path {
    fun x(v: Float) = if (m) 400f - v else v
    moveTo(x(268f), 345f)
    cubicTo(x(258f), 344f, x(246f), 350f, x(240f), 360f)
    cubicTo(x(235f), 368f, x(232f), 378f, x(234f), 384f)
    cubicTo(x(237f), 388f, x(241f), 386f, x(243f), 380f)
    cubicTo(x(243f), 386f, x(245f), 391f, x(249f), 390f)
    cubicTo(x(253f), 389f, x(253f), 384f, x(253f), 380f)
    cubicTo(x(254f), 386f, x(257f), 390f, x(261f), 388f)
    cubicTo(x(265f), 386f, x(264f), 380f, x(263f), 376f)
    cubicTo(x(266f), 381f, x(270f), 383f, x(273f), 380f)
    cubicTo(x(277f), 374f, x(276f), 360f, x(274f), 352f)
    close()
}

/** A hand raised in dua: the open palm turned up to the face, slightly cupped; the two hands touch. */
private fun duaHand(m: Boolean) = path {
    fun x(v: Float) = if (m) 400f - v else v
    moveTo(x(236f), 278f)
    cubicTo(x(222f), 282f, x(208f), 277f, x(202f), 266f)
    cubicTo(x(200.5f), 256f, x(201f), 244f, x(203f), 233f)
    cubicTo(x(204.5f), 226f, x(210f), 226f, x(210.5f), 233f)
    lineTo(x(211.5f), 243f)
    cubicTo(x(211.5f), 236f, x(212.5f), 226f, x(215f), 222f)
    cubicTo(x(218f), 218f, x(222f), 221f, x(221.5f), 227f)
    lineTo(x(221.5f), 242f)
    cubicTo(x(222.5f), 235f, x(224f), 227f, x(227f), 224.5f)
    cubicTo(x(230.5f), 222.5f, x(233f), 226f, x(232.5f), 231f)
    lineTo(x(231f), 246f)
    cubicTo(x(233f), 240f, x(236f), 234.5f, x(239f), 234f)
    cubicTo(x(242.5f), 234f, x(243f), 238f, x(242f), 242f)
    cubicTo(x(240f), 254f, x(243f), 266f, x(236f), 278f)
    close()
}

private val RestHandR = restHand(false)
private val RestHandL = restHand(true)
private val DuaHandR = duaHand(false)
private val DuaHandL = duaHand(true)

// --- brushes per style (built once per style) -------------------------------------------------

private class Paints(s: SalikStyle) {
    val robe = Brush.linearGradient(listOf(s.robeLight, s.robe, s.robeDark), Offset(200f, 178f), Offset(200f, 345f))
    val legs = Brush.linearGradient(listOf(s.robe, s.robe, s.robeDark), Offset(200f, 318f), Offset(200f, 442f))
    val armR = Brush.linearGradient(listOf(s.robeLight, s.robe, s.robeDark), Offset(246f, 200f), Offset(312f, 330f))
    val armL = Brush.linearGradient(listOf(s.robeLight, s.robe, s.robeDark), Offset(154f, 200f), Offset(88f, 330f))
    val sash = Brush.verticalGradient(listOf(s.sash, s.sashDark), startY = 296f, endY = 340f)
    val tail = Brush.verticalGradient(listOf(s.sash, s.sashDark), startY = 320f, endY = 384f)
    val turban = Brush.radialGradient(listOf(s.turban, s.turban, s.turbanShade), center = Offset(190f, 68f), radius = 62f)
    val turbanTail = Brush.linearGradient(listOf(s.turbanShade, s.turban, s.turbanShade), Offset(236f, 100f), Offset(262f, 220f))
    val rug = Brush.verticalGradient(listOf(s.rugDark, s.rug), startY = 398f, endY = 462f)
    val turbanSide = Brush.radialGradient(listOf(s.turban, s.turban, s.turbanShade), center = Offset(-4f, -34f), radius = 44f)
}

private val paints = HashMap<SalikStyle, Paints>()
private fun paintsOf(s: SalikStyle) = paints.getOrPut(s) { Paints(s) }

private val Skin = Color(0xFFE9BF93)
private val SkinDark = Color(0xFFB98256)
private val SkinLine = Color(0xFF8A5A38)
private val Hair = Color(0xFF3B2A1E)
private val HairLight = Color(0xFF7A5B42)
private val FaceBrush = Brush.radialGradient(listOf(Color(0xFFF6D5AE), Skin, SkinDark), center = Offset(195f, 122f), radius = 48f)
private val BeardBrush = Brush.linearGradient(listOf(Color(0xFF5A412F), Hair, Color(0xFF241812)), Offset(200f, 124f), Offset(200f, 200f))
private val ShirtBrush = Brush.verticalGradient(listOf(Color(0xFFFFFDF6), Color(0xFFD9D2BE)), startY = 172f, endY = 262f)
private val InnerBrush = Brush.verticalGradient(listOf(Color(0xFFD9D2BE), Color(0xFFF7F1E1), Color(0xFFBDB49B)), startY = 322f, endY = 442f)
private val HandBrushR = Brush.linearGradient(listOf(Color(0xFFF2CDA4), Skin, SkinDark), Offset(262f, 346f), Offset(246f, 392f))
private val HandBrushL = Brush.linearGradient(listOf(Color(0xFFF2CDA4), Skin, SkinDark), Offset(138f, 346f), Offset(154f, 392f))
private val DuaBrush = Brush.verticalGradient(listOf(Color(0xFFF9DBB6), Skin, SkinDark), startY = 222f, endY = 290f)
private val ShadowBrush = Brush.radialGradient(listOf(Color(0x99000000), Color(0x00000000)), center = Offset(200f, 432f), radius = 150f)
private val Thin = Stroke(1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val Line = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val Fold = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Runs [block] in the 400 x 480 design space, fitted and centred on the canvas (or on [area]). */
inline fun DrawScope.artSpace(crossinline block: DrawScope.() -> Unit) {
    val s = minOf(size.width / ART_W, size.height / ART_H)
    val dx = (size.width - ART_W * s) / 2f
    val dy = (size.height - ART_H * s) / 2f
    withTransform({
        translate(dx, dy)
        scale(s, s, Offset.Zero)
    }) { block() }
}

fun DrawScope.drawRug(style: SalikStyle) {
    val p = paintsOf(style)
    drawPath(RugShape, p.rug)
    drawPath(RugShape, style.trim.copy(alpha = 0.75f), style = Line)
    drawPath(RugField, style.trim.copy(alpha = 0.40f), style = Thin)
    drawPath(RugMihrab, style.trim.copy(alpha = 0.55f), style = Line)
    // fringe on the near edge
    var x = 20f
    while (x <= 380f) {
        drawLine(Color(0xFFF2E6CB).copy(alpha = 0.75f), Offset(x, 462f), Offset(x + (x - 200f) * 0.02f, 471f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        x += 9f
    }
    // small stars along the border
    for (i in 0..8) {
        val sx = 62f + i * 34.5f
        if (sx in 130f..270f) continue
        drawDiamond(Offset(sx, 446f), 4.5f, style.trim.copy(alpha = 0.6f))
    }
    drawCircle(ShadowBrush, radius = 150f, center = Offset(200f, 432f), alpha = 0.55f)
}

private fun DrawScope.drawDiamond(c: Offset, r: Float, color: Color) {
    drawLine(color, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = r * 0.9f, cap = StrokeCap.Round)
    drawLine(color, Offset(c.x, c.y - r * 0.7f), Offset(c.x, c.y + r * 0.7f), strokeWidth = r * 0.9f, cap = StrokeCap.Round)
}

/** Wavy ikat (adras) stripes, clipped to a piece of the robe. */
private fun DrawScope.drawStripes(shape: Path, s: SalikStyle, x0: Float, x1: Float, y0: Float, y1: Float, spread: Float) {
    clipPath(shape) {
        var i = 0
        var x = x0
        while (x <= x1) {
            val top = Offset(200f + (x - 200f) * 0.8f, y0)
            val bottom = Offset(200f + (x - 200f) * spread, y1)
            drawLine(s.stripe.copy(alpha = if (i % 2 == 0) 0.20f else 0.09f), top, bottom, strokeWidth = if (i % 2 == 0) 3.2f else 6f)
            x += 11f
            i++
        }
    }
}

fun DrawScope.drawSalik(style: SalikStyle, pose: Pose) {
    val p = paintsOf(style)

    // legs and robe skirt
    drawPath(Legs, p.legs)
    drawStripes(Legs, style, 112f, 288f, 312f, 442f, 1.55f)
    drawPath(InnerSkirt, InnerBrush)
    drawLine(Color(0xFFA89E84).copy(alpha = 0.5f), Offset(200f, 336f), Offset(200f, 440f), strokeWidth = 1.4f)
    drawLine(Color(0xFFA89E84).copy(alpha = 0.35f), Offset(192f, 350f), Offset(172f, 440f), strokeWidth = 1.2f)
    drawLine(Color(0xFFA89E84).copy(alpha = 0.35f), Offset(208f, 350f), Offset(228f, 440f), strokeWidth = 1.2f)
    drawPath(InnerSkirt, style.trim.copy(alpha = 0.9f), style = Line)
    drawPath(KneeLeftShade, style.robeDark.copy(alpha = 0.55f), style = Fold)
    drawPath(KneeRightShade, style.robeDark.copy(alpha = 0.55f), style = Fold)
    drawPath(Legs, style.trim.copy(alpha = 0.35f), style = Thin)

    withTransform({
        rotate(pose.lean, WaistPivot)
        scale(1f + 0.022f * pose.breath, 1f + 0.014f * pose.breath, WaistPivot)
    }) {
        // the turban's tail falls behind the shoulder
        val tail = if (pose.tilt == 0f && pose.nod == 0f && pose.turn == 0f) RestingTail else turbanTail(pose)
        drawPath(tail, p.turbanTail)
        drawPath(tail, style.turbanShade.copy(alpha = 0.8f), style = Thin)
        drawPath(Torso, p.robe)
        drawStripes(Torso, style, 134f, 266f, 176f, 336f, 0.72f)
        drawPath(Shirt, ShirtBrush)
        drawPath(LapelLeft, style.trim.copy(alpha = 0.92f))
        drawPath(LapelRight, style.trim.copy(alpha = 0.92f))
        for (i in 0..6) {
            val t = i / 6f
            drawCircle(style.robeDark.copy(alpha = 0.6f), 1.5f, Offset(lerpF(173f, 197f, t), lerpF(192f, 292f, t)))
            drawCircle(style.robeDark.copy(alpha = 0.6f), 1.5f, Offset(lerpF(227f, 203f, t), lerpF(192f, 292f, t)))
        }
        drawPath(SashTail2, p.tail)
        drawPath(SashTail, p.tail)
        drawPath(Sash, p.sash)
        drawLine(style.sashDark.copy(alpha = 0.7f), Offset(150f, 308f), Offset(250f, 308f), strokeWidth = 1.2f)
        drawLine(style.sashDark.copy(alpha = 0.7f), Offset(150f, 317f), Offset(250f, 317f), strokeWidth = 1.2f)
        drawCircle(style.sash, 9f, Offset(200f, 317f))
        drawCircle(style.sashDark.copy(alpha = 0.8f), 9f, Offset(200f, 317f), style = Thin)

        drawArms(style, p, pose)

        withTransform({
            rotate(pose.tilt, NeckPivot)
            translate(pose.turn * 5f, pose.nod)
        }) { drawHead(style, p, pose) }
    }
}

private fun DrawScope.drawArms(style: SalikStyle, p: Paints, pose: Pose) {
    val d = pose.dua.coerceIn(0f, 1f)
    val right = if (d <= 0.01f) ArmRestRight else if (d >= 0.99f) ArmDuaRight else armPath(d, false)
    val left = if (d <= 0.01f) ArmRestLeft else if (d >= 0.99f) ArmDuaLeft else armPath(d, true)
    if (d < 0.5f) {
        val a = (1f - d * 2f).coerceIn(0f, 1f)
        drawPath(RestHandR, HandBrushR, alpha = a)
        drawPath(RestHandL, HandBrushL, alpha = a)
        drawPath(RestHandR, SkinLine.copy(alpha = 0.55f * a), style = Thin)
        drawPath(RestHandL, SkinLine.copy(alpha = 0.55f * a), style = Thin)
        if (pose.beads) drawBeads(pose.bead, a)
    }
    drawPath(right, p.armR)
    drawPath(left, p.armL)
    drawPath(right, style.trim.copy(alpha = 0.28f), style = Thin)
    drawPath(left, style.trim.copy(alpha = 0.28f), style = Thin)
    if (d > 0.05f) {
        // the forearms rise in front of the chest
        val elbow = Offset(284f, 304f)
        val wrist = Offset(lerpF(262f, 230f, d), lerpF(346f, 286f, d))
        for (m in 0..1) {
            fun x(v: Float) = if (m == 0) v else 400f - v
            val e = Offset(x(elbow.x), elbow.y)
            val w = Offset(x(wrist.x), wrist.y)
            drawLine(style.robeDark.copy(alpha = 0.55f * d), Offset(e.x, e.y + 3f), Offset(w.x, w.y + 4f), strokeWidth = 34f, cap = StrokeCap.Round)
            drawLine(if (m == 0) p.armR else p.armL, e, w, strokeWidth = 31f, cap = StrokeCap.Round)
        }
    }
    // cuffs
    if (d < 0.5f) {
        drawLine(style.trim, Offset(268f, 362f), Offset(252f, 344f), strokeWidth = 5f, cap = StrokeCap.Round, alpha = 1f - d * 2f)
        drawLine(style.trim, Offset(132f, 362f), Offset(148f, 344f), strokeWidth = 5f, cap = StrokeCap.Round, alpha = 1f - d * 2f)
    }
    // sleeve folds
    if (d < 0.2f) {
        for (m in 0..1) {
            fun x(v: Float) = if (m == 0) v else 400f - v
            drawLine(style.robeDark.copy(alpha = 0.45f), Offset(x(268f), 268f), Offset(x(292f), 300f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(style.robeDark.copy(alpha = 0.45f), Offset(x(272f), 296f), Offset(x(294f), 318f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(style.robeLight.copy(alpha = 0.35f), Offset(x(258f), 206f), Offset(x(276f), 250f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
    if (d >= 0.5f) {
        val a = ((d - 0.5f) * 2f).coerceIn(0f, 1f)
        drawPath(DuaHandR, DuaBrush, alpha = a)
        drawPath(DuaHandL, DuaBrush, alpha = a)
        drawLine(style.trim, Offset(214f, 288f), Offset(240f, 276f), strokeWidth = 6f, cap = StrokeCap.Round, alpha = a)
        drawLine(style.trim, Offset(186f, 288f), Offset(160f, 276f), strokeWidth = 6f, cap = StrokeCap.Round, alpha = a)
        drawPath(DuaHandR, SkinLine.copy(alpha = 0.6f * a), style = Thin)
        drawPath(DuaHandL, SkinLine.copy(alpha = 0.6f * a), style = Thin)
    }
}

/** The tasbih in the right hand (viewer's left): a loop of beads hanging from the fingers. */
private fun DrawScope.drawBeads(phase: Float, alpha: Float) {
    val f = phase - kotlin.math.floor(phase)
    val n = 19
    for (i in 0 until n) {
        val t = ((i + f) / n)
        val a = t * 2f * PI.toFloat() - PI.toFloat() / 2f
        // a drop-shaped loop hanging in front of the knee
        val w = 15f * (0.55f + 0.45f * sin(a))
        val x = 151f + cos(a) * (w + 6f)
        val y = 402f + sin(a) * 23f
        val big = i == 0
        drawCircle(Color(0xFF5B2E12).copy(alpha = alpha), if (big) 4.2f else 3.3f, Offset(x, y))
        drawCircle(Color(0xFFF0B469).copy(alpha = alpha), if (big) 3.2f else 2.5f, Offset(x - 0.3f, y - 0.4f))
        drawCircle(Color.White.copy(alpha = 0.7f * alpha), 0.8f, Offset(x - 1.1f, y - 1.2f))
    }
    drawLine(Color(0xFFE9C65A).copy(alpha = alpha), Offset(151f, 427f), Offset(151f, 438f), strokeWidth = 2.6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawHead(style: SalikStyle, p: Paints, pose: Pose) {
    val fx = pose.turn * 5.5f
    val fy = pose.nod * 0.28f
    drawPath(Neck, SkinDark)
    drawPath(Face, FaceBrush)
    withTransform({ translate(fx * 0.4f, fy * 0.4f) }) {
        drawPath(Beard, BeardBrush)
        for (i in -4..4) {
            val x = 200f + i * 5.2f
            val depth = 26f - i * i * 1.1f
            drawLine(HairLight.copy(alpha = 0.40f), Offset(x, 150f + kotlin.math.abs(i) * 0.6f), Offset(200f + i * 2.6f, 160f + depth), strokeWidth = 1.1f, cap = StrokeCap.Round)
        }
    }
    withTransform({ translate(fx, fy) }) {
        drawPath(Lips, Color(0xFFB4694F))
        drawPath(Moustache, Hair)
        drawPath(Nose, SkinLine.copy(alpha = 0.75f), style = Line)
        for (m in 0..1) {
            val s = if (m == 0) -1f else 1f
            val ex = 200f + s * 13.5f
            // brow
            drawArc(Hair, 200f, 140f, false, Offset(ex - 9.5f, 107f - pose.nod * 0.05f), Size(19f, 10f), style = Stroke(2.3f, cap = StrokeCap.Round))
            if (pose.eyes > 0.25f) {
                val h = 5.2f * pose.eyes
                drawOval(Color(0xFFFFFBF2), Offset(ex - 6.2f, 120f - h / 2f), Size(12.4f, h))
                drawCircle(Color(0xFF3A2416), minOf(2.5f, h / 2f), Offset(ex + pose.turn * 1.6f, 120f + (pose.nod * 0.06f).coerceIn(-1f, 1.2f)))
                drawArc(Hair, 190f, 160f, false, Offset(ex - 7f, 120f - h / 2f - 0.6f), Size(14f, h + 2f), style = Stroke(1.7f, cap = StrokeCap.Round))
            } else {
                // closed lids with lashes
                drawArc(Hair, 15f, 150f, false, Offset(ex - 7f, 115.5f), Size(14f, 6.6f), style = Stroke(1.8f, cap = StrokeCap.Round))
                drawArc(SkinLine.copy(alpha = 0.35f), 200f, 140f, false, Offset(ex - 6.5f, 114.5f), Size(13f, 6f), style = Thin)
            }
        }
        // blush
        drawCircle(Color(0xFFE08A6A).copy(alpha = 0.16f), 6.5f, Offset(182f, 129f))
        drawCircle(Color(0xFFE08A6A).copy(alpha = 0.16f), 6.5f, Offset(218f, 129f))
    }
    // turban
    drawPath(TurbanTop, style.robe)
    drawPath(TurbanTop, style.trim.copy(alpha = 0.8f), style = Thin)
    drawPath(TurbanBase, p.turban)
    clipPath(TurbanBase) {
        TurbanFolds.forEachIndexed { i, f ->
            drawPath(f, style.turbanShade.copy(alpha = 0.9f), style = Stroke(if (i < 3) 2f else 1.4f, cap = StrokeCap.Round))
            withTransform({ translate(0f, 2.2f) }) { drawPath(f, Color.White.copy(alpha = 0.30f), style = Thin) }
        }
    }
    drawPath(TurbanBase, style.turbanShade.copy(alpha = 0.9f), style = Thin)
}

/** The salik half lost in light: the same figure, thinner and brighter. */
fun DrawScope.drawSalikFaded(style: SalikStyle, pose: Pose, k: Float, light: Color) {
    val a = k.coerceIn(0f, 1f)
    listOf(Legs, Torso, ArmRestRight, ArmRestLeft).forEach {
        drawPath(it, style.robe.copy(alpha = 0.75f * a))
        drawPath(it, light.copy(alpha = 0.25f + 0.45f * (1f - a)), style = Line)
    }
    drawPath(Sash, style.sash.copy(alpha = a))
    withTransform({
        rotate(pose.tilt, NeckPivot)
        translate(pose.turn * 5f, pose.nod)
    }) {
        drawPath(Face, Skin.copy(alpha = a))
        drawPath(Beard, Hair.copy(alpha = a))
        drawPath(TurbanBase, style.turban.copy(alpha = 0.25f + 0.75f * a))
        drawPath(TurbanBase, light.copy(alpha = 0.6f), style = Line)
        drawPath(Face, light.copy(alpha = 0.45f * (1f - a)), style = Line)
    }
}

/** Three postures of the prayer: 0 = qiyam, 1 = ruku, 2 = sajda. The last two are seen from the side. */
fun DrawScope.drawSalat(style: SalikStyle, posture: Int, clock: Float) {
    val p = paintsOf(style)
    drawRug(style)
    val calm = sin(clock * 1.1f) * 0.8f
    when (posture) {
        0 -> {
            val robe = path {
                moveTo(168f, 172f + calm); cubicTo(142f, 178f, 134f, 200f, 134f, 236f); cubicTo(134f, 320f, 126f, 390f, 122f, 436f)
                lineTo(278f, 436f); cubicTo(274f, 390f, 266f, 320f, 266f, 236f); cubicTo(266f, 200f, 258f, 178f, 232f, 172f + calm); close()
            }
            drawPath(robe, Brush.linearGradient(listOf(style.robeLight, style.robe, style.robeDark), Offset(200f, 170f), Offset(200f, 436f)))
            drawStripes(robe, style, 120f, 280f, 170f, 436f, 1.15f)
            drawPath(path { moveTo(186f, 176f); lineTo(178f, 436f); lineTo(222f, 436f); lineTo(214f, 176f); close() }, InnerBrush)
            drawLine(style.trim, Offset(186f, 178f), Offset(178f, 436f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(style.trim, Offset(214f, 178f), Offset(222f, 436f), strokeWidth = 5f, cap = StrokeCap.Round)
            // arms folded below the navel
            for (m in 0..1) {
                fun x(v: Float) = if (m == 0) v else 400f - v
                drawLine(style.robeDark.copy(alpha = 0.5f), Offset(x(262f), 208f), Offset(x(268f), 296f), strokeWidth = 34f, cap = StrokeCap.Round)
                drawLine(if (m == 0) p.armR else p.armL, Offset(x(258f), 206f), Offset(x(264f), 292f), strokeWidth = 31f, cap = StrokeCap.Round)
                drawLine(if (m == 0) p.armR else p.armL, Offset(x(264f), 294f), Offset(x(222f), 312f), strokeWidth = 27f, cap = StrokeCap.Round)
            }
            drawLine(SkinDark, Offset(222f, 316f), Offset(186f, 316f), strokeWidth = 16f, cap = StrokeCap.Round)
            drawLine(Skin, Offset(216f, 309f), Offset(182f, 309f), strokeWidth = 13f, cap = StrokeCap.Round)
            withTransform({ translate(0f, -4f + calm) }) { drawHead(style, p, Pose(nod = 11f, eyes = 0.3f)) }
        }
        1 -> {
            // legs, then the straight back
            drawPath(path { moveTo(118f, 262f); cubicTo(108f, 330f, 112f, 390f, 112f, 436f); lineTo(186f, 436f); cubicTo(184f, 380f, 190f, 330f, 184f, 292f); close() }, p.legs)
            drawPath(path { moveTo(112f, 292f); cubicTo(104f, 250f, 122f, 226f, 160f, 222f + calm); cubicTo(204f, 218f, 246f, 222f, 270f, 232f); cubicTo(284f, 246f, 276f, 268f, 258f, 274f); cubicTo(220f, 288f, 176f, 296f, 150f, 312f); cubicTo(130f, 316f, 116f, 308f, 112f, 292f); close() }, p.robe)
            drawLine(style.robeDark.copy(alpha = 0.5f), Offset(236f, 262f), Offset(196f, 332f), strokeWidth = 27f, cap = StrokeCap.Round)
            drawLine(p.armR, Offset(234f, 258f), Offset(196f, 328f), strokeWidth = 24f, cap = StrokeCap.Round)
            drawCircle(Skin, 9.5f, Offset(190f, 342f))
            drawLine(p.sash, Offset(150f, 226f), Offset(158f, 304f), strokeWidth = 15f)
            sideHead(style, p, Offset(300f, 246f), 62f)
        }
        else -> {
            drawPath(path { moveTo(74f, 436f); cubicTo(66f, 384f, 92f, 340f, 136f, 336f + calm); cubicTo(188f, 334f, 232f, 366f, 262f, 402f); lineTo(262f, 428f); cubicTo(230f, 438f, 150f, 442f, 74f, 436f); close() }, p.robe)
            drawPath(path { moveTo(74f, 436f); cubicTo(80f, 404f, 110f, 392f, 150f, 404f); cubicTo(176f, 412f, 186f, 426f, 184f, 438f); close() }, p.legs)
            drawLine(p.sash, Offset(150f, 338f), Offset(142f, 400f), strokeWidth = 14f)
            drawLine(style.robeDark.copy(alpha = 0.5f), Offset(244f, 398f), Offset(286f, 430f), strokeWidth = 24f, cap = StrokeCap.Round)
            drawLine(p.armR, Offset(242f, 394f), Offset(286f, 427f), strokeWidth = 21f, cap = StrokeCap.Round)
            sideHead(style, p, Offset(292f, 408f), 112f)
            drawLine(Skin, Offset(292f, 433f), Offset(316f, 435f), strokeWidth = 10f, cap = StrokeCap.Round)
        }
    }
}

/** A head from the side, turned by [degrees] towards the ground. */
private fun DrawScope.sideHead(style: SalikStyle, p: Paints, c: Offset, degrees: Float) {
    withTransform({
        translate(c.x, c.y)
        rotate(degrees, Offset.Zero)
    }) {
        drawPath(path { moveTo(-14f, 8f); lineTo(-12f, 34f); lineTo(10f, 32f); lineTo(12f, 10f); close() }, SkinDark)
        drawPath(path { moveTo(-20f, -8f); cubicTo(-22f, 14f, -8f, 28f, 8f, 26f); cubicTo(18f, 24f, 21f, 14f, 21f, 8f); lineTo(27f, 4f); lineTo(21f, -6f); lineTo(20f, -14f); close() }, Skin)
        drawPath(path { moveTo(-8f, 4f); cubicTo(-10f, 26f, 4f, 44f, 22f, 48f); cubicTo(28f, 38f, 26f, 24f, 22f, 16f); cubicTo(14f, 18f, 4f, 14f, 1f, 2f); close() }, BeardBrushSide)
        drawArc(Hair, 15f, 150f, false, Offset(8f, -4f), Size(11f, 6f), style = Stroke(1.8f, cap = StrokeCap.Round))
        drawPath(path { moveTo(-28f, -6f); cubicTo(-34f, -34f, -14f, -52f, 6f, -48f); cubicTo(24f, -44f, 30f, -24f, 24f, -10f); cubicTo(8f, -16f, -12f, -14f, -28f, -6f); close() }, p.turbanSide)
        for (i in 0..3) drawLine(style.turbanShade.copy(alpha = 0.85f), Offset(-29f + i, -12f - i * 8f), Offset(24f - i * 2f, -18f - i * 7f), strokeWidth = 1.7f, cap = StrokeCap.Round)
    }
}
private val BeardBrushSide = Brush.linearGradient(listOf(Color(0xFF5A412F), Hair), Offset(0f, 4f), Offset(16f, 46f))
