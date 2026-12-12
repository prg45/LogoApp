package de.logoapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import de.logoapp.core.ui.LocalInformal
import de.logoapp.core.ui.LocalShowLabels
import de.logoapp.core.ui.LogoTheme
import de.logoapp.ui.CelebrationScreen
import de.logoapp.ui.HomeScreen
import de.logoapp.ui.ParentScreen

class MainActivity : ComponentActivity() {

    private val app: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        // Children should not have to wake the tablet up in the middle of a game.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            val settings by app.settings.settings.collectAsStateWithLifecycle()
            LogoTheme {
                CompositionLocalProvider(
                    LocalShowLabels provides settings.showLabels,
                    LocalInformal provides settings.informal,
                ) {
                    val screen by app.screen.collectAsStateWithLifecycle()
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        when (val s = screen) {
                            Screen.Home -> HomeScreen(app)
                            Screen.Parents -> {
                                BackHandler { app.home() }
                                ParentScreen(app)
                            }
                            is Screen.Playing -> {
                                BackHandler { app.home() }
                                key(s) {
                                    CompositionLocalProvider(LocalViewModelStoreOwner provides s.owner) {
                                        s.game.Play(
                                            session = s.session,
                                            onFinish = { result -> app.finish(s.game, result) },
                                            onQuit = { app.home() },
                                        )
                                    }
                                }
                            }
                            is Screen.Celebrate -> {
                                BackHandler { app.home() }
                                CelebrationScreen(app, s.result)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    /** Full screen; the system bars appear temporarily when swiping from the edge. */
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
