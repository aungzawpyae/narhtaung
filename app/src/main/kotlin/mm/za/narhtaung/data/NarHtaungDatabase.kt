package mm.za.narhtaung.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Track::class, Playlist::class, PlaylistTrack::class],
    version = 1,
    exportSchema = false,
)
abstract class NarHtaungDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        fun create(context: Context): NarHtaungDatabase =
            Room.databaseBuilder(context, NarHtaungDatabase::class.java, "narhtaung.db").build()
    }
}
