package com.vknxworks.tapoctrl

import android.content.Context
import com.vknxworks.tapoctrl.data.AccountVault
import com.vknxworks.tapoctrl.data.DeviceRepository
import com.vknxworks.tapoctrl.data.crypto.DataKeyStore
import com.vknxworks.tapoctrl.data.crypto.KeystoreWrapper
import com.vknxworks.tapoctrl.data.lock.LockReset
import com.vknxworks.tapoctrl.data.lock.LockVault
import com.vknxworks.tapoctrl.data.settings.SettingsRepository
import com.vknxworks.tapoctrl.ui.lock.AppLock
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    /** Background work that outlives a screen. A failure there must never close the app. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, _ -> })

    val settings = SettingsRepository(context, appScope)

    /** The app lock's PIN and fingerprint key (the shared Ctrl series lock). */
    val vault = LockVault(context, "tapoctrl")

    /** Your Tapo account's KLAP hashes, encrypted with a Keystore key. */
    val account = AccountVault(context)

    /** The key that encrypts the saved device list at rest; itself kept by the Android Keystore. */
    private val dataKey = DataKeyStore(context.filesDir, KeystoreWrapper("tapoctrl_data_at_rest"))

    val devices = DeviceRepository(context, appScope, account, dataKey, onNotSaved = {
        android.os.Handler(android.os.Looper.getMainLooper()).post { android.widget.Toast.makeText(context, com.vknxworks.tapoctrl.R.string.not_saved, android.widget.Toast.LENGTH_LONG).show() }
    })

    init {
        AppLock.onLocked = { onLocked() }
    }

    suspend fun enableLock(pin: String) {
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
    }

    /** After the PIN was confirmed. Nothing is sealed with the lock here. Throws, still on, when it can't or the app locked. */
    fun disableLock() = vault.turnOff()

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays: nothing is encrypted with that key. The old lock stays until [pin] is saved, so cut off
     * before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the PIN can't be recovered, so TapoCtrl forgets your account hashes and your device list,
     * resets its settings and turns the lock off. Your devices themselves aren't changed.
     * Started here, finished by the next start of the app ([LockReset]).
     */
    fun forgetEverything() = LockReset.start(appScope, context, vault)

    fun onLocked() {
        vault.close()
        account.dropCache()
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
    }
}

val Context.container: AppContainer
    get() = (applicationContext as TapoCtrlApp).container
