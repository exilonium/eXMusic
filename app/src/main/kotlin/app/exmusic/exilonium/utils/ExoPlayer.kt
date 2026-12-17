@file:OptIn(UnstableApi::class)

package app.exmusic.exilonium.utils

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import java.io.EOFException
import kotlin.math.pow

class RangeHandlerDataSourceFactory(private val parent: DataSource.Factory) : DataSource.Factory {
    class Source(private val parent: DataSource) : DataSource by parent {
        override fun open(dataSpec: DataSpec) = runCatching {
            parent.open(dataSpec)
        }.getOrElse { e ->
            if (
                e.findCause<EOFException>() != null ||
                e.findCause<InvalidResponseCodeException>()?.responseCode == 416
            ) parent.open(
                dataSpec
                    .buildUpon()
                    // Retry unbounded: drop the range that the server would not serve, but keep
                    // every other header, since the stream is bound to the client that asked for it
                    .setHttpRequestHeaders(
                        dataSpec.httpRequestHeaders.filterNot {
                            it.key.equals("range", ignoreCase = true)
                        }
                    )
                    .setLength(C.LENGTH_UNSET.toLong())
                    .build()
            )
            else throw e
        }

        override fun getResponseHeaders(): Map<String, List<String>> = parent.responseHeaders
    }

    override fun createDataSource() = Source(parent.createDataSource())
}

class CatchingDataSourceFactory(
    private val parent: DataSource.Factory,
    private val onError: ((Throwable) -> Unit)?
) : DataSource.Factory {
    inner class Source(private val parent: DataSource) : DataSource by parent {
        override fun open(dataSpec: DataSpec) = runCatching {
            parent.open(dataSpec)
        }.getOrElse { ex ->
            ex.printStackTrace()

            if (ex is PlaybackException) throw ex
            else throw PlaybackException(
                /* message = */ "Unknown playback error",
                /* cause = */ ex,
                /* errorCode = */ PlaybackException.ERROR_CODE_UNSPECIFIED
            ).also { onError?.invoke(it) }
        }

        override fun getResponseHeaders(): Map<String, List<String>> = parent.responseHeaders
    }

    override fun createDataSource() = Source(parent.createDataSource())
}

fun DataSource.Factory.handleRangeErrors(): DataSource.Factory = RangeHandlerDataSourceFactory(this)
fun DataSource.Factory.handleUnknownErrors(
    onError: ((Throwable) -> Unit)? = null
): DataSource.Factory = CatchingDataSourceFactory(
    parent = this,
    onError = onError
)

class FallbackDataSourceFactory(
    private val upstream: DataSource.Factory,
    private val fallback: DataSource.Factory
) : DataSource.Factory {
    inner class Source(private val parent: DataSource) : DataSource by parent {
        private var active: DataSource? = null

        override fun open(dataSpec: DataSpec): Long {
            active = null
            return runCatching {
                parent.open(dataSpec).also { active = parent }
            }.getOrElse { ex ->
                ex.printStackTrace()

                val fb = fallback.createDataSource()
                runCatching {
                    fb.open(dataSpec).also { active = fb }
                }.getOrElse { fallbackEx ->
                    fallbackEx.printStackTrace()
                    runCatching { fb.close() }.let { }
                    throw ex
                }
            }
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int) =
            (active ?: parent).read(buffer, offset, length)

        override fun getUri() = (active ?: parent).uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            (active ?: parent).responseHeaders

        override fun close() {
            try {
                (active ?: parent).close()
            } finally {
                active = null
            }
        }
    }

    override fun createDataSource() = Source(upstream.createDataSource())
}

fun DataSource.Factory.withFallback(
    fallbackFactory: DataSource.Factory
): DataSource.Factory = FallbackDataSourceFactory(this, fallbackFactory)

fun DataSource.Factory.withFallback(
    context: Context,
    resolver: ResolvingDataSource.Resolver
) = withFallback(ResolvingDataSource.Factory(DefaultDataSource.Factory(context), resolver))

class RetryingDataSourceFactory(
    private val parent: DataSource.Factory,
    private val maxRetries: Int,
    private val printStackTrace: Boolean,
    private val exponential: Boolean,
    private val predicate: (DataSpec, Throwable) -> Boolean
) : DataSource.Factory {
    inner class Source(private val parent: DataSource) : DataSource by parent {
        override fun open(dataSpec: DataSpec): Long {
            var retries = 0
            while (true) {
                if (retries > 0) Log.d(TAG, "Retry $retries of $maxRetries fetching datasource")

                @Suppress("TooGenericExceptionCaught")
                return try {
                    parent.open(dataSpec)
                } catch (ex: Throwable) {
                    if (printStackTrace) Log.e(
                        /* tag = */ TAG,
                        /* msg = */ "Exception caught by retry mechanism",
                        /* tr = */ ex
                    )

                    // Counted as retries rather than attempts: asking for one retry has to leave
                    // room for a second call, or the only thing the policy does is sleep before
                    // rethrowing
                    if (!predicate(dataSpec, ex)) {
                        Log.e(TAG, "Retry policy declined retry, throwing the last exception...")
                        throw ex
                    }
                    if (retries >= maxRetries) {
                        Log.e(TAG, "Max retries $maxRetries exceeded, throwing last exception...")
                        throw ex
                    }

                    runCatching { parent.close() }.let { }
                    val time = if (exponential) 1000L * 2.0.pow(retries).toLong() else 2500L
                    Log.d(TAG, "Retry policy accepted retry, sleeping for $time milliseconds")
                    Thread.sleep(time)
                    retries++
                    continue
                }
            }
        }

        override fun getResponseHeaders(): Map<String, List<String>> = parent.responseHeaders
    }

    override fun createDataSource() = Source(parent.createDataSource())
}

