package com.vknxworks.tapoctrl.data

import android.content.Context
import com.vknxworks.tapoctrl.data.crypto.KeystoreWrapper
import com.vknxworks.tapoctrl.tapo.AccountParts
import com.vknxworks.tapoctrl.tapo.AuthHash
import com.vknxworks.tapoctrl.tapo.CameraSecret
import com.vknxworks.tapoctrl.tapo.KlapCrypto
import com.vknxworks.tapoctrl.tapo.KlapVersion
import com.vknxworks.tapoctrl.tapo.LegacySecret
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Your Tapo account, as the devices need it. Only values derived from email and password are stored:
 * - the two KLAP hashes (v2: SHA256(SHA1(email)+SHA1(password)), v1: MD5(MD5(email)+MD5(password)));
 * - for cameras: MD5(password) and SHA256(password);
 * - for older plug and bulb firmware (securePassthrough): SHA1(email) and SHA1(password);
 * - the password itself only if you turned on "Keep the password for older firmware" (login version 1 of that
 *   protocol sends the password itself and can't work without it).
 * The email is never stored. Everything is encrypted with an AES-256-GCM key that lives in the phone's Android
 * Keystore and can't be taken out of it ([AccountFile]); the decrypted values are dropped from memory when the app lock locks.
 */
class AccountVault(context: Context) {
    private val file = AccountFile(context.noBackupFilesDir, KeystoreWrapper(ALIAS), OldKey)
    private var cache: Stored? = null

    private class Stored(val klap: List<AuthHash>, val camera: CameraSecret?, val legacy: LegacySecret?)

    private val _saved = MutableStateFlow(file.exists)
    val saved: StateFlow<Boolean> = _saved

    private val _unreadable = MutableStateFlow(false)
    /** There is a saved account and it couldn't be opened the last time; every use tries again. */
    val unreadable: StateFlow<Boolean> = _unreadable

    private val _keepsPassword = MutableStateFlow(false)
    /** Whether the saved account includes the password itself (only after [load] or [save]). */
    val keepsPassword: StateFlow<Boolean> = _keepsPassword

    private val _complete = MutableStateFlow(true)
    /** False for an account saved before 0.6: it has only the KLAP hashes, so cameras and older firmware need it entered again. */
    val complete: StateFlow<Boolean> = _complete

    /** Derives and saves the values; the password is only in memory for this call (unless [keepPassword]). */
    @Synchronized
    fun save(email: String, password: String, keepPassword: Boolean): Boolean = try {
        val e = email.trim()
        val hashes = KlapCrypto.authHashes(e, password)
        val camera = CameraSecret.of(password)
        val legacy = LegacySecret.of(e, password, keepPassword)
        val pw = legacy.password?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
        val plain = hashes.first { it.version == KlapVersion.V2 }.hash + hashes.first { it.version == KlapVersion.V1 }.hash +
            camera.md5 + camera.sha256 + legacy.emailSha1 + legacy.passwordSha1 +
            byteArrayOf((pw.size ushr 8).toByte(), pw.size.toByte()) + pw
        try {
            file.write(plain)
        } finally {
            plain.fill(0)
            pw.fill(0)
        }
        cache = Stored(hashes, camera, legacy)
        _saved.value = true
        _unreadable.value = false
        _keepsPassword.value = keepPassword
        _complete.value = true
        true
    } catch (e: Exception) {
        false
    }

    @Synchronized
    private fun load(): Stored? {
        cache?.let { return it }
        if (!file.exists) return null
        return open().also { _unreadable.value = it == null }
    }

    private fun open(): Stored? =
        try {
            val plain = file.read() ?: throw GeneralSecurityException("Can't open it now")
            val klap = listOf(AuthHash(KlapVersion.V2, plain.copyOfRange(0, 32)), AuthHash(KlapVersion.V1, plain.copyOfRange(32, 48)))
            var camera: CameraSecret? = null
            var legacy: LegacySecret? = null
            // Before 0.6 there were only the two KLAP hashes.
            if (plain.size >= 48 + 16 + 32 + 20 + 20 + 2) {
                var at = 48
                fun take(n: Int) = plain.copyOfRange(at, at + n).also { at += n }
                camera = CameraSecret(take(16), take(32))
                val emailSha1 = take(20)
                val pwSha1 = take(20)
                val len = ((plain[at].toInt() and 0xFF) shl 8) or (plain[at + 1].toInt() and 0xFF)
                at += 2
                val pw = if (len > 0 && at + len <= plain.size) String(plain, at, len, Charsets.UTF_8) else null
                legacy = LegacySecret(emailSha1, pwSha1, pw)
            }
            plain.fill(0)
            Stored(klap, camera, legacy).also {
                cache = it
                _keepsPassword.value = legacy?.password != null
                _complete.value = camera != null
            }
        } catch (e: Exception) {
            null
        }

    /** The saved KLAP hashes, v2 first; empty when none are saved or they can't be read. */
    fun hashes(): List<AuthHash> = load()?.klap ?: emptyList()

    /** What cameras and older firmware need; [AccountParts.saved] false when no account is saved. */
    fun parts(): AccountParts {
        val s = load()
        return AccountParts(saved = s != null, legacy = s?.legacy, camera = s?.camera)
    }

    /** Reads the saved account once (off the main thread), so [keepsPassword] and [complete] are known. */
    fun refreshFlags() {
        load()
    }

    /** Forgets the account: deletes the file and its Keystore key. False when it is still on the phone: nothing changes then. */
    @Synchronized
    fun clear(): Boolean {
        if (!file.clear()) return false
        cache = null
        _keepsPassword.value = false
        _complete.value = true
        _unreadable.value = false
        _saved.value = false
        return true
    }

    /** Drops the decrypted hashes from memory (when the app lock locks). */
    @Synchronized
    fun dropCache() {
        cache = null
    }

    private companion object {
        const val ALIAS = "tapoctrl_account"
    }

    /** How versions up to 0.16.1 encrypted it: a version, the IV (12) and the rest, with the key [ALIAS]. */
    private object OldKey : AccountFile.Old {
        override fun open(blob: ByteArray): ByteArray {
            if (blob.size < 1 + 12 + 48 + 16 || blob[0] !in 1..2) throw GeneralSecurityException("not an account")
            val key = store().getKey(ALIAS, null) as? SecretKey ?: throw GeneralSecurityException("the key is gone")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, blob, 1, 12))
            return cipher.doFinal(blob, 13, blob.size - 13)
        }

        override fun dropKey() = store().deleteEntry(ALIAS)

        private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    }
}
