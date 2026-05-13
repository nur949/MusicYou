package com.github.innertube.requests

import com.github.innertube.Innertube
import com.github.innertube.models.Context
import com.github.innertube.models.PlayerResponse
import com.github.innertube.models.YouTubeClient
import com.github.innertube.models.bodies.PlayerBody
import com.github.innertube.utils.runCatchingNonCancellable
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

suspend fun Innertube.player(videoId: String) = runCatchingNonCancellable {
    val response = client.post(PLAYER) {
        setBody(
            PlayerBody(
                context = YouTubeClient.ANDROID_VR.toContext(visitorData = visitorData),
                videoId = videoId
            )
        )
        mask("playabilityStatus.status,playerConfig.audioConfig,streamingData.adaptiveFormats,videoDetails.videoId")
    }.body<PlayerResponse>()

    if (response.playabilityStatus?.status == "OK") response
    else {
        @Serializable
        data class AudioStream(
            val url: String,
            val bitrate: Long
        )

        @Serializable
        data class PipedResponse(
            val audioStreams: List<AudioStream>
        )

        val safePlayerResponse = client.post(PLAYER) {
            setBody(
                PlayerBody(
                    context = YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER.toContext().copy(
                        thirdParty = Context.ThirdParty(
                            embedUrl = "https://www.youtube.com/watch?v=$videoId"
                        )
                    ),
                    videoId = videoId
                )
            )
            mask("playabilityStatus.status,playerConfig.audioConfig,streamingData.adaptiveFormats,videoDetails.videoId")
        }.body<PlayerResponse>()

        if (safePlayerResponse.playabilityStatus?.status != "OK") {
            return@runCatchingNonCancellable response
        }

        val audioStreams = client.get("https://pipedapi.adminforge.de/streams/$videoId") {
            contentType(ContentType.Application.Json)
        }.body<PipedResponse>().audioStreams

        val patchedAdaptiveFormats = if (!safePlayerResponse.streamingData?.adaptiveFormats.isNullOrEmpty()) {
            safePlayerResponse.streamingData?.adaptiveFormats?.map { adaptiveFormat ->
                adaptiveFormat.copy(
                    url = audioStreams.find { it.bitrate == adaptiveFormat.bitrate }?.url
                        ?: audioStreams.minByOrNull {
                            kotlin.math.abs(it.bitrate - (adaptiveFormat.bitrate ?: 0))
                        }?.url
                )
            }
        } else {
            audioStreams.map { stream ->
                PlayerResponse.StreamingData.AdaptiveFormat(
                    itag = if (stream.bitrate > 140000) 251 else 140,
                    mimeType = if (stream.bitrate > 140000) "audio/webm" else "audio/mp4",
                    bitrate = stream.bitrate,
                    averageBitrate = stream.bitrate,
                    contentLength = null,
                    audioQuality = "AUDIO_QUALITY_MEDIUM",
                    approxDurationMs = null,
                    lastModified = null,
                    loudnessDb = null,
                    audioSampleRate = null,
                    url = stream.url
                )
            }
        }

        safePlayerResponse.copy(
            streamingData = safePlayerResponse.streamingData?.copy(
                adaptiveFormats = patchedAdaptiveFormats
            )
        )
    }
}