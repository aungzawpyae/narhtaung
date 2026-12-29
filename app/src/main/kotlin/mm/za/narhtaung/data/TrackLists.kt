package mm.za.narhtaung.data

/** Unfinished tracks, most recently played first. */
fun List<Track>.continueListening(): List<Track> =
    filter { it.status == TrackStatus.READY && it.resumePositionMs != null }
        .sortedByDescending { it.lastPlayedAt ?: 0L }

/** Only this phone's listening counts — tracks never played are left out. */
fun List<Track>.mostPlayed(): List<Track> =
    filter { it.playCount > 0 }.sortedByDescending { it.playCount }

fun List<Track>.favourites(): List<Track> = filter { it.isFavourite }

/** Recently played playlists first, then the newest ones never played. */
fun List<PlaylistWithTracks>.recentlyPlayedFirst(): List<PlaylistWithTracks> =
    sortedWith(
        compareByDescending<PlaylistWithTracks> { it.playlist.lastPlayedAt ?: 0L }
            .thenByDescending { it.playlist.createdAt },
    )

/** Returns a copy with the item at [from] moved to [to]; out-of-range moves return the list unchanged. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from !in indices || to !in indices || from == to) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}
