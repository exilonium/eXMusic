package app.exmusic.providers.utils

import kotlinx.coroutines.CancellationException

inline fun <T> runCatchingCancellable(block: () -> T): Result<T>? =
    runCatching(block).also {
        val ex = it.exceptionOrNull()
        if (ex is CancellationException) throw ex
    }
