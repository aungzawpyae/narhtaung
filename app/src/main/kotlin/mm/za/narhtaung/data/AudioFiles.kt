package mm.za.narhtaung.data

import android.content.Context
import java.io.File

/** Where downloaded audio and thumbnails live inside app-private storage. */
class AudioFiles(context: Context) {
    private val audioDir = File(context.filesDir, "audio")
    private val thumbDir = File(context.filesDir, "thumbs")

    fun audioName(trackId: String) = "$trackId.m4a"
    fun thumbName(trackId: String) = "$trackId.jpg"

    fun audio(trackId: String) = File(audioDir, audioName(trackId))
    fun partial(trackId: String) = File(audioDir, "${audioName(trackId)}.part")
    fun thumb(trackId: String) = File(thumbDir, thumbName(trackId))

    fun audioOf(track: Track): File? = track.fileName?.let { File(audioDir, it) }
    fun thumbOf(track: Track): File? = track.thumbName?.let { File(thumbDir, it) }

    fun deleteAll(trackId: String) {
        audio(trackId).delete()
        partial(trackId).delete()
        thumb(trackId).delete()
    }
}
