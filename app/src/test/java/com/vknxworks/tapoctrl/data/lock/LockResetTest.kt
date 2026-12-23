package com.vknxworks.tapoctrl.data.lock

import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockResetTest {
    /** What is on disk, and in which order things happened. */
    private class Disk(override var unfinishedReset: String? = null) : ResetNote {
        var locked = true
        val steps = mutableListOf<String>()
        override fun startReset(what: String) { unfinishedReset = what; steps += what }
        override fun cancelReset() { unfinishedReset = null; steps += "cancel" }
        override fun disable() { unfinishedReset = null; locked = false; steps += "unlock" }
    }

    private class Killed : Error()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Test fun `started without a sign-in, only the note is written`() = runBlocking {
        val d = Disk()
        assertTrue(LockReset.begin(d, scope, null))
        assertEquals(listOf(LockReset.ERASE), d.steps)
        assertTrue(d.locked)
    }

    @Test fun `until the server answered, the note says it doesn't know`() = runBlocking {
        val d = Disk()
        assertTrue(LockReset.begin(d, scope, { assertEquals(LockReset.ERASE_NOT_SIGNED_OUT, d.unfinishedReset); true }))
        assertEquals(LockReset.ERASE, d.unfinishedReset)
    }

    @Test fun `a server that refuses, fails or never answers doesn't stop it`() = runBlocking {
        val answers = listOf<suspend () -> Boolean>({ false }, { throw java.io.IOException("offline") }, { CompletableDeferred<Boolean>().await() })
        for (signOut in answers) {
            val d = Disk()
            assertTrue(LockReset.begin(d, scope, signOut, waitMs = 100))
            assertEquals(LockReset.ERASE_NOT_SIGNED_OUT, d.unfinishedReset)
        }
    }

    @Test fun `a note that can't be written leaves everything as it was`() = runBlocking {
        val d = object : ResetNote by Disk() {
            var cancelled = false
            override fun startReset(what: String) = throw java.io.IOException("full")
            override fun cancelReset() { cancelled = true }
        }
        assertFalse(LockReset.begin(d, scope, null))
        assertTrue(d.cancelled)
    }

    @Test fun `the lock goes last`() {
        val d = Disk(LockReset.ERASE_NOT_SIGNED_OUT)
        assertTrue(LockReset.finish(d, { d.steps += "erase"; true }, { d.steps += "say" }))
        assertEquals(listOf("erase", "say", "unlock"), d.steps)
        assertNull(d.unfinishedReset)
    }

    @Test fun `signed out at the server, there is nothing to say`() {
        val d = Disk(LockReset.ERASE)
        assertTrue(LockReset.finish(d, { true }, { d.steps += "say" }))
        assertEquals(listOf("unlock"), d.steps)
    }

    @Test fun `killed while erasing, the note and the lock stay for the next start`() {
        val d = Disk(LockReset.ERASE)
        try {
            LockReset.finish(d, { throw Killed() }, { })
        } catch (_: Killed) {
        }
        assertTrue(d.locked)
        assertEquals(LockReset.ERASE, d.unfinishedReset)
        assertTrue(LockReset.finish(d, { true }, { }))
        assertFalse(d.locked)
    }

    @Test fun `when something can't be deleted the lock stays on`() {
        val d = Disk(LockReset.ERASE)
        assertFalse(LockReset.finish(d, { false }, { }))
        assertTrue(d.locked)
        assertNull(d.unfinishedReset)
    }

    @Test fun `erases everything but the lock's own file and what links point to`() {
        val root = Files.createTempDirectory("reset").toFile()
        val other = Files.createTempDirectory("other").toFile()
        try {
            fun put(path: String) = File(root, path).apply { parentFile!!.mkdirs(); writeText("x") }
            val lock = put("shared_prefs/lock.xml")
            put("shared_prefs/other.xml"); put("files/a/b/c.bin"); put("databases/x.db"); put("lock.xml")
            val outside = File(other, "keep.txt").apply { writeText("x") }
            Files.createSymbolicLink(File(root, "files/link").toPath(), other.toPath())
            Files.createSymbolicLink(File(root, "files/broken").toPath(), File(other, "gone").toPath())
            assertTrue(LockReset.erase(listOf(root, File(other, "missing")), setOf("lib", "shared_prefs/lock.xml")))
            assertEquals(listOf(lock), root.walk().filter { it.isFile }.toList())
            assertEquals(listOf("shared_prefs"), root.list()!!.toList())
            assertTrue(outside.exists())
        } finally {
            root.deleteRecursively(); other.deleteRecursively()
        }
    }
}
