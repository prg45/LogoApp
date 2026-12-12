package de.logoapp.core.content

import de.logoapp.core.model.ContentPackParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the content pack that ships with the app. */
class BundledContentTest {

    private val root = File("src/main/assets/content")
    private val pack = ContentPackParser.parse(File(root, "pack.json").readText())

    @Test
    fun packIsValid() {
        val problems = ContentPackParser.validate(pack) { File(root, it).isFile }
        assertEquals("Problems in pack.json:\n" + problems.joinToString("\n"), emptyList<String>(), problems)
    }

    @Test
    fun everyImageIsUsed() {
        val used = pack.items.map { File(it.image).name }.toSet()
        val unused = File(root, "images").list()!!.filter { it !in used }
        assertTrue("Unused images: $unused", unused.isEmpty())
    }
}
