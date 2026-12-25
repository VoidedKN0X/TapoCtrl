package com.vknxworks.tapoctrl.data

import com.vknxworks.tapoctrl.data.crypto.KeyWrapper
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The account moves to a new key while the old one works, and can always be entered again. */
class AccountFileTest {
    private lateinit var dir: File
    private val account = byteArrayOf(1, 2, 3)

    /** Every wrap has a key of its own, as on the phone. */
    private val phone = object : KeyWrapper {
        var next = 0
        val keys = mutableSetOf<Int>()
        var works = true
        override fun wrap(plain: ByteArray): ByteArray { check(works); keys += ++next; return byteArrayOf(next.toByte()) + plain.reversedArray() }
        override fun unwrap(wrapped: ByteArray): ByteArray { check(works && wrapped[0].toInt() in keys); return wrapped.drop(1).reversed().toByteArray() }
        override fun drop(wrapped: ByteArray) { keys -= wrapped[0].toInt() }
    }
    private val old = object : AccountFile.Old {
        var works = true
        var there = true
        override fun open(blob: ByteArray): ByteArray { check(works && there); return blob }
        override fun dropKey() { there = false }
    }

    @Before fun setUp() { dir = Files.createTempDirectory("account").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }
    private fun start() = AccountFile(dir, phone, old)
    private fun files() = dir.list()!!.toSet()

    @Test fun anOldAccountMovesOverAndItsFileGoesAtALaterStart() {
        File(dir, "account.bin").writeBytes(account)
        start().apply { assertArrayEquals(account, read()); assertArrayEquals(account, read()) }
        assertEquals(setOf("account.bin", "account.2"), files())
        assertTrue(old.there)
        assertArrayEquals(account, start().read())
        assertEquals(setOf("account.2"), files())
        assertFalse(old.there)
        assertArrayEquals(account, start().read())
    }

    @Test fun aNewKeyThatDidNotSurviveLeavesTheOldOne() {
        File(dir, "account.bin").writeBytes(account)
        start().read()
        phone.keys.clear()
        assertArrayEquals(account, start().read())
        assertEquals(setOf("account.bin", "account.2"), files())
    }

    @Test fun aLostKeyDeletesNothingAndTheAccountCanBeEnteredAgain() {
        File(dir, "account.bin").writeBytes(account)
        old.works = false
        val file = start()
        assertNull(file.read())
        assertTrue(file.exists)
        assertEquals(setOf("account.bin"), files())
        file.write(byteArrayOf(9))
        assertArrayEquals(byteArrayOf(9), start().read())
        assertEquals(setOf("account.2"), files())
    }

    @Test fun aSaveThatFailsLeavesWhatWasThere() {
        start().write(account)
        phone.works = false
        assertTrue(runCatching { start().write(byteArrayOf(9)) }.isFailure)
        assertNull(start().read())
        phone.works = true
        assertArrayEquals(account, start().read())
        start().write(byteArrayOf(9))
        assertEquals("one key left", 1, phone.keys.size)
    }

    @Test fun forgettingTakesEverything() {
        File(dir, "account.bin").writeBytes(account)
        val file = start()
        file.read()
        file.clear()
        assertFalse(file.exists)
        assertEquals(emptySet<String>(), files())
        assertTrue(phone.keys.isEmpty() && !old.there)
    }

    /** Still on the phone: it isn't forgotten, and its key isn't thrown away either. */
    @Test fun anAccountThatCantBeDeletedStaysWithItsKey() {
        start().write(account)
        dir.setWritable(false)
        try {
            assertTrue("this folder can still be written to", runCatching { File(dir, "try").writeText("x") }.isFailure)
            assertFalse(start().clear())
        } finally {
            dir.setWritable(true)
        }
        assertArrayEquals(account, start().read())
        assertTrue(start().clear())
        assertNull(start().read())
    }
}
