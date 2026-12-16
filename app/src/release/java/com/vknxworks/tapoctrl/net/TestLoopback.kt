package com.vknxworks.tapoctrl.net

import android.content.Context
import java.net.InetAddress

/** Release builds: no test addresses (see the debug copy, which QA uses with simulated devices). */
object TestLoopback {
    @Suppress("UNUSED_PARAMETER")
    fun init(context: Context) = Unit

    @Suppress("UNUSED_PARAMETER")
    fun allows(a: InetAddress): Boolean = false

    fun target(a: InetAddress, port: Int): Pair<String, Int> = LanAddress.text(a) to port
}
