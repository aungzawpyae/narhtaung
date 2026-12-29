package mm.za.narhtaung.browse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoUrlDetectorTest {
    @Test
    fun `reads the id from watch, short, shorts and live links`() {
        val id = "dQw4w9WgXcQ"
        listOf(
            "https://www.youtube.com/watch?v=$id",
            "https://m.youtube.com/watch?v=$id&t=42s",
            "https://m.youtube.com/watch?list=PL123&v=$id",
            "https://music.youtube.com/watch?v=$id",
            "https://youtu.be/$id?si=abc",
            "https://www.youtube.com/shorts/$id",
            "https://www.youtube.com/live/$id?feature=share",
        ).forEach { url -> assertEquals(url, id, VideoUrlDetector.videoId(url)) }
    }

    @Test
    fun `ignores pages that are not a video`() {
        listOf(
            "https://m.youtube.com/",
            "https://m.youtube.com/results?search_query=laravel",
            "https://m.youtube.com/@somechannel/membership",
            "https://m.youtube.com/watch?v=tooshort",
            "https://accounts.google.com/signin?continue=https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://example.com/watch?v=dQw4w9WgXcQ",
            "not a url",
            "",
        ).forEach { url -> assertNull(url, VideoUrlDetector.videoId(url)) }
    }

    @Test
    fun `finds the link inside shared text`() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            VideoUrlDetector.firstVideoUrl("Watch this! https://youtu.be/dQw4w9WgXcQ?si=xyz via the app"),
        )
        assertNull(VideoUrlDetector.firstVideoUrl("no link here, see https://example.com"))
    }
}
