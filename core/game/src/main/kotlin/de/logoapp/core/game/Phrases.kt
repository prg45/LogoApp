package de.logoapp.core.game

import de.logoapp.core.speech.Speaker
import kotlin.random.Random

/**
 * One thing the app says, e.g. the greeting on the start screen. The adult can change its text
 * (several lines: the app picks one at random each time) or switch it off in the parent area.
 * Placeholders in square brackets, e.g. „[Wort]“, are filled in when it is said.
 */
class Phrase(
    val id: String,
    /** Where it is said, e.g. „Startbildschirm“ or a game's title; groups the parent-area list. */
    val group: String,
    /** When it is said. */
    val title: String,
    val default: List<String>,
    /** The placeholders this phrase can use (besides [Lob] and [Mutmacher]). */
    val placeholders: List<String> = emptyList(),
)

/** The adult's choice for one [Phrase]: off, or other lines than the default. */
data class PhraseChoice(val on: Boolean = true, val lines: List<String>? = null)

/** Everything the app can say (besides the words themselves), shared by all games. */
object Phrases {
    const val WORD = "Wort"
    const val WORD_ARTICLE = "Wort mit Artikel"
    const val OTHER_ARTICLE = "getipptes Wort mit Artikel"
    const val HEARD = "Gehörtes"
    const val SYLLABLES = "Silben"
    const val STARS = "Sterne"
    const val ALL_STARS = "alle Sterne"

    // Shared
    val PRAISE = Phrase("lob", "Lob und Mut", "Lob, wenn etwas geklappt hat ([Lob])",
        listOf("Super!", "Toll gemacht!", "Richtig!", "Prima!", "Klasse!", "Sehr gut!"))
    val ENCOURAGE = Phrase("mut", "Lob und Mut", "Mutmacher nach einem Fehlversuch ([Mutmacher])",
        listOf("Fast!", "Gut probiert!", "Noch einmal!"))

    // Start and end
    val WELCOME = Phrase("start", "Startbildschirm", "Begrüßung auf dem Startbildschirm",
        listOf("Hallo! Womit möchtest du spielen?"))
    val END_STARS = Phrase("ende-sterne", "Ende einer Übung", "Am Ende, mit gesammelten Sternen",
        listOf("Super gemacht! Du hast [Sterne] gesammelt. Jetzt hast du schon [alle Sterne]!"), listOf(STARS, ALL_STARS))
    val END_NO_STARS = Phrase("ende-ohne", "Ende einer Übung", "Am Ende, ohne Stern",
        listOf("Schön, dass du mitgespielt hast! Beim nächsten Mal sammeln wir Sterne."))

    // Hör genau!
    private const val HOER = "Hör genau!"
    val HOER_INTRO = Phrase("hoer-start", HOER, "Zu Beginn",
        listOf("Hör genau! Ich sage ein Wort. Tippe auf das richtige Bild."))
    val HOER_ASK = Phrase("hoer-frage", HOER, "Aufgabe in jeder Runde", listOf("Zeig mir: [Wort]!"), listOf(WORD))
    val HOER_RIGHT = Phrase("hoer-richtig", HOER, "Richtiges Bild getippt",
        listOf("[Lob] Das ist [Wort mit Artikel]."), listOf(WORD, WORD_ARTICLE))
    val HOER_WRONG = Phrase("hoer-falsch", HOER, "Falsches Bild getippt (erster Versuch)",
        listOf("Das ist [getipptes Wort mit Artikel]. Hör noch mal: [Wort]."), listOf(WORD, OTHER_ARTICLE))
    val HOER_SHOWN = Phrase("hoer-zeigen", HOER, "Nach dem zweiten Fehlversuch (die App zeigt das Bild)",
        listOf("[Mutmacher] Hier ist [Wort mit Artikel]."), listOf(WORD, WORD_ARTICLE))

    // Was ist das?
    private const val WAS = "Was ist das?"
    val WAS_FIRST = Phrase("was-erste", WAS, "Frage in der ersten Runde", listOf("Was ist das? Sag es ganz laut!"))
    val WAS_ASK = Phrase("was-frage", WAS, "Frage in den weiteren Runden (und beim Wiederholen)", listOf("Was ist das?"))
    val WAS_LOUDER = Phrase("was-lauter", WAS, "Die App hat nichts gehört", listOf("Sag es ruhig laut!"))
    val WAS_CONFUSED = Phrase("was-verwechselt", WAS, "Ähnliches Wort gehört (z. B. Tanne statt Kanne)",
        listOf("[Mutmacher] Das klang wie [Gehörtes]. Hör mal: [Wort]."), listOf(WORD, HEARD))
    val WAS_AGAIN = Phrase("was-nochmal", WAS, "Nicht verstanden", listOf("Sag es noch einmal!"))
    val WAS_ADULT_AGAIN = Phrase("was-vorsagen", WAS, "Erwachsene/r tippt ↻ (erster Versuch)",
        listOf("Hör mal: [Wort]. Jetzt du!"), listOf(WORD))
    val WAS_MODEL = Phrase("was-nachsprechen", WAS, "Nach zwei Fehlversuchen: Wort vorsagen",
        listOf("Das ist [Wort mit Artikel]. Sag mal: [Wort]!"), listOf(WORD, WORD_ARTICLE))
    val WAS_RIGHT = Phrase("was-richtig", WAS, "Richtig benannt",
        listOf("[Lob] Das ist [Wort mit Artikel]."), listOf(WORD, WORD_ARTICLE))
    val WAS_REPEATED = Phrase("was-nachgesprochen", WAS, "Nach dem Vorsagen richtig nachgesprochen",
        listOf("Genau. Das ist [Wort mit Artikel]."), listOf(WORD, WORD_ARTICLE))
    val WAS_NOT_REPEATED = Phrase("was-aufloesung", WAS, "Nach dem Vorsagen nicht nachgesprochen",
        listOf("Das ist [Wort mit Artikel]."), listOf(WORD, WORD_ARTICLE))

