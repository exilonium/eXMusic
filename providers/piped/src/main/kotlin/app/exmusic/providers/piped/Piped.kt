package app.exmusic.providers.piped

import app.exmusic.providers.piped.models.CreatedPlaylist
import app.exmusic.providers.piped.models.Instance
import app.exmusic.providers.piped.models.Playlist
import app.exmusic.providers.piped.models.PlaylistPreview
import app.exmusic.providers.piped.models.Session
import app.exmusic.providers.piped.models.authenticatedWith
import app.exmusic.providers.utils.LenientJson
import app.exmusic.providers.utils.runCatchingCancellable
import app.exmusic.providers.utils.sharedHttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import java.util.UUID

operator fun Url.div(path: String) = URLBuilder(this).apply { appendPathSegments(path) }.build()

object Piped {
    @Serializable
    private data class MessageResponse(val message: String)

    @Serializable
    private data class LoginResponse(val token: String)

    private val client by lazy {
        sharedHttpClient.config {
            install(ContentNegotiation) {
                json(LenientJson)
            }

            install(HttpRequestRetry) {
                exponentialDelay()
                maxRetries = 2
            }

            install(HttpTimeout) {
                connectTimeoutMillis = 1000L
                requestTimeoutMillis = 5000L
            }

            expectSuccess = true

            defaultRequest {
                accept(ContentType.Application.Json)
                contentType(ContentType.Application.Json)
            }
        }
    }

    private suspend fun request(
        session: Session,
        endpoint: String,
        block: HttpRequestBuilder.() -> Unit = { }
    ) = client.request(url = session.apiBaseUrl / endpoint) {
        block()
        header("Authorization", session.token)
    }

    private suspend fun HttpResponse.isOk() =
        body<MessageResponse>().message == "ok"

    suspend fun getInstances() = runCatchingCancellable {
        client.get("https://piped-instances.kavin.rocks/").body<List<Instance>>()
    }

    suspend fun login(apiBaseUrl: Url, username: String, password: String) =
        runCatchingCancellable {
            apiBaseUrl authenticatedWith client.post(apiBaseUrl / "login") {
                setBody(mapOf("username" to username, "password" to password))
            }.body<LoginResponse>().token
        }

    val playlist = Playlists()

    class Playlists internal constructor() {
        suspend fun list(session: Session) = runCatchingCancellable {
            request(session, "user/playlists").body<List<PlaylistPreview>>()
        }

        suspend fun create(session: Session, name: String) = runCatchingCancellable {
            request(session, "user/playlists/create") {
                method = HttpMethod.Post
                setBody(mapOf("name" to name))
            }.body<CreatedPlaylist>()
        }

        suspend fun rename(session: Session, id: UUID, name: String) = runCatchingCancellable {
            request(session, "user/playlists/rename") {
                method = HttpMethod.Post
                setBody(
                    mapOf(
                        "playlistId" to id.toString(),
                        "newName" to name
                    )
                )
            }.isOk()
        }

        suspend fun delete(session: Session, id: UUID) = runCatchingCancellable {
            request(session, "user/playlists/delete") {
                method = HttpMethod.Post
                setBody(mapOf("playlistId" to id.toString()))
            }.isOk()
        }

        suspend fun add(session: Session, id: UUID, videos: List<String>) = runCatchingCancellable {
            request(session, "user/playlists/add") {
                method = HttpMethod.Post
                setBody(
                    mapOf(
                        "playlistId" to id.toString(),
                        "videoIds" to videos
                    )
                )
            }.isOk()
        }

        suspend fun remove(session: Session, id: UUID, idx: Int) = runCatchingCancellable {
            request(session, "user/playlists/remove") {
                method = HttpMethod.Post
                setBody(
                    mapOf(
                        "playlistId" to id.toString(),
                        "index" to idx
                    )
                )
            }.isOk()
        }

        suspend fun songs(session: Session, id: UUID) = runCatchingCancellable {
            request(session, "playlists/$id").body<Playlist>()
        }
    }
}
