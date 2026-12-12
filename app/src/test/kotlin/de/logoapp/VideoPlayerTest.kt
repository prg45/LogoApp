package de.logoapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import de.logoapp.game.bilderkino.CLOSE_HOLD_MS
import de.logoapp.game.bilderkino.Video
import de.logoapp.game.bilderkino.VideoPlayer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi")
class VideoPlayerTest {
    @get:Rule
    val compose = createComposeRule()

    private var closed = 0

    private fun open() {
        compose.mainClock.autoAdvance = false
        compose.setContent { VideoPlayer(Video.File("file:///nicht/da.mp4", "Test"), onClose = { closed++ }) }
        compose.mainClock.advanceTimeBy(100)
    }

    private val screen get() = compose.onNodeWithContentDescription("Video. Zum Schließen lange drücken.")

    @Test
    fun aShortTapDoesNotClose() {
        open()
        screen.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        screen.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(CLOSE_HOLD_MS.toLong())
        assertEquals(0, closed)
    }

    @Test
    fun holdingAnywhereCloses() {
        open()
        screen.performTouchInput { down(topLeft + androidx.compose.ui.geometry.Offset(50f, 50f)) }
        compose.mainClock.advanceTimeBy(CLOSE_HOLD_MS - 300L)
        assertEquals(0, closed)
        compose.mainClock.advanceTimeBy(400)
        assertEquals(1, closed)
    }
}
