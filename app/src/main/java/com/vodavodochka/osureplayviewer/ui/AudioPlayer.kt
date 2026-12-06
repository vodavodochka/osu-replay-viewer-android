package com.vodavodochka.osureplayviewer.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File

/**
 * Audio player state for ExoPlayer integration
 */
data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val isPrepared: Boolean = false,
    val error: String? = null
)

/**
 * Composable that manages ExoPlayer lifecycle for audio playback
 * @param audioFile The audio file to play
 * @param onStateChange Callback when player state changes
 */
@Composable
fun AudioPlayer(
    audioFile: File?,
    onStateChange: (AudioPlayerState) -> Unit = {},
    playbackSpeed: Float = 1f,
    seekPosition: Long? = null,
    isPlaying: Boolean = false
) {
    val context = LocalContext.current

    // Create ExoPlayer instance
    val player = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context))
            .build()
    }

    // Prepare media source when audio file changes
    LaunchedEffect(audioFile) {
        player.stop()
        player.clearMediaItems()

        audioFile?.let { file ->
            if (file.isFile && file.exists() && file.canRead()) {
                val uri = Uri.fromFile(file)
                val mediaItem = MediaItem.fromUri(uri)
                player.addMediaItem(mediaItem)
                player.prepare()
            } else {
                onStateChange(AudioPlayerState(
                    isPlaying = false,
                    currentPosition = 0,
                    duration = 0,
                    isPrepared = false,
                    error = "Audio file not accessible"
                ))
            }
        }
    }

    // Handle playback state changes
    LaunchedEffect(isPlaying, playbackSpeed, seekPosition) {
        if (audioFile == null) return@LaunchedEffect

        player.playWhenReady = isPlaying
        player.playbackParameters = player.playbackParameters.withSpeed(playbackSpeed)

        // Handle seeking
        seekPosition?.let { position ->
            player.seekTo(position)
        }
    }

    // Create listener once
    val listener = remember {
        object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                // Player is playing if playWhenReady is true and not in ENDED/IDLE state
                val isPlayingNow = player.playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE
                val duration = player.duration
                val currentPosition = player.currentPosition
                val isPrepared = playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING

                onStateChange(AudioPlayerState(
                    isPlaying = isPlayingNow,
                    currentPosition = currentPosition,
                    duration = duration,
                    isPrepared = isPrepared
                ))
            }

            override fun onPlayerError(error: PlaybackException) {
                onStateChange(AudioPlayerState(
                    isPlaying = false,
                    currentPosition = player.currentPosition,
                    duration = player.duration,
                    isPrepared = false,
                    error = error.message
                ))
            }
        }
    }

    // Register listener
    LaunchedEffect(player) {
        player.addListener(listener)

        // Initial state
        onStateChange(AudioPlayerState(
            isPlaying = player.playWhenReady,
            currentPosition = player.currentPosition,
            duration = player.duration,
            isPrepared = player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING
        ))
    }

    // ExoPlayer does not emit callbacks as its position advances. Publish a
    // snapshot only once per display frame instead of using a free-running timer.
    LaunchedEffect(player, audioFile, isPlaying) {
        if (audioFile == null) return@LaunchedEffect

        do {
            withFrameNanos { }
            onStateChange(AudioPlayerState(
                isPlaying = player.isPlaying,
                currentPosition = player.currentPosition,
                duration = player.duration.coerceAtLeast(0L),
                isPrepared = player.playbackState == Player.STATE_READY ||
                    player.playbackState == Player.STATE_BUFFERING
            ))
        } while (isPlaying)
    }

    // Cleanup listener
    DisposableEffect(player) {
        onDispose {
            player.removeListener(listener)
        }
    }

    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            player.release()
        }
    }
}

/**
 * Controller for AudioPlayer that provides a clean API for UI components
 * Uses Compose MutableState for observable properties
 */
class AudioPlayerController {
    var isPlaying by mutableStateOf(false)
        private set

    var playbackSpeed by mutableFloatStateOf(1f)
        private set

    var pendingSeekPosition by mutableStateOf<Long?>(null)

    private val stateListeners = mutableListOf<(AudioPlayerState) -> Unit>()

    var currentState by mutableStateOf(AudioPlayerState())
        private set

    fun addStateListener(listener: (AudioPlayerState) -> Unit) {
        stateListeners.add(listener)
    }

    fun removeStateListener(listener: (AudioPlayerState) -> Unit) {
        stateListeners.remove(listener)
    }

    internal fun updateState(state: AudioPlayerState) {
        currentState = state
        for (listener in stateListeners) {
            listener(state)
        }
    }

    fun play() {
        isPlaying = true
    }

    fun pause() {
        isPlaying = false
    }

    fun togglePlayPause() {
        isPlaying = !isPlaying
    }

    fun seekTo(position: Long) {
        pendingSeekPosition = position
    }

    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed
    }
}

/**
 * Composable that creates an AudioPlayer and exposes controls
 */
@Composable
fun rememberAudioPlayer(
    audioFile: File?,
    initialPlaybackSpeed: Float = 1f
): AudioPlayerController {
    val controller = remember { AudioPlayerController() }

    AudioPlayer(
        audioFile = audioFile,
        onStateChange = { state ->
            controller.updateState(state)
        },
        playbackSpeed = controller.playbackSpeed,
        seekPosition = controller.pendingSeekPosition?.also { controller.pendingSeekPosition = null },
        isPlaying = controller.isPlaying
    )

    controller.updatePlaybackSpeed(initialPlaybackSpeed)
    return controller
}