package com.vknxworks.tapoctrl.data

import com.vknxworks.tapoctrl.data.crypto.DataKeyStore
import com.vknxworks.tapoctrl.data.crypto.KeyWrapper
import com.vknxworks.tapoctrl.data.crypto.SealedFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Base64

/** The device list moves out of the DataStore as it is: also when it can't be opened, and never over a newer one. */
class DeviceListFileTest {
    @get:Rule val folder = TemporaryFolder()
    private val dir get() = folder.root
    private val file get() = File(dir, "devices.json")

    private var dead = false
    private val phone = object : KeyWrapper {
        override fun wrap(plain: ByteArray) = plain.reversedArray()
        override fun unwrap(wrapped: ByteArray) = if (dead) error("dead") else wrapped.reversedArray()
    }

    private fun load() = DeviceListFile.of(dir, DataKeyStore(dir, phone)).load()
    private fun list(vararg ids: String) = ids.joinToString(",", "[", "]") { """{"id":"$it","ip":"192.168.0.10","mac":"M$it"}""" }
    private fun sealedBytes(vararg ids: String) = SealedFile.seal(DataKeyStore(dir, phone).get(create = true)!!, list(*ids).toByteArray())
    private fun text(bytes: ByteArray) = "TAPOCTRL-REST1:" + Base64.getEncoder().encodeToString(bytes)

    @Test fun aSealedListMovesAsItIsAlsoWithoutItsKey() {
        val bytes = sealedBytes("a", "b")
        dead = true
        DeviceListFile.moveIn(dir, text(bytes), null)
        assertArrayEquals(bytes, file.readBytes())
        assertNull(load())
        dead = false
        assertEquals(listOf("a", "b"), load()!!.map { it.id })
    }

    @Test fun anOrdinaryListIsSealedAfterwards() {
        DeviceListFile.moveIn(dir, list("a"), null)
        assertEquals(listOf("a"), load()!!.map { it.id })
        assertTrue(SealedFile.isSealed(file))
    }

    @Test fun aListThatWasSetAsideJoins() {
        DeviceListFile.moveIn(dir, text(sealedBytes("b")), text(sealedBytes("a", "b")))
        assertEquals(listOf("b", "a"), load()!!.map { it.id })
    }

    @Test fun onlyOneSetAsideNeverTakesThePlaceOfTheList() {
        dead = false
        val bytes = sealedBytes("a")
        DeviceListFile.moveIn(dir, null, text(bytes))
        assertTrue(!file.exists())
        assertEquals(1, dir.list()!!.count { it.startsWith("devices.json.unreadable-") })
        assertEquals(listOf("a"), load()!!.map { it.id })
    }

    @Test fun cutOffAndDoneAgainNothingIsDoubledOrOverwritten() {
        val stored = text(sealedBytes("a")); val aside = text(sealedBytes("b"))
        DeviceListFile.moveIn(dir, stored, aside)
        val names = dir.list()!!.sorted()
        DeviceListFile.moveIn(dir, stored, aside)
        assertEquals(names, dir.list()!!.sorted())
        // A newer list is there already.
        DeviceListFile.of(dir, DataKeyStore(dir, phone)).save(listOf(SavedDevice(id = "new", ip = "192.168.0.11")))
        DeviceListFile.moveIn(dir, stored, null)
        assertEquals(setOf("new", "a", "b"), load()!!.map { it.id }.toSet())
    }

    @Test fun damagedTextIsKept() {
        DeviceListFile.moveIn(dir, "TAPOCTRL-REST1:not base64 !", null)
        assertNull(load())
        assertEquals("TAPOCTRL-REST1:not base64 !", file.readText())
    }
}
