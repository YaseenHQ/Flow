package io.github.aedev.flow.ui.screens.playlists

import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.data.model.normalizePlaylistVideos
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistLazyKeysTest {
    @Test
    fun duplicateVideoIdsStillProduceUniqueKeys() {
        val keys = listOf("xwBnkBN9VI8", "other", "xwBnkBN9VI8")
            .mapIndexed { index, id -> "$id#$index" }

        assertEquals(listOf("xwBnkBN9VI8#0", "other#1", "xwBnkBN9VI8#2"), keys)
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun duplicatePlaylistRowsAreCollapsedBeforeRendering() {
        val videos = listOf(video("xwBnkBN9VI8"), video("xwBnkBN9VI8"), video("other"), video(""))

        assertEquals(
            listOf("xwBnkBN9VI8", "other"),
            videos.normalizePlaylistVideos().map { it.id }
        )
    }

    @Test
    fun everyPlaylistSortModeProducesTheExpectedOrder() {
        val videos = listOf(
            video(id = "old", viewCount = 10, timestamp = 1L),
            video(id = "popular", viewCount = 30, timestamp = 3L),
            video(id = "middle", viewCount = 20, timestamp = 2L)
        )

        assertEquals(listOf("old", "popular", "middle"), videos.sortedForPlaylist(PlaylistSortOrder.MANUAL).map { it.id })
        assertEquals(listOf("old", "popular", "middle"), videos.sortedForPlaylist(PlaylistSortOrder.DATE_ADDED_NEWEST).map { it.id })
        assertEquals(listOf("middle", "popular", "old"), videos.sortedForPlaylist(PlaylistSortOrder.DATE_ADDED_OLDEST).map { it.id })
        assertEquals(listOf("popular", "middle", "old"), videos.sortedForPlaylist(PlaylistSortOrder.MOST_POPULAR).map { it.id })
        assertEquals(listOf("popular", "middle", "old"), videos.sortedForPlaylist(PlaylistSortOrder.DATE_PUBLISHED_NEWEST, now = 10L).map { it.id })
        assertEquals(listOf("old", "middle", "popular"), videos.sortedForPlaylist(PlaylistSortOrder.DATE_PUBLISHED_OLDEST, now = 10L).map { it.id })
    }

    private fun video(id: String, viewCount: Long = 0L, timestamp: Long = 0L) = Video(
        id = id,
        title = "",
        channelName = "",
        channelId = "",
        thumbnailUrl = "",
        duration = 0,
        viewCount = viewCount,
        uploadDate = "",
        timestamp = timestamp
    )
}
