package com.vknxworks.tapoctrl.net

import android.content.Context
import java.io.File
import java.net.InetAddress

/**
 * Debug builds only (release builds get the inert copy in src/release): lets a phone test reach simulated
 * devices (TapoCtrl-Linux's tools/mock-tapo) on a computer through `adb reverse`, the way the Linux app's
 * TAPOCTRL_TEST_LOOPBACK does. Off unless the file `test-loopback` exists in the app's files folder
 * (`adb shell run-as com.vknxworks.tapoctrl.debug touch files/test-loopback`). Then 127.0.0.N counts as a
 * local address, and its port 80 is reached at 127.0.0.1:(18000 + N) and its port 443 at 127.0.0.1:(18400 + N) and its stream port 8800 at 127.0.0.1:(18800 + N).
 */
object TestLoopback {
    @Volatile private var enabled = false

    fun init(context: Context) {
        enabled = File(context.filesDir, "test-loopback").exists()
    }

    fun allows(a: InetAddress): Boolean = enabled && a.address.size == 4 && a.address[0] == 127.toByte()

    /** Host and port to connect to for [port] on [a]. */
    fun target(a: InetAddress, port: Int): Pair<String, Int> {
        if (!allows(a)) return LanAddress.text(a) to port
        val n = a.address[3].toInt() and 0xFF
        return "127.0.0.1" to (when (port) { 443 -> 18400; 8800 -> 18800; else -> 18000 }) + n
    }
}
