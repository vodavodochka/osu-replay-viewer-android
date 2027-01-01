package com.vodavodochka.osureplayviewer.ui

import android.net.Uri
import androidx.annotation.OptIn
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
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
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
 * @param controller Controller that owns playback operations
 * @param onStateChange Callback when player state changes
 */
@OptIn(UnstableApi::class)
@Composable
fun AudioPlayer(
    audioFile: File?,
    controller: AudioPlayerController,
    onStateChange: (AudioPlayerState) -> Unit = {},
    playbackSpeed: Float = 1f,
    isPlaying: Boolean = false
) {
    val context = LocalContext.current

    val loadControl = remember {
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15000, // 15 seconds
                50000, // 50 seconds
                1500,  // 1.5 seconds
                3000   // 3 seconds
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }

    val audioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_GAME)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .build()
    }

    // Bind controller reference
    DisposableEffect(player, controller) {
        controller.playerRef = player
        onDispose {
            controller.playerRef = null
        }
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

    // Handle playback state and speed changes (Order: Speed first, Playback start last)
    LaunchedEffect(isPlaying, playbackSpeed) {
        if (audioFile == null) return@LaunchedEffect

        player.playbackParameters = player.playbackParameters.withSpeed(playbackSpeed)
        player.playWhenReady = isPlaying
    }

    // Create listener once
    val listener = remember {
        object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val isPrepared = playbackState == Player.STATE_READY
                val isPlayingNow = player.playWhenReady && isPrepared
                val duration = player.duration
                val currentPosition = player.currentPosition

                onStateChange(AudioPlayerState(
                    isPlaying = isPlayingNow,
                    currentPosition = currentPosition,
                    duration = duration,
                    isPrepared = isPrepared
                ))
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                controller.isPlaying = playWhenReady
                val isPrepared = player.playbackState == Player.STATE_READY
                val isPlayingNow = playWhenReady && isPrepared
                onStateChange(AudioPlayerState(
                    isPlaying = isPlayingNow,
                    currentPosition = player.currentPosition,
                    duration = player.duration,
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
        val isReady = player.playbackState == Player.STATE_READY
        onStateChange(AudioPlayerState(
            isPlaying = player.playWhenReady && isReady,
            currentPosition = player.currentPosition,
            duration = player.duration,
            isPrepared = isReady
        ))
    }

    // ExoPlayer does not emit callbacks as its position advances. Publish a
    // snapshot once per display frame while playing.
    LaunchedEffect(player, audioFile, isPlaying) {
        if (audioFile == null) return@LaunchedEffect

        do {
            withFrameNanos { }
            onStateChange(AudioPlayerState(
                isPlaying = player.isPlaying && player.playbackState == Player.STATE_READY,
                currentPosition = player.currentPosition,
                duration = player.duration.coerceAtLeast(0L),
                isPrepared = player.playbackState == Player.STATE_READY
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
        internal set

    var playbackSpeed by mutableFloatStateOf(1f)
        private set

    internal var playerRef: ExoPlayer? = null
        set(value) {
            field = value
            if (value != null) {
                value.playbackParameters = value.playbackParameters.withSpeed(playbackSpeed)
                value.playWhenReady = isPlaying
            }
        }

    val realTimePosition: Long
        get() = playerRef?.currentPosition ?: 0L

    val isAudioPlaying: Boolean
        get() = playerRef?.isPlaying == true

    val isAudioReady: Boolean
        get() = playerRef?.playbackState == Player.STATE_READY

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
        playerRef?.playWhenReady = true
    }

    fun pause() {
        isPlaying = false
        playerRef?.playWhenReady = false
    }

    fun togglePlayPause() {
        if (isPlaying) pause() else play()
    }

    fun seekTo(position: Long) {
        playerRef?.seekTo(position)
    }

    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed
        playerRef?.let { player ->
            player.playbackParameters = player.playbackParameters.withSpeed(speed)
        }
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
        controller = controller,
        onStateChange = { state ->
            controller.updateState(state)
        },
        playbackSpeed = controller.playbackSpeed,
        isPlaying = controller.isPlaying
    )

    controller.updatePlaybackSpeed(initialPlaybackSpeed)
    return controller
}