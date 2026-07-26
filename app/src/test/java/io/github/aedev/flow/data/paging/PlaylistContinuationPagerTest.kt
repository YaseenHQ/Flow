package io.github.aedev.flow.data.paging

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistContinuationPagerTest {
    @Test
    fun `collector continues past the initial 99 items`() = runBlocking {
        val firstPage = (1..99).toList()

        val result = collectPlaylistPages(
            initialItems = firstPage,
            initialContinuation = "page-2",
            maxPages = 10,
            fetchPage = { token ->
                when (token) {
                    "page-2" -> PlaylistContinuationPage((100..199).toList(), "page-3")
                    "page-3" -> PlaylistContinuationPage((200..299).toList(), null)
                    else -> error("unexpected continuation: $token")
                }
            }
        )

        assertEquals((1..299).toList(), result)
    }

    @Test
    fun `collector keeps partial results when a continuation request fails`() = runBlocking {
        val result = collectPlaylistPages(
            initialItems = (1..99).toList(),
            initialContinuation = "page-2",
            maxPages = 10,
            fetchPage = { token ->
                if (token == "page-2") {
                    PlaylistContinuationPage((100..199).toList(), "page-3")
                } else {
                    error("continuation unavailable")
                }
            }
        )

        assertEquals((1..199).toList(), result)
    }

    @Test
    fun `collector stops on repeated continuation and page limit`() = runBlocking {
        val repeatedTokenResult = collectPlaylistPages(
            initialItems = listOf(1),
            initialContinuation = "same",
            maxPages = 10,
            fetchPage = { PlaylistContinuationPage(listOf(2), "same") }
        )
        val boundedResult = collectPlaylistPages(
            initialItems = listOf(1),
            initialContinuation = "page-2",
            maxPages = 1,
            fetchPage = { token ->
                PlaylistContinuationPage(
                    items = listOf(if (token == "page-2") 2 else 3),
                    continuation = "page-3"
                )
            }
        )

        assertEquals(listOf(1, 2), repeatedTokenResult)
        assertEquals(listOf(1, 2), boundedResult)
    }
}
