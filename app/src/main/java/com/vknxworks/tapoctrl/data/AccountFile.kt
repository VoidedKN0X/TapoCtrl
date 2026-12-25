package com.vknxworks.tapoctrl.data

import com.vknxworks.tapoctrl.data.crypto.KeyWrapper
import java.io.File
import java.io.IOException

/**
 * The encrypted account in [dir]: `account.2`, sealed by [wrapper] with a Keystore key of its own every time. Versions
 * up to 0.16.1 kept it in `account.bin` with one key ([Old]) that may live in the phone's separate security chip, where
 * it can stop working after a system update. That file is copied over while it still opens, and only goes at a later
 * start, once the new one has opened by itself: a key made a moment ago may not survive a power cut.
 *
 * What can't be opened is never deleted here; only [write] (you entered the account again) and [clear] replace it.
 * One call at a time.
 */
class AccountFile(private val dir: File, private val wrapper: KeyWrapper, private val old: Old) {
    interface Old {
        /** Throws when it can't. */
        fun open(blob: ByteArray): ByteArray
        fun dropKey()
    }

    private val file = File(dir, "account.2")
    private val oldFile = File(dir, "account.bin")
    private val tmp = File(dir, "account.tmp")
    /** Written in this run: too fresh to rely on alone. */
    private var fresh = false

    val exists: Boolean get() = file.exists() || oldFile.exists()

    /** Null when there is none, or it can't be opened now ([exists] tells which). */
    fun read(): ByteArray? {
        if (file.exists()) runCatching { wrapper.unwrap(file.readBytes()) }.onSuccess {
            if (!fresh && oldFile.exists()) dropOld()
            return it
        }
        if (!oldFile.exists()) return null
        val plain = runCatching { old.open(oldFile.readBytes()) }.getOrNull() ?: return null
        if (!file.exists()) runCatching { put(plain) }
        return plain
    }

    /** Throws when it couldn't be saved; what was there then stays. */
    fun write(plain: ByteArray) {
        val before = runCatching { file.readBytes() }.getOrNull()
        put(plain)
        dropOld()
        before?.let { runCatching { wrapper.drop(it) } }
    }

    /** False when the account is still on the phone; its key stays then too. */
    fun clear(): Boolean {
        val sealed = runCatching { file.readBytes() }.getOrNull()
        // The new one first: while it is there, the older one doesn't count.
        file.delete()
        tmp.delete()
        if (file.exists() || tmp.exists()) return false
        dropOld()
        sealed?.let { runCatching { wrapper.drop(it) } }
        return !oldFile.exists()
    }

    private fun dropOld() {
        oldFile.delete()
        runCatching { old.dropKey() }
    }

    private fun put(plain: ByteArray) {
        val sealed = wrapper.wrap(plain)
        try {
            tmp.outputStream().use {
                it.write(sealed)
                it.fd.sync()
            }
            val back = wrapper.unwrap(tmp.readBytes())
            if (!back.contentEquals(plain)) throw IOException("account check failed")
            back.fill(0)
            if (!tmp.renameTo(file)) throw IOException("can't replace the account")
            fresh = true
        } catch (e: Exception) {
            runCatching { wrapper.drop(sealed) }
            throw e
        } finally {
            tmp.delete()
        }
    }
}
