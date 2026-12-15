package com.personal.limoplay.youtube

import com.personal.limoplay.diagnostics.CrashLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

data class YouTubeItem(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSec: Long
)

data class YouTubeQualityOption(
    val heightPx: Int,
    val streamUrl: String
)

data class ResolvedYouTubeStream(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val options: List<YouTubeQualityOption>,
    val selectedOption: YouTubeQualityOption,
    val audioOnlyUrl: String?,
    val related: List<YouTubeItem>
)

/**
 * Ad-free YouTube search and stream resolver backed by NewPipeExtractor.
 */
object YouTubeStreamService {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInit() {
        if (initialized) return
        NewPipe.init(HttpUrlDownloader(), Localization("vi", "VN"))
        initialized = true
    }

    suspend fun search(query: String): Result<List<YouTubeItem>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInit()
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .distinctBy { it.url }
                .take(20)
                .map { item ->
                    YouTubeItem(
                        url = item.url,
                        title = item.name.orEmpty(),
                        uploader = item.uploaderName.orEmpty(),
                        durationSec = item.duration
                    )
                }
        }.onFailure { ex ->
            CrashLogger.recordError("YouTubeSearch", "Search failed for query=$query", ex)
        }
    }

    suspend fun resolveVideo(videoUrl: String, preferredHeight: Int = 720): Result<ResolvedYouTubeStream> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureInit()
                val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
                val muxed = info.videoStreams
                    .filter { !it.isVideoOnly && !it.content.isNullOrBlank() }
                    .mapNotNull { stream ->
                        val height = stream.resolution.replace("p", "").toIntOrNull() ?: return@mapNotNull null
                        YouTubeQualityOption(heightPx = height, streamUrl = stream.content)
                    }
                    .distinctBy { it.heightPx }
                    .sortedBy { it.heightPx }

                val fallbackAudio = info.audioStreams
                    .firstOrNull { !it.content.isNullOrBlank() }
                    ?.content

                val options = muxed.ifEmpty {
                    val hls = info.hlsUrl
                    if (!hls.isNullOrBlank()) listOf(YouTubeQualityOption(720, hls))
                    else if (!fallbackAudio.isNullOrBlank()) listOf(YouTubeQualityOption(360, fallbackAudio))
                    else error("No playable YouTube stream found")
                }

                val selected = options.lastOrNull { it.heightPx <= preferredHeight } ?: options.first()
                val related = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .distinctBy { it.url }
                    .take(12)
                    .map { item ->
                        YouTubeItem(
                            url = item.url,
                            title = item.name.orEmpty(),
                            uploader = item.uploaderName.orEmpty(),
                            durationSec = item.duration
                        )
                    }

                ResolvedYouTubeStream(
                    url = info.url,
                    title = info.name.orEmpty(),
                    uploader = info.uploaderName.orEmpty(),
                    durationSec = info.duration,
                    options = options,
                    selectedOption = selected,
                    audioOnlyUrl = fallbackAudio,
                    related = related
                )
            }.onFailure { ex ->
                CrashLogger.recordError("YouTubeResolve", "Failed resolving $videoUrl", ex)
            }
        }
}
