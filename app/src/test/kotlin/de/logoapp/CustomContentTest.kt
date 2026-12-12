package de.logoapp

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.model.Article
import de.logoapp.core.model.ItemEdit
import de.logoapp.game.bildertafel.BildertafelGame
import de.logoapp.game.hoergenau.HoerGenauGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomContentTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun photo() = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    private fun photoFiles() = File(context.filesDir, "custom/photos").listFiles()?.size ?: 0

    @Test
    fun ownWordsSurviveRestartAndCanBeDeleted() {
        val content = ContentRepository(context)
        val id = content.add("Oma", null, listOf("O", "ma"), content.savePhoto(photo()))
        assertEquals(1, photoFiles())

        val reopened = ContentRepository(context)
        val oma = reopened.pack.item(id)
        assertEquals("Oma", oma.word)
        assertNull(oma.article)
        assertNotNull(reopened.image(oma))

        reopened.delete(id)
        assertFalse(reopened.pack.items.any { it.id == id })
        assertEquals("the photo is deleted with the word", 0, photoFiles())
    }

    @Test
    fun replacedPhotoOfABundledWordCanBeUndone() {
        val content = ContentRepository(context)
        val path = content.savePhoto(photo())
        content.edit("ball", ItemEdit("Ball", Article.DER, listOf("Ball"), path))
        assertTrue(content.pack.item("ball").hasUserImage)
        content.reset("ball")
        assertEquals("images/ball.png", content.pack.item("ball").image)
        assertEquals(0, photoFiles())
    }

    @Test
    fun everyGameHasItsOwnListAndDeletedWordsDisappearFromIt() {
        val app = AppViewModel(context)
        val default = app.selectionFor(BildertafelGame)
        assertTrue("the picture board starts with everyday words", "trinken" in default)

        val id = app.content.add("Kita", Article.DIE, listOf("Ki", "ta"), app.content.savePhoto(photo()))
        app.settings.setList(BildertafelGame.id, listOf("ja", "nein", id))
        assertEquals(listOf("ja", "nein", id), app.selectionFor(BildertafelGame))
        assertEquals(listOf("ja", "nein", id), app.wordSetFor(BildertafelGame)!!.items)

        app.content.delete(id)
        assertEquals(listOf("ja", "nein"), app.selectionFor(BildertafelGame))

        // Pair games pick minimal pairs; their session list contains both words of each pair.
        app.settings.setList(HoerGenauGame.id, listOf("kanne-tanne"))
        val set = app.wordSetFor(HoerGenauGame)!!
        assertEquals(listOf("kanne-tanne"), set.pairs)
        assertEquals(listOf("kanne", "tanne"), set.items)
    }

    @Test
    fun startScreenOrderAndHiddenGames() {
        val app = AppViewModel(context)
        assertEquals(GameRegistry.games, app.homeGames())

        app.settings.setHomeOrder(listOf("silben-trommel", "bildertafel"))
        app.settings.setGameVisible("hoer-genau", false)
        assertEquals(
            listOf("silben-trommel", "bildertafel", "bilder-kino", "was-ist-das"),
            app.homeGames().map { it.id },
        )

        // A game without words is not offered.
        app.settings.setList("bilder-kino", emptyList())
        assertFalse(app.homeGames().any { it.id == "bilder-kino" })
    }
}
