package tj.suluki.irfoni

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tj.suluki.irfoni.presentation.living.GateScreen
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.navigation.SulukNavHost
import tj.suluki.irfoni.presentation.theme.SulukTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as SulukApp).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                SulukTheme {
                    val open by container.gate.open.collectAsStateWithLifecycle()
                    Crossfade(open, animationSpec = tween(700), label = "gate") { if (it) SulukNavHost() else GateScreen() }
                }
            }
        }
    }

    // the app has no background service, so the calm music waits while the app is not on the screen
    override fun onStop() {
        super.onStop()
        (application as SulukApp).container.music.pause(true)
    }

    override fun onStart() {
        super.onStart()
        (application as SulukApp).container.music.pause(false)
    }
}
