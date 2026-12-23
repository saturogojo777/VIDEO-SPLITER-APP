package com.saturogojo.videosplitter.engine

import java.util.concurrent.atomic.AtomicBoolean

/** Cooperative cancellation shared by the UI, Fast copy loop and Transformer bridge. */
class ExportCancellationToken {
    private val cancelled = AtomicBoolean(false)
    @Volatile
    private var cancelAction: (() -> Unit)? = null

    val isCancelled: Boolean
        get() = cancelled.get()

    fun cancel() {
        cancelled.set(true)
        cancelAction?.invoke()
    }

    fun setCancelAction(action: (() -> Unit)?) {
        cancelAction = action
        if (cancelled.get()) action?.invoke()
    }

    fun throwIfCancelled() {
        if (cancelled.get()) throw ExportCancelledException()
    }
}
