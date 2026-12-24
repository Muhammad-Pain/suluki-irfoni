package tj.suluki.irfoni.presentation.living

import android.content.Context
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tj.suluki.irfoni.presentation.practice.BeadSet
import tj.suluki.irfoni.presentation.practice.BeadStone
import tj.suluki.irfoni.presentation.practice.LivingScene
import tj.suluki.irfoni.presentation.practice.drawLivingScene

private fun picture(context: Context, name: String): ImageBitmap? = try {
    context.assets.open("tasbih/$name.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
} catch (e: Exception) {
    null
} catch (e: OutOfMemoryError) {
    null
}

/** A picture from assets/tasbih; null until it has been read. */
@Composable
fun rememberPicture(name: String): State<ImageBitmap?> {
    val context = LocalContext.current.applicationContext
    return produceState<ImageBitmap?>(null, name) { value = withContext(Dispatchers.IO) { picture(context, name) } }
}

@Composable
fun rememberBeadSet(stone: BeadStone): State<BeadSet?> {
    val context = LocalContext.current.applicationContext
    return produceState<BeadSet?>(null, stone) {
        value = withContext(Dispatchers.IO) {
            val beads = (1..stone.variants).mapNotNull { picture(context, "${stone.file}_$it") }
            val imam = picture(context, "imam_${stone.file}")
            val marker = picture(context, "nishona")
            val spacer = picture(context, "halqa")
            val tassel = picture(context, "popuk")
            if (beads.isEmpty() || imam == null || marker == null || spacer == null || tassel == null) null else BeadSet(beads, imam, marker, spacer, tassel)
        }
    }
}

/** The moving landscape on the whole screen. The last picture stays until the next one is ready. */
@Composable
fun LivingBackdrop(scene: LivingScene, clock: () -> Float) {
    val loaded by rememberPicture(scene.file)
    var shown by remember { mutableStateOf<Pair<ImageBitmap, LivingScene>?>(null) }
    LaunchedEffect(loaded) { loaded?.let { shown = it to scene } }
    Box(Modifier.fillMaxSize().background(Color(scene.glass))) {
        shown?.let { (img, sc) -> Canvas(Modifier.fillMaxSize()) { drawLivingScene(img, sc, clock()) } }
    }
}

/** Keeps the screen on, and hides the status bar while [clean] so that only the picture is left (hiding both bars would bring up a notice of the system). */
@Composable
fun LivingWindow(clean: Boolean, keepOn: Boolean = true) {
    val view = LocalView.current
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(activity) {
        val w = activity?.window
        val before = w?.attributes?.let { if (android.os.Build.VERSION.SDK_INT >= 28) it.layoutInDisplayCutoutMode else 0 }
        if (w != null && android.os.Build.VERSION.SDK_INT >= 28) {
            w.attributes = w.attributes.also { it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        }
        onDispose {
            if (w != null) {
                if (android.os.Build.VERSION.SDK_INT >= 28 && before != null) w.attributes = w.attributes.also { it.layoutInDisplayCutoutMode = before }
                WindowCompat.getInsetsController(w, view).show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }
    LaunchedEffect(clean, activity) {
        val w = activity?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(w, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (clean) bars.hide(WindowInsetsCompat.Type.statusBars()) else bars.show(WindowInsetsCompat.Type.statusBars())
    }
}
