package app.exmusic.providers.utils

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import java.util.concurrent.TimeUnit

private const val MAX_REQUESTS_PER_HOST = 16
private const val IDLE_CONNECTIONS = 16
private const val KEEP_ALIVE_MINUTES = 5L
private const val DEFAULT_TIMEOUT_MS = 15_000L

val SharedJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

val LenientJson = Json {
    isLenient = true
    ignoreUnknownKeys = true
}

val sharedHttpClient: HttpClient by lazy {
    HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = DEFAULT_TIMEOUT_MS
            connectTimeoutMillis = DEFAULT_TIMEOUT_MS
            socketTimeoutMillis = DEFAULT_TIMEOUT_MS
        }

        install(ContentEncoding) {
            gzip()
            deflate()
        }

        engine {
            config {
                retryOnConnectionFailure(true)
                dispatcher(Dispatcher().apply { maxRequestsPerHost = MAX_REQUESTS_PER_HOST })
                connectionPool(ConnectionPool(IDLE_CONNECTIONS, KEEP_ALIVE_MINUTES, TimeUnit.MINUTES))
            }
        }
    }
}