    // Silben-Trommel
    private const val SILBEN = "Silben-Trommel"
    val SILBEN_INTRO = Phrase("silben-start", SILBEN, "Zu Beginn",
        listOf("Silben-Trommel! Ich sage ein Wort. Trommle für jede Silbe einmal."))
    val SILBEN_RIGHT = Phrase("silben-richtig", SILBEN, "Richtig getrommelt (danach trommelt die App das Wort vor)", listOf("[Lob]"))
    val SILBEN_COUNT = Phrase("silben-anzahl", SILBEN, "Nach dem Vortrommeln", listOf("[Silben]."), listOf(SYLLABLES))
    val SILBEN_RETRY = Phrase("silben-nochmal", SILBEN, "Falsch getrommelt (erster Versuch), vor dem Vortrommeln",
        listOf("[Mutmacher] Hör mal:"))
    val SILBEN_YOUR_TURN = Phrase("silben-jetztdu", SILBEN, "Nach dem Vortrommeln (erster Versuch)", listOf("Jetzt du!"))
    val SILBEN_SHOWN = Phrase("silben-zeigen", SILBEN, "Nach dem zweiten Fehlversuch, vor dem Vortrommeln",
        listOf("Gut probiert! So geht es:"))

    // Picture boards
    val BOARD_CHOOSE = Phrase("tafel-waehlen", "Bildertafel", "Übersicht der Tafeln", listOf("Welche Tafel möchtest du?"))
    val BOARD_TAP = Phrase("tafel-tippen", "Bildertafel", "Zu Beginn, wenn es nur eine Tafel gibt", listOf("Tippe auf ein Bild!"))
    val KINO_TAP = Phrase("kino-tippen", "Bilder-Kino", "Zu Beginn", listOf("Tippe auf ein Bild!"))

    val ALL: List<Phrase> = listOf(
        WELCOME, END_STARS, END_NO_STARS, PRAISE, ENCOURAGE,
        HOER_INTRO, HOER_ASK, HOER_RIGHT, HOER_WRONG, HOER_SHOWN,
        WAS_FIRST, WAS_ASK, WAS_LOUDER, WAS_CONFUSED, WAS_AGAIN, WAS_ADULT_AGAIN, WAS_MODEL, WAS_RIGHT, WAS_REPEATED, WAS_NOT_REPEATED,
        SILBEN_INTRO, SILBEN_RIGHT, SILBEN_COUNT, SILBEN_RETRY, SILBEN_YOUR_TURN, SILBEN_SHOWN,
        BOARD_CHOOSE, BOARD_TAP, KINO_TAP,
    )

    /** Spoken numbers for small counts, e.g. for syllables. */
    fun number(n: Int): String = when (n) {
        1 -> "eins"; 2 -> "zwei"; 3 -> "drei"; 4 -> "vier"; 5 -> "fünf"; 6 -> "sechs"
        else -> n.toString()
    }

    /** „Eine Silbe“, „Zwei Silben“ … */
    fun syllables(n: Int): String = if (n == 1) "Eine Silbe" else "${number(n).replaceFirstChar { it.uppercase() }} Silben"

    /** „einen Stern“, „3 Sterne“ … */
    fun stars(n: Int): String = if (n == 1) "einen Stern" else "$n Sterne"
}

/** The texts as the adult set them up; [text] gives what to say, or null if it is switched off. */
class PhraseBook(
    private val choices: Map<String, PhraseChoice> = emptyMap(),
    private val random: Random = Random,
) {
    /** The lines in use for [phrase] (the adult's or the default); empty if switched off. */
    fun lines(phrase: Phrase): List<String> {
        val choice = choices[phrase.id]
        if (choice?.on == false) return emptyList()
        return (choice?.lines ?: phrase.default).map { it.trim() }.filter { it.isNotEmpty() }
    }

    /** One of the lines for [phrase] with its placeholders filled in; null if there is nothing to say. */
    fun text(phrase: Phrase, vararg values: Pair<String, String>): String? {
        val line = lines(phrase).ifEmpty { return null }.random(random)
        return fill(line, values.toMap())
    }

    /** Fills [line]'s placeholders: [Lob] and [Mutmacher] with one of their lines, the rest from [values]. */
    fun fill(line: String, values: Map<String, String>): String? {
        var text = line
        if ("[Lob]" in text) text = text.replace("[Lob]", lines(Phrases.PRAISE).randomOrNull(random) ?: "")
        if ("[Mutmacher]" in text) text = text.replace("[Mutmacher]", lines(Phrases.ENCOURAGE).randomOrNull(random) ?: "")
        for ((key, value) in values) text = text.replace("[$key]", value)
        return text.replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() && it != "." }
    }
}

/** Says [phrase] unless the adult switched it off. */
suspend fun Speaker.say(book: PhraseBook, phrase: Phrase, vararg values: Pair<String, String>) {
    book.text(phrase, *values)?.let { say(it) }
}