// TODO: fix this mess
inline fun <reified T : Throwable> DataSource.Factory.retryIf(
    maxRetries: Int = 5,
    printStackTrace: Boolean = false,
    exponential: Boolean = true
) = retryIf(maxRetries, printStackTrace, exponential) { ex -> ex.findCause<T>() != null }

private const val TAG = "DataSource.Factory"

fun DataSource.Factory.retryIf(
    maxRetries: Int = 5,
    printStackTrace: Boolean = false,
    exponential: Boolean = true,
    predicate: (Throwable) -> Boolean
): DataSource.Factory = retryIf(maxRetries, printStackTrace, exponential) { _, ex -> predicate(ex) }

/**
 * As [retryIf], but the decision also sees the spec that failed, so a caller can tell which song
 * and which resolved URL the failure belongs to.
 */
fun DataSource.Factory.retryIf(
    maxRetries: Int = 5,
    printStackTrace: Boolean = false,
    exponential: Boolean = true,
    predicate: (DataSpec, Throwable) -> Boolean
): DataSource.Factory = RetryingDataSourceFactory(this, maxRetries, printStackTrace, exponential, predicate)

val Cache.asDataSource: CacheDataSource.Factory get() = CacheDataSource.Factory().setCache(this)

/**
 * Fetches an unbounded stream in fixed-size range requests so CDNs that throttle full-file
 * downloads (like YouTube) serve at full chunked speed while callers see one continuous stream.
 */
class ChunkedDataSourceFactory(
    private val parent: DataSource.Factory,
    private val chunkSize: Long
) : DataSource.Factory {
    override fun createDataSource(): DataSource = ChunkedDataSource(parent.createDataSource())

    private inner class ChunkedDataSource(
        private val upstream: DataSource
    ) : DataSource by upstream {
        private var baseSpec: DataSpec? = null
        private var currentPos = 0L
        private var remaining = C.LENGTH_UNSET.toLong()
        private var totalLength = C.LENGTH_UNSET.toLong()
        private var chunkBytesRead = 0L

        override fun open(dataSpec: DataSpec): Long {
            baseSpec = dataSpec
            currentPos = dataSpec.position
            remaining = dataSpec.length
            totalLength = C.LENGTH_UNSET.toLong()
            chunkBytesRead = 0L

            openNextChunk()

            return when {
                remaining != C.LENGTH_UNSET.toLong() -> remaining
                totalLength != C.LENGTH_UNSET.toLong() -> (totalLength - currentPos).coerceAtLeast(0L)
                else -> C.LENGTH_UNSET.toLong()
            }
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            var n = upstream.read(buffer, offset, length)
            while (n == C.RESULT_END_OF_INPUT) {
                val atKnownEnd = (totalLength != C.LENGTH_UNSET.toLong() && currentPos >= totalLength) ||
                    (remaining != C.LENGTH_UNSET.toLong() && remaining <= 0L)
                if (atKnownEnd || chunkBytesRead == 0L || !advanceChunk()) {
                    return C.RESULT_END_OF_INPUT
                }
                n = upstream.read(buffer, offset, length)
            }
            if (n > 0) {
                currentPos += n
                chunkBytesRead += n
                if (remaining != C.LENGTH_UNSET.toLong()) remaining -= n
            }
            return n
        }

        override fun close() {
            baseSpec = null
            upstream.close()
        }

        private fun openNextChunk() {
            val spec = baseSpec ?: return
            val reqLen = if (remaining == C.LENGTH_UNSET.toLong()) chunkSize else minOf(chunkSize, remaining)
            val chunkSpec = spec.buildUpon().setPosition(currentPos).setLength(reqLen).build()
            upstream.open(chunkSpec)
            chunkBytesRead = 0L
            if (totalLength == C.LENGTH_UNSET.toLong()) {
                val contentRange = upstream.responseHeaders.entries
                    .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                    ?.value?.firstOrNull()
                totalLength = contentRange?.substringAfter('/')?.toLongOrNull() ?: C.LENGTH_UNSET.toLong()
            }
        }

        private fun advanceChunk(): Boolean {
            upstream.close()
            return runCatching {
                openNextChunk()
                true
            }.getOrElse { e ->
                if (e.findCause<InvalidResponseCodeException>()?.responseCode == 416) false
                else throw e
            }
        }
    }
}

private val sharedHttpDataSourceFactory by lazy {
    DefaultHttpDataSource.Factory()
        .setConnectTimeoutMs(16000)
        .setReadTimeoutMs(8000)
        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; rv:91.0) Gecko/20100101 Firefox/91.0")
}

val Context.defaultDataSource
    get() = DefaultDataSource.Factory(this, sharedHttpDataSourceFactory)
