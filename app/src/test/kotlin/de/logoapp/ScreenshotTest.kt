package de.logoapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameServices
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.RoundResult
import de.logoapp.core.game.SessionResult
import de.logoapp.core.progress.RoundRecord
import de.logoapp.core.progress.SessionRecord
import de.logoapp.core.speech.Speaker
import de.logoapp.core.speech.SpeakerStatus
import de.logoapp.core.ui.LocalInformal
import de.logoapp.core.ui.LocalShowLabels
import de.logoapp.core.ui.LogoTheme
import de.logoapp.game.hoergenau.HoerGenauGame
import de.logoapp.game.silbentrommel.SilbenTrommelGame
import de.logoapp.game.wasistdas.WasIstDasGame
import de.logoapp.core.game.JudgingMode
import de.logoapp.ui.CelebrationScreen
import de.logoapp.ui.HomeScreen
import de.logoapp.ui.ParentPage
import de.logoapp.ui.ParentScreen
import de.logoapp.ui.ParentTab
import de.logoapp.game.bilderkino.BilderKinoGame
import de.logoapp.game.bilderkino.Video
import de.logoapp.game.bilderkino.VideoStore
import de.logoapp.game.bildertafel.BildertafelGame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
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

    /** Rendered extra tall so that the whole (scrolling) page is visible. */
    @Test
    @Config(qualifiers = "w1280dp-h2600dp-port-xhdpi")
    fun parents() = shot("parents") { ParentScreen(AppViewModel(context)) }

    @Test
    @Config(qualifiers = "w1280dp-h2600dp-port-xhdpi")
    fun parentsGames() = shot("parents-games") { ParentScreen(AppViewModel(context), initialTab = ParentTab.GAMES) }

    @Test
    fun parentsPictures() {
        val app = AppViewModel(context)
        app.content.add("Oma", null, listOf("O", "ma"), app.content.savePhoto(testPhoto()))
        shot("parents-pictures") { ParentScreen(app, initialTab = ParentTab.PICTURES) }
    }

    @Test
    fun parentsWordList() {
        val app = AppViewModel(context)
        shot("parents-wordlist") { ParentScreen(app, initialPage = ParentPage.WordList(BilderKinoGame)) }
    }

    @Test
    fun parentsPairs() {
        val app = AppViewModel(context)
        app.content.removePair("bus-nuss")
        shot("parents-pairs") { ParentScreen(app, initialPage = ParentPage.Pairs(WasIstDasGame)) }
    }

    /** Holding a chosen picture and dragging it onto another one moves it there. */
    @Test
    fun wordListOrderByDragging() {
        val app = AppViewModel(context)
        app.settings.setList(BilderKinoGame.id, listOf("ja", "nein", "mehr"))
        compose.setContent { LogoTheme { ParentScreen(app, initialPage = ParentPage.WordList(BilderKinoGame)) } }
        compose.waitForIdle()
        fun center(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center
        val from = center("Ja")
        val to = center("Mehr")
        compose.onRoot().performTouchInput { down(from) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onRoot().performTouchInput {
            for (step in 1..10) moveTo(from + (to - from) * (step / 10f))
        }
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(listOf("nein", "mehr", "ja"), app.selectionFor(BilderKinoGame))

        // A tap still switches a picture off.
        compose.onNodeWithText("Nein").performClick()
        compose.waitForIdle()
        assertEquals(listOf("mehr", "ja"), app.selectionFor(BilderKinoGame))
    }

    @Test
    fun parentsEditItem() {
        val app = AppViewModel(context)
        shot("parents-edit") { ParentScreen(app, initialPage = ParentPage.EditItem("ball")) }
    }

    @Test
    fun parentsVideos() {
        val app = AppViewModel(context)
        VideoStore(context).set("katze", Video.YouTube("dQw4w9WgXcQ"))
        shot("parents-videos") { ParentScreen(app, initialPage = ParentPage.GameSettings(BilderKinoGame)) }
    }

    @Test
    fun parentsProgress() {
        val app = AppViewModel(context)
        app.progress.clear()
        val now = 1_765_500_000_000L
        listOf("kanne", "tanne", "hose", "rose").forEachIndexed { i, _ ->
            app.progress.add(
                SessionRecord(
                    "was-ist-das", "benennen-alle", now + i * 3_600_000L,
                    listOf(RoundRecord("kanne", 1, true), RoundRecord("hose", 2, true), RoundRecord("katze", 3, false)),
                ),
            )
        }
        shot("parents-progress") { ParentScreen(app, initialTab = ParentTab.PROGRESS) }
    }

    /** Start screen with collected stars. */
    @Test
    fun home_withStars() {
        val app = AppViewModel(context)
        app.progress.clear()
        app.progress.add(SessionRecord("hoer-genau", "paare-alle", 0, List(6) { RoundRecord("kanne", 1, true) }))
        shot("home-stars") { HomeScreen(app) }
    }

    @Test
    fun celebration() = shot("celebration") {
        CelebrationScreen(AppViewModel(context), SessionResult("x", List(6) { RoundResult("kanne", 1, true) }))
    }

    @Test
    fun hoerGenau() = play(HoerGenauGame)

    @Test
    fun bildertafel() = play(BildertafelGame)

    /** „Bildertafel“ with its boards: first the overview, then a board. */
    @Test
    fun bildertafelBoards() {
        val app = AppViewModel(context)
        val set = app.wordSetFor(BildertafelGame)!!
        val session = GameSession(GameServices(app.content, SilentSpeaker()), set, rounds = 6, boards = app.playableBoards(BildertafelGame))
        shot("bildertafel-boards") { BildertafelGame.Play(session, onFinish = {}, onQuit = {}) }
        compose.onNodeWithText("Spielsachen").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Seifenblasen").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bildertafel-spielsachen.png")
        compose.onNodeWithContentDescription("Alle Bildertafeln").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fahrzeuge").assertExists()
    }

    @Test
    @Config(qualifiers = "w1280dp-h1400dp-port-xhdpi")
    fun parentsBoards() = shot("parents-boards") { ParentScreen(AppViewModel(context), initialPage = ParentPage.Boards(BildertafelGame)) }

    @Test
    fun parentsBoardEditor() = shot("parents-board") {
        ParentScreen(AppViewModel(context), initialPage = ParentPage.EditBoard(BildertafelGame, "tafel-spielsachen"))
    }

    /** With „Wörter unter den Bildern zeigen“ off, the start screen and the board show pictures only. */
    @Test
    fun withoutLabels() {
        val app = AppViewModel(context)
        compose.setContent {
            LogoTheme { CompositionLocalProvider(LocalShowLabels provides false) { HomeScreen(app) } }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Bildertafel").assertDoesNotExist()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/home-no-labels.png")
    }

    @Test
    fun boardWithoutLabels() {
        val content = ContentRepository(context)
        val set = BildertafelGame.wordSets(content.pack).first()
        val session = GameSession(GameServices(content, SilentSpeaker()), set, rounds = 6)
        shot("bildertafel-no-labels") {
            CompositionLocalProvider(LocalShowLabels provides false) { BildertafelGame.Play(session, onFinish = {}, onQuit = {}) }
        }
        compose.onNodeWithText("Trinken").assertDoesNotExist()
    }

    /** The parent area says „du“ unless „Sie“ is chosen. */
    @Test
    fun parentAreaSaysDuByDefault() {
        val app = AppViewModel(context)
        compose.setContent {
            val settings by app.settings.settings.collectAsState()
            LogoTheme {
                CompositionLocalProvider(LocalInformal provides settings.informal) {
                    ParentScreen(app, initialTab = ParentTab.PICTURES)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Tippe auf ein Bild", substring = true).assertExists()
        compose.runOnIdle { app.settings.setInformal(false) }
        compose.waitForIdle()
        compose.onNodeWithText("Tippen Sie auf ein Bild", substring = true).assertExists()
    }

    @Test
    fun bilderKino() {
        VideoStore(context).set("katze", Video.YouTube("dQw4w9WgXcQ"))
        play(BilderKinoGame)
    }

    /** A coloured square standing in for a photo. */
    private fun testPhoto(): android.graphics.Bitmap =
        android.graphics.Bitmap.createBitmap(512, 512, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(240, 180, 120))
        }

    @Test
    fun silbenTrommel() = play(SilbenTrommelGame)

    /** Without a microphone the adult judges, so the ✓ and ↻ buttons are visible. */
    @Test
    fun wasIstDas() = play(WasIstDasGame, JudgingMode.ADULT)
}
