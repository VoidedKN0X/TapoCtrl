package com.vknxworks.tapoctrl.data.lock

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vknxworks.tapoctrl.R
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Where a reset is written down while it runs; [LockVault] on the phone, a pretend one in the tests. */
interface ResetNote {
    /** What the reset that started and didn't finish was doing, or null. */
    val unfinishedReset: String?
    /** On disk when this returns; throws when it couldn't be written. */
    fun startReset(what: String)
    /** The reset didn't work out: the lock stays on. */
    fun cancelReset()
    /** Lock and note go in one write. */
    fun disable()
}

/**
 * "Forgot PIN?" from start to end. It is written down before anything goes. Then the app starts again, and before
 * that start loads or shows anything it erases what the app keeps and takes the lock off last ([finish]). So an app
 * that is killed at any point leaves its lock on, and the next start does the job: there is only this one way.
 */
object LockReset {
    /** Erase everything the app keeps. */
    const val ERASE = "erase"
    /** The same, and the server wasn't told that this phone signed out: the app says so afterwards. */
    const val ERASE_NOT_SIGNED_OUT = "erase_not_signed_out"

    private const val SIGN_OUT_MS = 8_000L
    private const val NOTICE_PREFS = "reset_notice"
    private const val NOTICE = "not_signed_out"

    /** This start finished a reset. */
    var finished = false
        private set
    private var failed = false

    /** The server may still list this phone as signed in: shown until the message is closed. */
    var notice by mutableStateOf(false)
        private set

    /**
     * Confirmed: writes it down, tells the server with [signOut] (true when it knows, waited for at most 8 s; null
     * when there is no sign-in) and starts the app again. Runs in [scope], so closing the screen doesn't stop it.
     */
    fun start(scope: CoroutineScope, context: Context, note: ResetNote, signOut: (suspend () -> Boolean)? = null) {
        scope.launch {
            if (begin(note, scope, signOut)) restart(context)
            else withContext(Dispatchers.Main) { tellFailed(context) }
        }
    }

    internal suspend fun begin(note: ResetNote, scope: CoroutineScope, signOut: (suspend () -> Boolean)?, waitMs: Long = SIGN_OUT_MS): Boolean = try {
        note.startReset(if (signOut == null) ERASE else ERASE_NOT_SIGNED_OUT)
        if (signOut != null) {
            // Not a child of this wait: a request that can't be cancelled doesn't hold the reset up.
            val told = scope.async { runCatching { signOut() }.getOrDefault(false) }
            if (withTimeoutOrNull(waitMs) { told.await() } == true) note.startReset(ERASE)
        }
        true
    } catch (e: Exception) {
        note.cancelReset()
        false
    }

    /** Ends this process and opens the app again; nothing that was in memory can write itself back. */
    private fun restart(context: Context) {
        runCatching {
            val main = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
            if (main != null) context.startActivity(Intent.makeRestartActivityTask(main))
        }
        Runtime.getRuntime().exit(0)
    }

    /** First thing in every start (from the application's `attachBaseContext`): finishes a reset that was started. */
    fun finish(context: Context) {
        val notices = context.getSharedPreferences(NOTICE_PREFS, Context.MODE_PRIVATE)
        if (context.getSharedPreferences(LockVault.PREFS, Context.MODE_PRIVATE).contains(LockVault.K_RESET)) {
            finished = finish(
                LockVault(context, LockVault.ALIAS),
                erase = {
                    val outside = runCatching { (context.getExternalFilesDirs(null) + context.externalCacheDirs).filterNotNull() }.getOrDefault(emptyList())
                    erase(listOf(context.dataDir) + outside, keep = setOf("lib", "shared_prefs/${LockVault.PREFS}.xml"))
                },
                notSignedOut = { notices.edit().putBoolean(NOTICE, true).commit() },
            )
            failed = !finished
        }
        notice = notices.getBoolean(NOTICE, false)
    }

    /** The order of it: erase, remember what has to be said, and the lock and the note last. False: the lock is still on. */
    internal fun finish(note: ResetNote, erase: () -> Boolean, notSignedOut: () -> Unit): Boolean = try {
        val what = note.unfinishedReset
        if (!erase()) error("not erased")
        if (what == ERASE_NOT_SIGNED_OUT) notSignedOut()
        note.disable()
        true
    } catch (e: Exception) {
        note.cancelReset()
        false
    }

    /** Deletes everything in [roots] except [keep] (paths inside a root). True when nothing else is left. */
    internal fun erase(roots: List<File>, keep: Set<String>): Boolean = roots.all { root ->
        val kept = keep.map { File(root, it) }
        fun clear(dir: File): Boolean = dir.listFiles().orEmpty().map { f ->
            when {
                f in kept -> true
                // A link goes, never what it points to.
                f.isDirectory && !Files.isSymbolicLink(f.toPath()) ->
                    clear(f) && (kept.any { it.startsWith(f) } || f.delete() || !f.exists())
                else -> f.delete() || !Files.exists(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
            }
        }.all { it }
        clear(root)
    }

    /** The app is up: says so when something couldn't be deleted. */
    fun tellIfFailed(context: Context) {
        if (failed) tellFailed(context)
        failed = false
    }

    private fun tellFailed(context: Context) = Toast.makeText(context, R.string.lock_erase_failed, Toast.LENGTH_LONG).show()

    fun closeNotice(context: Context) {
        notice = false
        context.getSharedPreferences(NOTICE_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
