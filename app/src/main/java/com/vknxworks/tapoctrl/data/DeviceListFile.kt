package com.vknxworks.tapoctrl.data

import com.vknxworks.tapoctrl.data.crypto.DataKeyStore
import com.vknxworks.tapoctrl.data.crypto.KeptFile
import com.vknxworks.tapoctrl.data.crypto.SealedFile
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Base64

/** The saved device list: `devices.json` in the app's private storage, encrypted at rest ([KeptFile]). */
internal object DeviceListFile {
    private const val NAME = "devices.json"
    /** Up to 0.16.1 the list was text in a DataStore: this and the Base64 of a [SealedFile], or ordinary JSON. */
    private const val SEALED_TEXT = "TAPOCTRL-REST1:"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun of(dir: File, keys: DataKeyStore) = KeptFile(
        dir, NAME, keys, emptyList(),
        decode = { json.decodeFromString<List<SavedDevice>>(it) },
        encode = { json.encodeToString<List<SavedDevice>>(it) },
        merge = { now, older -> now + older.filter { o -> now.none { it.id == o.id || (o.mac.isNotEmpty() && it.mac.equals(o.mac, true)) } } },
    )

    /**
     * Puts what an earlier version kept in its DataStore in files: the list ([stored]) and one that was set aside
     * ([aside]). The bytes stay as they are, so this needs no key and also works for a list that can't be opened.
     * Nothing is written over. Safe to do again when it was cut off. Throws when it can't be written.
     */
    fun moveIn(dir: File, stored: String?, aside: String?) {
        fun files() = dir.listFiles().orEmpty().filter { it.name.startsWith(NAME) && !it.name.endsWith(".tmp") }
        for ((text, own) in listOf(stored to true, aside to false)) {
            val bytes = text?.let(::bytesOf) ?: continue
            if (files().any { it.readBytes().contentEquals(bytes) }) continue
            var to = File(dir, NAME)
            var time = System.currentTimeMillis()
            // There is a newer list already: this one joins it, as one that was set aside does.
            while (!own && to.name == NAME || to.exists()) to = File(dir, "$NAME.unreadable-${time++}")
            SealedFile.writeAtomic(to, File(dir, "$NAME.move.tmp"), bytes)
        }
    }

    private fun bytesOf(text: String): ByteArray =
        (if (text.startsWith(SEALED_TEXT)) runCatching { Base64.getDecoder().decode(text.removePrefix(SEALED_TEXT)) }.getOrNull() else null) ?: text.toByteArray(Charsets.UTF_8)
}
