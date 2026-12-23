package com.vknxworks.tapoctrl

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.vknxworks.tapoctrl.ui.lock.AppLock

class TapoCtrlApp : Application() {
    lateinit var container: AppContainer
        private set

    /** "Forgot PIN?" is finished here, before Android starts anything else of the app. */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        com.vknxworks.tapoctrl.data.lock.LockReset.finish(this)
    }

    override fun onCreate() {
        super.onCreate()
        com.vknxworks.tapoctrl.net.TestLoopback.init(this)
        container = AppContainer(this)
        com.vknxworks.tapoctrl.data.lock.LockReset.tellIfFailed(this)
        // The app lock: locks after the chosen time away ("Lock again").
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                AppLock.onForeground(container.vault.enabled, container.settings.settings.value.lockTimeout.millis)
            }

            override fun onStop(owner: LifecycleOwner) {
                AppLock.onBackground(container.vault.enabled, container.settings.settings.value.lockTimeout.millis)
            }
        })
    }
}
