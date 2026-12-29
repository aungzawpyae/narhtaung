package mm.za.narhtaung.extract

data class ResolvedAudio(
    val id: String,
    val title: String,
    val channel: String,
    val durationMs: Long,
    val sourceUrl: String,
    val thumbnailUrl: String?,
    /** Short-lived direct URL of the audio-only stream. */
    val audioUrl: String,
    /** 0 when the source did not report a size. */
    val sizeBytes: Long,
    val membersOnly: Boolean = false,
)

enum class ResolveError { NETWORK, MEMBERS_ONLY, SIGN_IN_REQUIRED, UNAVAILABLE, NO_AUDIO }

class ResolveException(val error: ResolveError, cause: Throwable? = null) : Exception(error.name, cause)

/** Turns a video page URL into a downloadable audio stream. Swap the implementation here if the source breaks. */
interface Extractor {
    /** @throws ResolveException */
    suspend fun resolve(url: String): ResolvedAudio
}
