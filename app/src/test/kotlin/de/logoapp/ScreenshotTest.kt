package de.logoapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameServices
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.RoundResult
import de.logoapp.core.game.SessionResult
import de.logoapp.core.speech.Speaker
import de.logoapp.core.speech.SpeakerStatus
import de.logoapp.core.ui.LogoTheme
import de.logoapp.game.hoergenau.HoerGenauGame
import de.logoapp.game.silbentrommel.SilbenTrommelGame
import de.logoapp.game.wasistdas.WasIstDasGame
import de.logoapp.core.game.JudgingMode
import de.logoapp.ui.CelebrationScreen
import de.logoapp.ui.HomeScreen
import de.logoapp.ui.ParentScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** A speaker that says nothing, so games run without a speech engine. */
private class SilentSpeaker : Speaker {
    override val status: StateFlow<SpeakerStatus> = MutableStateFlow(SpeakerStatus.READY)
    override var rate = 1f
    override suspend fun say(text: String) = Unit
    override fun stop() = Unit
    override fun shutdown() = Unit
}

/**
 * Renders the main screens at the size of a 12" tablet in landscape and writes them to
 * `app/build/outputs/roborazzi/`. Run with `./gradlew :app:testDebugUnitTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { LogoTheme { content() } }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(3_000)
        // Let view-model coroutines (delays on the main looper) run as well.
        ShadowLooper.idleMainLooper(3, TimeUnit.SECONDS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun play(game: GameModule, judging: JudgingMode = JudgingMode.AUTOMATIC) {
        val content = ContentRepository(context)
        val set = game.wordSets(content.pack).first()
        val session = GameSession(GameServices(content, SilentSpeaker()), set, rounds = 6, judging = judging)
        shot(game.id) { game.Play(session, onFinish = {}, onQuit = {}) }
    }

    @Test
    fun home() = shot("home") { HomeScreen(AppViewModel(context)) }

    @Test
    fun parents() = shot("parents") { ParentScreen(AppViewModel(context)) }

    @Test
    fun celebration() = shot("celebration") {
        CelebrationScreen(AppViewModel(context), SessionResult("x", List(6) { RoundResult("kanne", 1, true) }))
    }

    @Test
    fun hoerGenau() = play(HoerGenauGame)

    @Test
    fun silbenTrommel() = play(SilbenTrommelGame)

    /** Without a microphone the adult judges, so the ✓ and ↻ buttons are visible. */
    @Test
    fun wasIstDas() = play(WasIstDasGame, JudgingMode.ADULT)
}
