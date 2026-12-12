package de.logoapp.game.bilderkino

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLinksTest {
    private val id = "dQw4w9WgXcQ"

    @Test
    fun acceptsTheUsualLinkForms() {
        for (link in listOf(
            id,
            "https://youtu.be/$id",
            "https://youtu.be/$id?si=AbCdEf123",
            "https://www.youtube.com/watch?v=$id",
            "https://m.youtube.com/watch?feature=share&v=$id&t=42s",
            "youtube.com/watch?v=$id",
            "https://www.youtube.com/shorts/$id",
            "https://www.youtube-nocookie.com/embed/$id",
            "  https://youtu.be/$id  ",
        )) {
            assertEquals(link, id, YouTubeLinks.videoId(link))
        }
    }

    @Test
    fun rejectsOtherLinks() {
        for (link in listOf("", "hallo", "https://example.com/watch?v=$id", "https://www.youtube.com/@kanal", "https://youtu.be/kurz")) {
            assertNull(link, YouTubeLinks.videoId(link))
        }
    }
}
