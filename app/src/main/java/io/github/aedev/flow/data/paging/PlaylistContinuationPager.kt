package io.github.aedev.flow.data.paging

import kotlinx.coroutines.CancellationException

internal data class PlaylistContinuationPage<T, C>(
    val items: List<T>,
    val continuation: C?
)

/**
 * Collects a playlist's continuation pages without discarding the pages already received when a
 * later request fails. The token guards also make malformed/replayed continuation responses safe.
 */
internal suspend fun <T, C> collectPlaylistPages(
    initialItems: List<T>,
    initialContinuation: C?,
    maxPages: Int,
    fetchPage: suspend (C) -> PlaylistContinuationPage<T, C>?,
    onPageError: (Exception) -> Unit = {}
): List<T> {
    require(maxPages >= 0) { "maxPages must not be negative" }

    val collected = ArrayList<T>(initialItems.size)
    collected += initialItems

    val seenContinuations = HashSet<C>()
    var continuation = initialContinuation
    var pageCount = 0

    while (continuation != null && pageCount < maxPages && seenContinuations.add(continuation)) {
        val page = try {
            fetchPage(continuation)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            onPageError(error)
            null
        } ?: break

        collected += page.items
        val nextContinuation = page.continuation
        if (nextContinuation == continuation) break

        continuation = nextContinuation
        pageCount++
    }

    return collected
}
