package app.exmusic.providers.sponsorblock

import app.exmusic.providers.utils.LenientJson
import app.exmusic.providers.utils.sharedHttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json

object SponsorBlock {
    internal val httpClient by lazy {
        sharedHttpClient.config {
            install(ContentNegotiation) {
                json(LenientJson)
            }

            defaultRequest {
                url("https://sponsor.ajay.app")

                accept(ContentType.Application.Json)
                contentType(ContentType.Application.Json)
            }

            expectSuccess = true
        }
    }
}
