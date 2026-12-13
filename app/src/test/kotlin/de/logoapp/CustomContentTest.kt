package de.logoapp

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.game.Phrases
import de.logoapp.core.model.Article
import de.logoapp.core.model.ItemEdit
import de.logoapp.game.bilderkino.BilderKinoGame
import de.logoapp.game.bildertafel.BildertafelGame
import de.logoapp.core.model.Board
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
    fun imageAndNameOfABundledWordCanBeRestoredSeparately() {
        val content = ContentRepository(context)
        content.edit("ball", ItemEdit("Fußball", Article.DER, listOf("Fuß", "ball"), content.savePhoto(photo())))
        content.edit("auto", ItemEdit("Wagen", Article.DER, listOf("Wa", "gen"), content.savePhoto(photo())))

        content.resetImage("ball")
        assertEquals("images/ball.png", content.pack.item("ball").image)
        assertEquals("the name stays", "Fußball", content.pack.item("ball").word)

        content.resetName("ball")
        assertEquals("Ball", content.pack.item("ball").word)
        assertFalse("nothing changed any more", "ball" in content.customization.value.edits)

        content.resetName("auto")
        assertEquals("Auto", content.pack.item("auto").word)
        assertTrue("the photo stays", content.pack.item("auto").hasUserImage)

        val own = content.add("Oma", null, listOf("O", "ma"), content.savePhoto(photo()))
        content.resetAll()
        assertEquals("images/auto.png", content.pack.item("auto").image)
        assertEquals("own words stay", "Oma", content.pack.item(own).word)
        assertEquals("only the own word's photo is left", 1, photoFiles())
    }

    @Test
    fun phrasesAreStored() {
        val app = AppViewModel(context)
        app.settings.setPhraseText(Phrases.WELCOME.id, listOf("Hallo Mia!", "Schön, dass du da bist!"))
        app.settings.setPhraseOn(Phrases.HOER_INTRO.id, false)
        val reopened = SettingsStore(context).settings.value.phraseBook
        assertEquals(listOf("Hallo Mia!", "Schön, dass du da bist!"), reopened.lines(Phrases.WELCOME))
        assertNull(reopened.text(Phrases.HOER_INTRO))
        app.settings.resetPhrases()
        assertEquals(Phrases.WELCOME.default, SettingsStore(context).settings.value.phraseBook.lines(Phrases.WELCOME))
    }

    @Test
    fun everyGameHasItsOwnListAndDeletedWordsDisappearFromIt() {
        val app = AppViewModel(context)
        val default = app.selectionFor(BilderKinoGame)
        assertTrue("the picture cinema starts with animals", "katze" in default)

        val id = app.content.add("Kita", Article.DIE, listOf("Ki", "ta"), app.content.savePhoto(photo()))
        app.settings.setList(BilderKinoGame.id, listOf("ja", "nein", id))
        assertEquals(listOf("ja", "nein", id), app.selectionFor(BilderKinoGame))
        assertEquals(listOf("ja", "nein", id), app.wordSetFor(BilderKinoGame)!!.items)

        app.content.delete(id)
        assertEquals(listOf("ja", "nein"), app.selectionFor(BilderKinoGame))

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

    @Test
    fun picturesBoards() {
        val app = AppViewModel(context)
        assertEquals(
            listOf("Alltag", "Tiere", "Essen und Trinken", "Spielsachen", "Fahrzeuge"),
            app.boardsFor(BildertafelGame).map { it.name },
        )
        assertEquals("kuscheln", app.boardsFor(BildertafelGame).first().icon)

        // A word list arranged before boards existed is kept as the first board.
        app.settings.setList(BildertafelGame.id, listOf("ja", "nein"))
        val boards = app.boardsFor(BildertafelGame)
        assertEquals("Meine Bildertafel", boards.first().name)
        assertEquals(listOf("ja", "nein"), boards.first().items)

        // Own boards are stored; deleted words disappear from them; empty boards are not played.
        val id = app.content.add("Oma", null, listOf("O", "ma"), app.content.savePhoto(photo()))
        app.setBoards(listOf(Board("b1", "Leute", icon = id, items = listOf(id, "ja")), Board("b2", "Leer")))
        assertEquals(listOf("Leute", "Leer"), AppViewModel(context).boardsFor(BildertafelGame).map { it.name })
        app.content.delete(id)
        val playable = app.playableBoards(BildertafelGame)
        assertEquals(listOf(Board("b1", "Leute", icon = null, items = listOf("ja"))), playable)
        assertEquals("the first picture stands in for a deleted icon", "ja", playable.single().iconItem(app.content.pack)!!.id)

        // Without any picture on any board, the game is not offered.
        app.setBoards(listOf(Board("b2", "Leer")))
        assertFalse(app.homeGames().any { it.id == BildertafelGame.id })
    }
}
