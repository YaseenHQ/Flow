package io.github.aedev.flow.data.local

import androidx.room.withTransaction
import io.github.aedev.flow.data.local.dao.PlaylistDao
import io.github.aedev.flow.data.local.dao.PlaylistWithCount
import io.github.aedev.flow.data.local.dao.VideoDao
import io.github.aedev.flow.data.local.entity.PlaylistEntity
import io.github.aedev.flow.data.local.entity.PlaylistVideoCrossRef
import io.github.aedev.flow.data.local.entity.VideoEntity
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.model.normalizePlaylistVideos
import io.github.aedev.flow.ui.screens.playlists.PlaylistInfo
import io.github.aedev.flow.utils.parseRelativeToTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val videoDao: VideoDao,
    private val database: AppDatabase
) {
    constructor(context: android.content.Context) : this(
        AppDatabase.getDatabase(context).playlistDao(),
        AppDatabase.getDatabase(context).videoDao(),
        AppDatabase.getDatabase(context)
    )
    // Watch Later Logic (using a special hardcoded playlist ID "watch_later")
    companion object {
        const val WATCH_LATER_ID = "watch_later"
        const val SAVED_SHORTS_ID = "saved_shorts"
    }

    suspend fun updateVideoMetadata(video: Video) {
        val normalizedVideo = parseRelativeToTimestamp(video.uploadDate)
            ?.let { parsedTimestamp ->
                val stableTimestamp = video.timestamp.takeIf { it > 0L }
                    ?.let { minOf(it, parsedTimestamp) }
                    ?: parsedTimestamp
                video.copy(timestamp = stableTimestamp)
            }
            ?: video
        val entity = VideoEntity.fromDomain(normalizedVideo)
        videoDao.insertVideoOrIgnore(entity)
        videoDao.updateVideoMetadata(
            id = entity.id,
            title = entity.title,
            channelName = entity.channelName,
            channelId = entity.channelId,
            thumbnailUrl = entity.thumbnailUrl,
            duration = entity.duration,
            viewCount = entity.viewCount,
            uploadDate = entity.uploadDate,
            timestamp = entity.timestamp,
            description = entity.description,
            channelThumbnailUrl = entity.channelThumbnailUrl
        )
    }

    // Saved Shorts Logic
    suspend fun addToSavedShorts(video: Video) {
        database.withTransaction {
            // Ensure saved shorts playlist exists
            val savedShorts = playlistDao.getPlaylist(SAVED_SHORTS_ID)
            if (savedShorts == null) {
                playlistDao.insertPlaylist(
                    PlaylistEntity(
                        id = SAVED_SHORTS_ID,
                        name = "Saved Shorts",
                        description = "Your saved shorts",
                        thumbnailUrl = "",
                        isPrivate = true,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }

            // Save video and relationship together so the playlist never exposes a dangling row.
            updateVideoMetadata(video)
            val position = System.currentTimeMillis()
            playlistDao.insertPlaylistVideoCrossRef(
                PlaylistVideoCrossRef(
                    playlistId = SAVED_SHORTS_ID,
                    videoId = video.id,
                    position = -position
                )
            )
        }
    }

    suspend fun removeFromSavedShorts(videoId: String) {
        removeVideoFromPlaylist(SAVED_SHORTS_ID, videoId)
    }

    fun getSavedShortsFlow(): Flow<List<Video>> = 
        playlistDao.getVideosForPlaylist(SAVED_SHORTS_ID).map { entities ->
            entities.map { it.toDomain() }
        }

    fun getVideoOnlySavedShortsFlow(): Flow<List<Video>> = 
        getSavedShortsFlow().map { list -> list.filter { !it.isMusic } }

    suspend fun isInSavedShorts(videoId: String): Boolean {
        val videos = playlistDao.getVideosForPlaylist(SAVED_SHORTS_ID).firstOrNull() ?: emptyList()
        return videos.any { it.id == videoId }
    }

    suspend fun addToWatchLater(video: Video) {
        try {
            android.util.Log.d("PlaylistRepository", "Adding video to Watch Later: ${video.id}")
            database.withTransaction {
                val watchLater = playlistDao.getPlaylist(WATCH_LATER_ID)
                if (watchLater == null) {
                    android.util.Log.d("PlaylistRepository", "Creating Watch Later playlist")
                    playlistDao.insertPlaylist(
                        PlaylistEntity(
                            id = WATCH_LATER_ID,
                            name = "Watch Later",
                            description = "Your watch later list",
                            thumbnailUrl = "",
                            isPrivate = true,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }

                // Save video and relationship together so concurrent consumers see one state.
                android.util.Log.d("PlaylistRepository", "Inserting video metadata")
                updateVideoMetadata(video)
                val position = System.currentTimeMillis()
                android.util.Log.d("PlaylistRepository", "Inserting cross-ref")
                playlistDao.insertPlaylistVideoCrossRef(
                    PlaylistVideoCrossRef(
                        playlistId = WATCH_LATER_ID,
                        videoId = video.id,
                        position = -position
                    )
                )
            }
            android.util.Log.d("PlaylistRepository", "Successfully added to Watch Later")
        } catch (e: Exception) {
            android.util.Log.e("PlaylistRepository", "Failed to add to Watch Later", e)
            throw e
        }
    }

    suspend fun removeFromWatchLater(videoId: String) {
        removeVideoFromPlaylist(WATCH_LATER_ID, videoId)
    }
    
    suspend fun clearWatchLater() {
        database.withTransaction {
            playlistDao.deletePlaylist(WATCH_LATER_ID)
        }
    }

    fun getWatchLaterVideosFlow(): Flow<List<Video>> = 
        playlistDao.getVideosForPlaylist(WATCH_LATER_ID).map { entities ->
            entities.map { it.toDomain() }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    fun getVideoOnlyWatchLaterFlow(): Flow<List<Video>> = 
        getWatchLaterVideosFlow().map { list -> list.filter { !it.isMusic } }
    
    fun getMusicOnlyWatchLaterFlow(): Flow<List<Video>> = 
        getWatchLaterVideosFlow().map { list -> list.filter { it.isMusic } }

    fun getWatchLaterIdsFlow(): Flow<Set<String>> = 
        playlistDao.getVideosForPlaylist(WATCH_LATER_ID).map { entities ->
            entities.map { it.id }.toSet()
        }

    fun isVideoSavedToAnyPlaylistFlow(videoId: String): Flow<Boolean> =
        playlistDao.getVideoPlaylistMembershipCount(videoId).map { it > 0 }

    suspend fun isInWatchLater(videoId: String): Boolean {
        return try {
            playlistDao.isVideoInPlaylist(WATCH_LATER_ID, videoId) > 0
        } catch (e: Exception) {
            android.util.Log.e("PlaylistRepository", "Error checking watch later status", e)
            false
        }
    }

    suspend fun isVideoInPlaylist(playlistId: String, videoId: String): Boolean {
        return try {
            playlistDao.isVideoInPlaylist(playlistId, videoId) > 0
        } catch (e: Exception) {
            android.util.Log.e("PlaylistRepository", "Error checking playlist status", e)
            false
        }
    }

    // Playlist Management
    suspend fun createPlaylist(playlistId: String, name: String, description: String, isPrivate: Boolean, isMusic: Boolean = false) {
        val entity = PlaylistEntity(
            id = playlistId,
            name = name,
            description = description,
            thumbnailUrl = "",
            isPrivate = isPrivate,
            createdAt = System.currentTimeMillis(),
            isMusic = isMusic,
            isUserCreated = true
        )
        playlistDao.insertPlaylist(entity)
    }

    suspend fun saveExternalVideoPlaylist(id: String, name: String, description: String, thumbnailUrl: String) {
        val entity = PlaylistEntity(
            id = id,
            name = name,
            description = description,
            thumbnailUrl = thumbnailUrl,
            isPrivate = false,
            createdAt = System.currentTimeMillis(),
            isMusic = false,
            isUserCreated = false
        )
        playlistDao.insertPlaylist(entity)
    }

    suspend fun saveExternalVideoPlaylistWithVideos(
        id: String,
        name: String,
        description: String,
        thumbnailUrl: String,
        videos: List<Video>
    ) {
        val normalizedVideos = videos.normalizePlaylistVideos()
        database.withTransaction {
            playlistDao.insertPlaylist(
                PlaylistEntity(
                    id = id,
                    name = name,
                    description = description,
                    thumbnailUrl = thumbnailUrl,
                    isPrivate = false,
                    createdAt = System.currentTimeMillis(),
                    isMusic = false,
                    isUserCreated = false
                )
            )
            normalizedVideos.forEachIndexed { index, video ->
                insertVideoIntoPlaylist(id, video, index.toLong())
            }
            updatePlaylistThumbnailFromFirstVideo(id)
        }
    }

    suspend fun saveExternalMusicPlaylist(id: String, name: String, description: String, thumbnailUrl: String) {
        val entity = PlaylistEntity(
            id = id,
            name = name,
            description = description,
            thumbnailUrl = thumbnailUrl,
            isPrivate = false,
            createdAt = System.currentTimeMillis(),
            isMusic = true,
            isUserCreated = false
        )
        playlistDao.insertPlaylist(entity)
    }

    suspend fun unsaveExternalPlaylist(playlistId: String) {
        val entity = playlistDao.getPlaylist(playlistId)
        if (entity != null && !entity.isUserCreated) {
            playlistDao.deletePlaylist(playlistId)
        }
    }

    suspend fun isExternalPlaylistSaved(playlistId: String): Boolean {
        return playlistDao.isSavedExternalPlaylist(playlistId) > 0
    }

    suspend fun updatePlaylistName(playlistId: String, name: String) {
        playlistDao.updatePlaylistName(playlistId, name)
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addVideoToPlaylist(playlistId: String, video: Video) {
        try {
            android.util.Log.d("PlaylistRepository", "Adding video ${video.id} to playlist $playlistId")
            database.withTransaction {
                insertVideoIntoPlaylist(playlistId, video, -System.currentTimeMillis())
                updatePlaylistThumbnailFromFirstVideo(playlistId, video.thumbnailUrl)
            }
            android.util.Log.d("PlaylistRepository", "Successfully added to playlist $playlistId")
        } catch (e: Exception) {
            android.util.Log.e("PlaylistRepository", "Failed to add to playlist $playlistId", e)
            throw e
        }
    }

    suspend fun addVideosToPlaylist(targetPlaylistId: String, videos: List<Video>) {
        val normalizedVideos = videos.normalizePlaylistVideos()
        if (normalizedVideos.isEmpty()) return

        database.withTransaction {
            // Keep merged items ahead of the existing list while preserving their source order.
            val basePosition = System.currentTimeMillis()
            normalizedVideos.forEachIndexed { index, video ->
                insertVideoIntoPlaylist(
                    playlistId = targetPlaylistId,
                    video = video,
                    position = -(basePosition - index.toLong())
                )
            }
            updatePlaylistThumbnailFromFirstVideo(targetPlaylistId)
        }
    }

    suspend fun replacePlaylist(
        playlistId: String,
        name: String,
        description: String,
        isPrivate: Boolean,
        videos: List<Video>
    ) {
        val normalizedVideos = videos.normalizePlaylistVideos()
        database.withTransaction {
            playlistDao.deletePlaylist(playlistId)
            playlistDao.insertPlaylist(
                PlaylistEntity(
                    id = playlistId,
                    name = name,
                    description = description,
                    thumbnailUrl = "",
                    isPrivate = isPrivate,
                    createdAt = System.currentTimeMillis(),
                    isMusic = false,
                    isUserCreated = true
                )
            )
            normalizedVideos.forEachIndexed { index, video ->
                insertVideoIntoPlaylist(playlistId, video, index.toLong())
            }
            updatePlaylistThumbnailFromFirstVideo(playlistId)
        }
    }

    private suspend fun insertVideoIntoPlaylist(
        playlistId: String,
        video: Video,
        position: Long
    ) {
        updateVideoMetadata(video)
        playlistDao.insertPlaylistVideoCrossRef(
            PlaylistVideoCrossRef(
                playlistId = playlistId,
                videoId = video.id,
                position = position
            )
        )
    }

    private suspend fun updatePlaylistThumbnailFromFirstVideo(
        playlistId: String,
        fallbackThumbnailUrl: String = ""
    ) {
        val thumbnailUrl = playlistDao.getFirstVideoThumbnail(playlistId)
            ?.takeIf { it.isNotBlank() }
            ?: fallbackThumbnailUrl
        playlistDao.updatePlaylistThumbnail(playlistId, thumbnailUrl)
    }

    suspend fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        database.withTransaction {
            playlistDao.removeVideoFromPlaylist(playlistId, videoId)
            updatePlaylistThumbnailFromFirstVideo(playlistId)
        }
    }

    suspend fun reorderVideosInPlaylist(playlistId: String, orderedVideoIds: List<String>) {
        database.withTransaction {
            orderedVideoIds.forEachIndexed { index, videoId ->
                playlistDao.updatePlaylistVideoPosition(
                    playlistId = playlistId,
                    videoId = videoId,
                    position = index.toLong()
                )
            }
            updatePlaylistThumbnailFromFirstVideo(playlistId)
        }
    }

    fun getAllPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getVideoPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    fun getUserCreatedVideoPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getUserCreatedVideoPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    fun getSavedVideoPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getSavedVideoPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    fun getMusicPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getMusicPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    fun getUserCreatedMusicPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getUserCreatedMusicPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    fun getSavedMusicPlaylistsFlow(): Flow<List<PlaylistInfo>> = playlistDao.getSavedMusicPlaylistsWithCount().map { items ->
        items.map { item ->
            PlaylistInfo(
                id = item.playlist.id,
                name = item.playlist.name,
                description = item.playlist.description,
                videoCount = item.videoCount,
                thumbnailUrl = item.playlist.thumbnailUrl,
                isPrivate = item.playlist.isPrivate,
                createdAt = item.playlist.createdAt
            )
        }
    }

    suspend fun getSavedVideoPlaylistVideos(): List<Video> =
        playlistDao.getSavedVideoPlaylistVideos().map { it.toDomain() }

    fun getPlaylistVideosFlow(playlistId: String): Flow<List<Video>> =
        playlistDao.getVideosForPlaylist(playlistId).map { entities ->
            entities.map { it.toDomain() }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /** Like [getPlaylistVideosFlow] but each video carries when it was added to this playlist. */
    fun getPlaylistVideosWithAddedAtFlow(playlistId: String): Flow<List<Video>> =
        playlistDao.getVideosWithMetaForPlaylist(playlistId).map { rows ->
            // addedAt <= 0 means "unknown" (legacy rows reordered before the addedAt column
            // existed) — surface null so the UI falls back instead of showing an epoch date.
            rows.map { it.video.toDomain().copy(addedAtInPlaylist = it.addedAt.takeIf { ts -> ts > 0L }) }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /**
     * Reconciles a saved (not-owned) playlist's local copy with a fresh remote fetch: upserts each
     * remote video's metadata, restores creator order, adds newly-published videos and drops ones
     * the creator removed. Keeps the playlist available offline while showing real, current data.
     */
    suspend fun syncSavedPlaylistVideos(playlistId: String, remoteVideos: List<Video>) {
        val normalizedVideos = remoteVideos.normalizePlaylistVideos()
        if (normalizedVideos.isEmpty()) return
        database.withTransaction {
            val remoteIds = normalizedVideos.mapTo(HashSet()) { it.id }
            val existingIds = playlistDao.getVideosForPlaylist(playlistId).firstOrNull()
                ?.map { it.id }?.toSet() ?: emptySet()

            normalizedVideos.forEachIndexed { index, video ->
                updateVideoMetadata(video)
                playlistDao.insertPlaylistVideoCrossRef(
                    PlaylistVideoCrossRef(
                        playlistId = playlistId,
                        videoId = video.id,
                        position = index.toLong()
                    )
                )
            }
            existingIds.filterNot { it in remoteIds }.forEach { videoId ->
                playlistDao.removeVideoFromPlaylist(playlistId, videoId)
            }
            updatePlaylistThumbnailFromFirstVideo(playlistId)
        }
    }

    suspend fun getPlaylistInfo(playlistId: String): PlaylistInfo? {
        val entity = playlistDao.getPlaylist(playlistId) ?: return null
        return PlaylistInfo(
            id = entity.id,
            name = entity.name,
            description = entity.description,
            videoCount = 0,
            thumbnailUrl = entity.thumbnailUrl,
            isPrivate = entity.isPrivate,
            createdAt = entity.createdAt
        )
    }
}
