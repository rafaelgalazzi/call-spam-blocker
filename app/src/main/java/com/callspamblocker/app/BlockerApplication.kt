package com.callspamblocker.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import com.callspamblocker.app.data.HistoryStore
import com.callspamblocker.app.data.ProtectionSettings
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.CopyOnWriteArraySet

class BlockerApplication : Application() {
    // Lazy initialization keeps cold service starts small; neither opens storage on main.
    val settings by lazy { ProtectionSettings(this) }
    val history by lazy { HistoryStore(this) }
    val storageExecutor by lazy { idleExecutor("blocker-storage") }
    val screeningExecutor by lazy { idleExecutor("blocker-screening") }
    val historyListeners = CopyOnWriteArraySet<() -> Unit>()

    fun historyChanged() {
        Handler(Looper.getMainLooper()).post { historyListeners.forEach { it() } }
    }

    private fun idleExecutor(name: String) = ThreadPoolExecutor(
        1, 1, 10, TimeUnit.SECONDS, LinkedBlockingQueue(),
        { task -> Thread(task, name) }
    ).apply { allowCoreThreadTimeOut(true) }
}
