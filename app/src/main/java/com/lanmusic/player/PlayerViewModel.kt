package com.lanmusic.player

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

@OptIn(UnstableApi::class)
class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private var controller: MediaController? = null

    val tracks = mutableStateListOf<Track>()

    var isPlaying by mutableStateOf(false); private set
    var currentTrackId by mutableStateOf<String?>(null); private set
    var positionMs by mutableStateOf(0L); private set
    var durationMs by mutableStateOf(0L); private set
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF); private set
    var shuffle by mutableStateOf(false); private set
    var speed by mutableStateOf(1.0f); private set
    var sleepTimerEndMs by mutableStateOf(0L); private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            currentTrackId = mediaItem?.mediaId
            durationMs = (controller?.duration ?: 0L).coerceAtLeast(0L)
            positionMs = controller?.currentPosition ?: 0L
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            durationMs = (controller?.duration ?: 0L).coerceAtLeast(0L)
        }
        override fun onRepeatModeChanged(mode: Int) {
            repeatMode = mode
        }
        override fun onShuffleModeEnabledChanged(enabled: Boolean) {
            shuffle = enabled
        }
    }

    init {
        viewModelScope.launch {
            AudioRepository.tracks.collectLatest { list ->
                tracks.clear()
                tracks.addAll(list)
            }
        }
        connect()
        // 进度刷新 + 定时关闭检查
        viewModelScope.launch {
            while (true) {
                val c = controller
                if (c != null && c.isPlaying) {
                    positionMs = c.currentPosition
                    durationMs = c.duration.coerceAtLeast(0L)
                }
                if (sleepTimerEndMs > 0 && System.currentTimeMillis() >= sleepTimerEndMs) {
                    controller?.pause()
                    sleepTimerEndMs = 0
                }
                delay(500)
            }
        }
    }

    private fun connect() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                isPlaying = c.isPlaying
                repeatMode = c.repeatMode
                shuffle = c.shuffleModeEnabled
                speed = c.playbackParameters.speed
                currentTrackId = c.currentMediaItem?.mediaId
                durationMs = c.duration.coerceAtLeast(0L)
                positionMs = c.currentPosition
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun buildMediaItem(t: Track): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(t.title)
            .setArtist(t.artist)
            .build()
        return MediaItem.Builder()
            .setMediaId(t.id)
            .setUri(Uri.fromFile(File(t.path)))
            .setMediaMetadata(meta)
            .build()
    }

    fun playTrack(track: Track) {
        val c = controller ?: return
        val items = tracks.map { buildMediaItem(it) }
        if (items.isEmpty()) return
        val index = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        c.setMediaItems(items, index, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.mediaItemCount == 0 && tracks.isNotEmpty()) playTrack(tracks[0]) else c.play()
        }
    }

    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        positionMs = ms
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun setSpeed(s: Float) {
        controller?.setPlaybackSpeed(s)
        speed = s
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerEndMs = if (minutes <= 0) 0L else System.currentTimeMillis() + minutes * 60_000L
    }

    fun currentTrack(): Track? = tracks.firstOrNull { it.id == currentTrackId }

    fun deleteTrack(track: Track) {
        if (currentTrackId == track.id) {
            controller?.stop()
            controller?.clearMediaItems()
            currentTrackId = null
            isPlaying = false
        }
        AudioRepository.deleteTrack(track.path)
    }

    fun refreshLibrary() = AudioRepository.refresh()

    override fun onCleared() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
