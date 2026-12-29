package mm.za.narhtaung.download

import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import kotlin.random.Random

class AudioDownloaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val content = Random(1).nextBytes(2_500)
    private val requestedRanges = mutableListOf<String?>()
    private lateinit var target: File

    /** Set to a request number (1-based) to make that request fail with a 503. */
    private var failingRequest = -1

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val range = request.headers["Range"]
                requestedRanges += range
                if (requestedRanges.size == failingRequest) return MockResponse.Builder().code(503).build()
                return rangeResponse(range)
            }
        }
        server.start()
        target = File(folder.root, "audio/track.m4a.part")
    }

    @After
    fun tearDown() = server.close()

    private fun rangeResponse(range: String?): MockResponse {
        val (start, end) = range!!.removePrefix("bytes=").split('-').map { it.toInt() }
        if (start >= content.size) {
            return MockResponse.Builder().code(416).addHeader("Content-Range", "bytes */${content.size}").build()
        }
        val last = minOf(end, content.size - 1)
        return MockResponse.Builder()
            .code(206)
            .addHeader("Content-Range", "bytes $start-$last/${content.size}")
            .body(Buffer().write(content, start, last - start + 1))
            .build()
    }

    private fun downloader() = AudioDownloader(OkHttpClient(), chunkBytes = 1_000)
    private val url get() = server.url("/audio").toString()

    @Test
    fun `downloads the whole file in chunks`() = runTest {
        val total = downloader().download(url, target)

        assertEquals(content.size.toLong(), total)
        assertArrayEquals(content, target.readBytes())
        assertEquals(listOf("bytes=0-999", "bytes=1000-1999", "bytes=2000-2999"), requestedRanges)
    }

    @Test
    fun `resumes from the bytes already on disk`() = runTest {
        target.parentFile!!.mkdirs()
        target.writeBytes(content.copyOf(1_300))

        downloader().download(url, target)

        assertArrayEquals(content, target.readBytes())
        assertEquals("bytes=1300-2299", requestedRanges.first())
    }

    @Test
    fun `keeps the partial file when a request fails, then finishes on the next attempt`() = runTest {
        failingRequest = 2
        val error = assertThrows(HttpStatusException::class.java) {
            kotlinx.coroutines.runBlocking { downloader().download(url, target) }
        }
        assertEquals(503, error.code)
        assertEquals(1_000L, target.length())

        failingRequest = -1
        downloader().download(url, target)

        assertArrayEquals(content, target.readBytes())
        assertEquals("bytes=1000-1999", requestedRanges[2])
    }

    @Test
    fun `treats an already complete partial file as done`() = runTest {
        target.parentFile!!.mkdirs()
        target.writeBytes(content)

        assertEquals(content.size.toLong(), downloader().download(url, target))
        assertArrayEquals(content, target.readBytes())
    }

    @Test
    fun `starts over when the partial file is larger than the real one`() = runTest {
        target.parentFile!!.mkdirs()
        target.writeBytes(ByteArray(9_000))

        downloader().download(url, target)

        assertArrayEquals(content, target.readBytes())
    }

    @Test
    fun `accepts a server that ignores Range and sends everything`() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().code(200).body(Buffer().write(content)).build()
        }
        target.parentFile!!.mkdirs()
        target.writeBytes(content.copyOf(400))

        downloader().download(url, target)

        assertArrayEquals(content, target.readBytes())
    }

    @Test
    fun `reports progress up to the total`() = runTest {
        val reports = mutableListOf<Pair<Long, Long>>()
        downloader().download(url, target) { downloaded, total -> reports += downloaded to total }

        assertTrue(reports.isNotEmpty())
        assertEquals(content.size.toLong() to content.size.toLong(), reports.last())
    }

    @Test
    fun `fails with the status code when the link has expired`() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = MockResponse.Builder().code(403).build()
        }
        val error = assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking { downloader().download(url, target) }
        }
        assertEquals(403, (error as HttpStatusException).code)
    }
}
