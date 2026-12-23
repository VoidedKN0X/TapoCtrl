package com.vknxworks.tapoctrl.tapo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Leaving the "Add a device" page or the app ends the search. These tests send nothing on the network. */
class DiscoveryStopTest {
    @Test
    fun `a stopped search ends at once`() = runBlocking {
        // No addresses and no broadcast: it only listens, for half a minute.
        val job = launch(Dispatchers.Default) { Discovery.scan(emptyList(), null, Discovery.Timing(100, 100, 10_000)) { } }
        delay(500)
        assertTrue("still searching", job.isActive)
        val t = System.nanoTime()
        job.cancelAndJoin()
        val ms = (System.nanoTime() - t) / 1_000_000
        assertTrue("ended after $ms ms", ms < 2_000)
    }

    @Test
    fun `the page stops the search when the app leaves the screen`() {
        val page = listOf("src/main/java", "app/src/main/java").map { File(it, "com/vknxworks/tapoctrl/ui/devices/AddDeviceScreen.kt") }.first { it.exists() }.readText()
        assertTrue(page.contains(Regex("""LifecycleStartEffect\(Unit\) \{ onStopOrDispose \{ if \(scanning\) stopScan\(\) } }""")))
    }
}
