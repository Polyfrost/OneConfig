package org.polyfrost.oneconfig.internal.ui.search

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger

private const val LONGER_THAN_DEBOUNCE_MS = 500L
private const val TIMEOUT_MS = 10_000L

class SearchCorpusPauseTest {
    private val builds = AtomicInteger()
    private val source = SearchDocumentSource {
        val id = "pausetest::${builds.incrementAndGet()}"
        listOf(SearchDocument(id, setOf(SearchScope.Mods), SearchMetadata(title = "Pausetest"), id))
    }

    @BeforeEach
    fun buildOnceThenPause() {
        SearchCorpus.init()
        SearchCorpus.registerSource(source)
        awaitBuild(1)
        SearchCorpus.pauseRebuilds()
    }

    @AfterEach
    fun cleanUp() {
        SearchCorpus.unregisterSource(source)
        SearchCorpus.resumeRebuilds()
    }

    @Test
    fun changesWhilePausedShareOneRebuildOnResume() {
        repeat(3) { invalidateAndSettle() }
        assertEquals(1, builds.get())

        SearchCorpus.resumeRebuilds()
        awaitBuild(2)
        Thread.sleep(LONGER_THAN_DEBOUNCE_MS)
        assertEquals(2, builds.get())

        SearchCorpus.invalidate(source)
        awaitBuild(3)
    }

    @Test
    fun searchingWhilePausedFindsWhatIsIndexedAndCatchesUp() {
        invalidateAndSettle()
        assertEquals(1, builds.get())

        val hits = SearchCorpus.search("pausetest", setOf(SearchScope.Mods))
        assertEquals(listOf("pausetest::1"), hits.map { it.id })
        awaitBuild(2)
    }

    private fun invalidateAndSettle() {
        SearchCorpus.invalidate(source)
        Thread.sleep(LONGER_THAN_DEBOUNCE_MS)
    }

    private fun awaitBuild(number: Int) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while ("pausetest::$number" !in SearchCorpus.corpus && System.currentTimeMillis() < deadline) Thread.sleep(10)
        assertTrue("pausetest::$number" in SearchCorpus.corpus, "build $number never finished")
    }
}
