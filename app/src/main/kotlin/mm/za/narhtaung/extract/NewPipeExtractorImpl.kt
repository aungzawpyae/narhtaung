package mm.za.narhtaung.extract

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.ExtractionException
import org.schabi.newpipe.extractor.exceptions.PaidContentException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException

/** Public videos only — it never sends account cookies. */
class NewPipeExtractorImpl(client: OkHttpClient) : Extractor {
    init {
        NewPipe.init(NewPipeDownloader(client))
    }

    override suspend fun resolve(url: String): ResolvedAudio = withContext(Dispatchers.IO) {
        try {
            val info = StreamInfo.getInfo(url)
            val stream = bestM4aStream(info.audioStreams) ?: throw ResolveException(ResolveError.NO_AUDIO)
            ResolvedAudio(
                id = info.id,
                title = info.name,
                channel = info.uploaderName.orEmpty(),
                durationMs = info.duration * 1000,
                sourceUrl = info.url,
                thumbnailUrl = info.thumbnails.maxByOrNull { it.height }?.url,
                audioUrl = stream.content,
                sizeBytes = (stream.itagItem?.contentLength ?: 0).coerceAtLeast(0),
            )
        } catch (e: PaidContentException) {
            throw ResolveException(ResolveError.MEMBERS_ONLY, e)
        } catch (e: SignInConfirmNotBotException) {
            throw ResolveException(ResolveError.SIGN_IN_REQUIRED, e)
        } catch (e: AgeRestrictedContentException) {
            throw ResolveException(ResolveError.SIGN_IN_REQUIRED, e)
        } catch (e: ReCaptchaException) {
            throw ResolveException(ResolveError.SIGN_IN_REQUIRED, e)
        } catch (e: ContentNotAvailableException) {
            throw ResolveException(ResolveError.UNAVAILABLE, e)
        } catch (e: ExtractionException) {
            throw ResolveException(ResolveError.UNAVAILABLE, e)
        } catch (e: IOException) {
            throw ResolveException(ResolveError.NETWORK, e)
        }
    }

    /** Highest-bitrate plain-HTTP M4A, preferring the original language over dubbed tracks. */
    private fun bestM4aStream(streams: List<AudioStream>): AudioStream? {
        val candidates = streams.filter {
            it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.format == MediaFormat.M4A
        }
        val originals = candidates.filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }
        return originals.ifEmpty { candidates }.maxByOrNull { it.averageBitrate }
    }
}
