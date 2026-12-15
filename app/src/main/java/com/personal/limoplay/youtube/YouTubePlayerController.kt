package com.personal.limoplay.youtube

import android.content.Context
import android.view.Surface
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.personal.limoplay.diagnostics.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class YouTubePlayerState(
    val currentTitle: String = "YouTube Native",
    val currentUploader: String = "Sạch quảng cáo",
    val currentUrl: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val qualityOptions: List<YouTubeQualityOption> = emptyList(),
    val activeHeightPx: Int = 720,
    val related: List<YouTubeItem> = emptyList(),
    val searchResults: List<YouTubeItem> = emptyList(),
    val history: List<YouTubeItem> = emptyList(),
    val favorites: List<YouTubeItem> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Media3 ExoPlayer controller that keeps audio playing in the background when the user
 * navigates back to the Dashboard or Map, and reattaches to a TextureView Surface on return.
 */
class YouTubePlayerController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val historyStore = YouTubeHistoryStore(File(appContext.filesDir, "youtube_history.json"))

    private val _state = MutableStateFlow(
        historyStore.load().let { snap ->
            YouTubePlayerState(history = snap.history, favorites = snap.favorites)
        }
    )
    val state: StateFlow<YouTubePlayerState> = _state.asStateFlow()

    private var player: ExoPlayer? = null
    private var attachedSurface: Surface? = null
    private var lastResolved: ResolvedYouTubeStream? = null
    @Volatile
    private var released = false

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        return ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = _state.value.copy(
                        isPlaying = isPlaying,
                        positionMs = currentPosition.coerceAtLeast(0L),
                        durationMs = duration.coerceAtLeast(0L)
                    )
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playNextRelated()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    CrashLogger.recordError("YouTubePlayer", "ExoPlayer playback error", error)
                    _state.value = _state.value.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = "Lỗi phát video: ${error.errorCodeName}"
                    )
                }
            })
            attachedSurface?.let { setVideoSurface(it) }
            player = this
        }
    }

    fun attachSurface(surface: Surface?) {
        if (released) return
        attachedSurface = surface
        player?.setVideoSurface(surface)
    }

    fun detachSurface(surface: Surface?) {
        if (surface != null && attachedSurface !== surface) return
        attachedSurface = null
        player?.setVideoSurface(null)
    }

    fun search(query: String) {
        if (released) return
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            playUrl(trimmed)
            return
        }
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        scope.launch {
            val result = YouTubeStreamService.search(trimmed)
            if (released) return@launch
            result.fold(
                onSuccess = { items ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        searchResults = items,
                        errorMessage = if (items.isEmpty()) "Không tìm thấy video phù hợp" else null
                    )
                },
                onFailure = { ex ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Lỗi tìm kiếm: ${ex.message ?: "Kiểm tra mạng"}"
                    )
                }
            )
        }
    }

    fun playUrl(url: String, preferredHeight: Int = _state.value.activeHeightPx) {
        if (released) return
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        scope.launch {
            val result = YouTubeStreamService.resolveVideo(url, preferredHeight)
            if (released) return@launch
            result.fold(
                onSuccess = { resolved ->
                    lastResolved = resolved
                    val item = YouTubeItem(resolved.url, resolved.title, resolved.uploader, resolved.durationSec)
                    val snap = historyStore.recordPlayed(item)
                    val exo = ensurePlayer()
                    exo.setMediaItem(MediaItem.fromUri(resolved.selectedOption.streamUrl))
                    exo.prepare()
                    exo.playWhenReady = true
                    _state.value = _state.value.copy(
                        currentTitle = resolved.title,
                        currentUploader = resolved.uploader,
                        currentUrl = resolved.url,
                        isLoading = false,
                        qualityOptions = resolved.options,
                        activeHeightPx = resolved.selectedOption.heightPx,
                        related = resolved.related,
                        history = snap.history,
                        favorites = snap.favorites,
                        errorMessage = null
                    )
                },
                onFailure = { ex ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Không phát được video: ${ex.message ?: "Lỗi tách stream"}"
                    )
                }
            )
        }
    }

    fun selectQuality(option: YouTubeQualityOption) {
        val exo = player ?: return
        val pos = exo.currentPosition
        exo.setMediaItem(MediaItem.fromUri(option.streamUrl))
        exo.seekTo(pos)
        exo.prepare()
        exo.playWhenReady = true
        _state.value = _state.value.copy(activeHeightPx = option.heightPx)
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun seekBy(deltaMs: Long) {
        val exo = player ?: return
        val target = (exo.currentPosition + deltaMs).coerceAtLeast(0L)
        exo.seekTo(target)
    }

    fun playNextRelated() {
        val next = _state.value.related.firstOrNull() ?: return
        playUrl(next.url)
    }

    fun toggleFavoriteCurrent() {
        val url = _state.value.currentUrl ?: return
        val snap = historyStore.toggleFavorite(
            YouTubeItem(url, _state.value.currentTitle, _state.value.currentUploader, _state.value.durationMs / 1000L)
        )
        _state.value = _state.value.copy(favorites = snap.favorites)
    }

    fun release() {
        released = true
        scope.cancel()
        player?.setVideoSurface(null)
        player?.release()
        player = null
        attachedSurface = null
    }
}
