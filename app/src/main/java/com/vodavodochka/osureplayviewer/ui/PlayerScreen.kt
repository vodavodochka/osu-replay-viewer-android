package com.vodavodochka.osureplayviewer.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.render.RenderState
import com.vodavodochka.osucore.render.model.CursorState
import com.vodavodochka.osucore.render.model.DrawableHitCircle
import com.vodavodochka.osucore.render.model.DrawableObject
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.render.model.DrawableSpinner
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import com.vodavodochka.osureplayviewer.ui.drawables.SliderPathCache
import com.vodavodochka.osureplayviewer.ui.drawables.drawCursor
import com.vodavodochka.osureplayviewer.ui.drawables.drawCursorTrail
import com.vodavodochka.osureplayviewer.ui.drawables.drawHitCircle
import com.vodavodochka.osureplayviewer.ui.drawables.drawSlider
import com.vodavodochka.osureplayviewer.ui.drawables.drawSpinner
import kotlinx.coroutines.flow.map
import java.util.Locale


//@Preview
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val loadedReplay = uiState.loadedReplay
    val loadingError = uiState.loadingError
    val loadingStatus = uiState.loadingStatus
    val isLoading = uiState.isLoading

    val currentTime = remember { mutableDoubleStateOf(0.0) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.loadCustomReplay(uri)
        }
    }

    // Reset currentTime immediately when replay changes
    LaunchedEffect(loadedReplay) {
        currentTime.doubleValue = 0.0
    }

    // Show loading state or welcome screen if no replay loaded
    if (loadedReplay == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White)
                    Text(loadingStatus, color = Color.White, fontSize = 18.sp)
                } else if (loadingError != null) {
                    Text("Error loading replay", color = Color.Red, fontSize = 22.sp)
                    Text(loadingError, color = Color.LightGray, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { viewModel.clearError() }) {
                        Text("Try Another File")
                    }
                } else {
                    // Welcome screen
                    Text("osu! Replay Viewer", color = Color.White, fontSize = 28.sp)
                    Text("Select an .osr replay file to start", color = Color.Gray, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { filePickerLauncher.launch("*/*") },
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Text("Select .osr Replay File")
                    }
                }
            }
        }
        return
    }

    val loaded = loadedReplay
    val playableBeatmap = loaded.playableBeatmap
    val replayTimeline = loaded.replayTimeline
    val difficulty = playableBeatmap.difficulty
    val audioFile = loaded.audioFile

    // render state for drawing
    val renderState = remember { RenderState() }
    val reusableFrame = remember { ArrayList<DrawableObject>() }

    val maxTime = playableBeatmap.objects.maxOfOrNull { it.endTime } ?: 100000.0

    // playback clock state
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    // Audio player controller - single source of truth for play state
    val audioController = rememberAudioPlayer(audioFile, playbackSpeed)

    // Log audio/video sync comparison whenever audio position steps
//    LaunchedEffect(audioController) {
//        var lastAudioPos = -1L
//        val listener: (AudioPlayerState) -> Unit = { state ->
//            if (state.isPlaying && state.currentPosition != lastAudioPos) {
//                lastAudioPos = state.currentPosition
//                val videoTime = currentTime.doubleValue
//                val diff = videoTime - state.currentPosition.toDouble()
//                android.util.Log.d("AV_SYNC", "Audio step -> audio: ${state.currentPosition}ms | video: ${videoTime.toLong()}ms | diff (video - audio): ${diff}ms")
//            }
//        }
//        audioController.addStateListener(listener)
//        try {
//            kotlinx.coroutines.awaitCancellation()
//        } finally {
//            audioController.removeStateListener(listener)
//        }
//    }

    // Update once per display frame using deltaMs. Visual clock is master.
    LaunchedEffect(audioController.isPlaying, playbackSpeed, maxTime) {
        if (!audioController.isPlaying) return@LaunchedEffect

        var lastFrameNanos = withFrameNanos { it }
        var hasSyncedStart = false

        while (audioController.isPlaying) {
            val frameNanos = withFrameNanos { it }
            val deltaMs = (frameNanos - lastFrameNanos) / 1_000_000.0 * playbackSpeed
            lastFrameNanos = frameNanos

            val isPlaying = audioController.isAudioPlaying
            val isReady = audioController.isAudioReady

            if (audioFile != null && (!hasSyncedStart || !isReady)) {
                if (isPlaying && isReady) {
                    currentTime.doubleValue = audioController.realTimePosition.toDouble()
                    hasSyncedStart = true
                }
            } else {
                currentTime.doubleValue = (currentTime.doubleValue + deltaMs).coerceIn(0.0, maxTime)
            }

            if (currentTime.doubleValue >= maxTime) {
                audioController.pause()
            }
        }
    }

    // Cleanup extracted .osz temp files when replay changes or screen disposes
    DisposableEffect(loadedReplay) {
        onDispose {
            loaded.extractedOsz?.cleanup()
        }
    }

    // playfield factory
    val playfieldFor = remember(difficulty) {
        { w: Float, h: Float -> Playfield(w, h, difficulty.cs, flipY = difficulty.flipY) }
    }

    // text measurer for drawing combo numbers on circles
    val textMeasurer = rememberTextMeasurer()

    // Cache for slider path segment providers (created once per DrawableSlider)
    val sliderPathCacheMap = remember { mutableMapOf<DrawableSlider, SliderPathCache>() }

    // Horizontal layout: gameplay on left, controls on right
    Row(modifier = Modifier.fillMaxSize()) {
        // Gameplay area - takes most of the horizontal space
        Box(
            modifier = Modifier
                .weight(1f, fill = true)
                .background(Color.Black)
                .aspectRatio(16f / 9f)
                .padding(8.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width.toDouble()
                val canvasHeight = size.height.toDouble()
                val playfield = playfieldFor(size.width, size.height)

                val pfLeft = playfield.offsetX.toFloat()
                val pfTop = playfield.offsetY.toFloat()
                val pfWidth = (Playfield.WIDTH * playfield.scale).toFloat()
                val pfHeight = (Playfield.HEIGHT * playfield.scale).toFloat()

                // draw playfield border
                drawRect(
                    color = Color.White.copy(alpha = 0.3f),
                    topLeft = Offset(pfLeft, pfTop),
                    size = androidx.compose.ui.geometry.Size(pfWidth, pfHeight),
                    style = Stroke(width = 2f)
                )

                val t = currentTime.doubleValue
                renderState.renderStateAtInto(playableBeatmap, t, reusableFrame)

                // draw hit objects
                drawObjects(reusableFrame, replayTimeline, playfield, textMeasurer, canvasWidth, canvasHeight, playableBeatmap.colors, sliderPathCacheMap, t)
            }
        }

        // Controls panel
        ControlsPanel(
            isPlaying = audioController.isPlaying,
            onPlayPauseClick = {
                if (!audioController.isPlaying && currentTime.doubleValue >= maxTime) {
                    currentTime.doubleValue = 0.0
                    audioController.seekTo(0)
                }
                audioController.togglePlayPause()
            },
            playbackSpeed = playbackSpeed,
            onSpeedClick = {
                playbackSpeed = if (playbackSpeed >= 2f) 0.25f else playbackSpeed * 2f
                audioController.updatePlaybackSpeed(playbackSpeed)
            },
            onPickFileClick = {
                filePickerLauncher.launch("*/*")
            },
            onSeek = { newTime ->
                currentTime.doubleValue = newTime
                audioController.seekTo(newTime.toLong())
            },
            currentTimeProvider = { currentTime.doubleValue },
            audioStateProvider = { audioController.currentState },
            maxTime = maxTime,
            showAudio = audioFile != null,
            loadedBeatmapTitle = loaded.beatmap.metadata["Title"] ?: "Unknown",
            playerName = loaded.replay.playerName,
            beatmapVersion = loaded.beatmap.metadata["Version"] ?: "Normal"
        )
    }
}


@Composable
private fun ControlsPanel(
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    playbackSpeed: Float,
    onSpeedClick: () -> Unit,
    onPickFileClick: () -> Unit,
    onSeek: (Double) -> Unit,
    currentTimeProvider: () -> Double,
    audioStateProvider: () -> AudioPlayerState,
    maxTime: Double,
    showAudio: Boolean,
    loadedBeatmapTitle: String,
    playerName: String,
    beatmapVersion: String
) {
    Surface(
        modifier = Modifier
            .width(320.dp)
            .fillMaxHeight()
            .padding(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title & Replay info
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = loadedBeatmapTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "Diff: $beatmapVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "Player: $playerName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Playback controls
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlayPauseClick, modifier = Modifier.weight(1f)) {
                    Text(if (isPlaying) "Pause" else "Play")
                }
                Button(onClick = onSpeedClick, modifier = Modifier.weight(1f)) {
                    Text("${playbackSpeed}x")
                }
            }

            // Audio status
            AudioStatusText(
                audioStateProvider = audioStateProvider,
                showAudio = showAudio
            )

            // File selection button
            OutlinedButton(
                onClick = onPickFileClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📁 Open Another .osr File...")
            }

            // Time slider section
            TimeSection(
                currentTimeProvider = currentTimeProvider,
                maxTime = maxTime,
                onSeek = onSeek
            )
        }
    }
}

@Composable
private fun AudioStatusText(
    audioStateProvider: () -> AudioPlayerState,
    showAudio: Boolean
) {
    if (showAudio) {
        val state = audioStateProvider()
        if (state.isPrepared) {
            Text(
                text = "Audio: ${formatTime(state.currentPosition.toDouble())} / ${formatTime(state.duration.toDouble())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        } else if (state.error != null) {
            Text(
                text = "Audio Error: ${state.error}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        } else {
            Text(
                text = "Audio: Loading...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    } else {
        Text(
            text = "Audio: Not available (legacy mode)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun TimeSection(
    currentTimeProvider: () -> Double,
    maxTime: Double,
    onSeek: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormattedTimeText(
            timeProvider = currentTimeProvider,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        PlaybackSlider(
            currentTimeProvider = currentTimeProvider,
            maxTime = maxTime,
            onSeek = onSeek
        )
    }
}

private fun DrawScope.drawObjects(
    reusableFrame: List<DrawableObject>,
    replayTimeline: ReplayTimeline,
    playfield: Playfield,
    textMeasurer: TextMeasurer,
    canvasWidth: Double,
    canvasHeight: Double,
    colors: List<RgbColor>,
    sliderPathCacheMap: MutableMap<DrawableSlider, SliderPathCache>,
    time: Double
) {
    val radius = playfield.circleRadiusPx

    val trail = replayTimeline.positionsBetween((time - 150.0).coerceAtLeast(0.0), time)
    drawCursorTrail(trail, playfield, radius = radius)

    for (obj in reusableFrame) {
        val screenPos = playfield.objectToScreen(obj.position.x, obj.position.y, obj.hitObject.stackHeight)
        when (obj) {
            is DrawableHitCircle -> {
                drawHitCircle(
                    obj = obj,
                    textMeasurer = textMeasurer,
                    x = screenPos.x,
                    y = screenPos.y,
                    radius = radius,
                    alpha = obj.alpha,
                    colors = colors
                )
            }
            is DrawableSlider -> {
                val segmentProvider = sliderPathCacheMap.getOrPut(obj) { SliderPathCache(obj.hitObject.path) }
                drawSlider(
                    obj = obj,
                    playfield = playfield,
                    textMeasurer = textMeasurer,
                    x = screenPos.x,
                    y = screenPos.y,
                    radius = radius,
                    alpha = obj.alpha,
                    colors = colors,
                    segmentProvider = segmentProvider
                )
            }
            is DrawableSpinner -> {
                drawSpinner(
                    obj = obj,
                    x = playfield.offsetX + (Playfield.WIDTH * playfield.scale) / 2.0,
                    y = playfield.offsetY + (Playfield.HEIGHT * playfield.scale) / 2.0,
                    radius = radius,
                    alpha = obj.alpha
                )
            }
        }
    }

    val cursorPosition = replayTimeline.cursorAt(time)
    val keys = replayTimeline.keysAt(time)
    if (cursorPosition != null && keys != null) {
        val cursorState = CursorState(cursorPosition, keys)
        drawCursor(cursorState, playfield, radius = radius)
    }
}

private fun formatTime(timeMs: Double): String {
    val totalSeconds = (timeMs / 1000).toLong()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val millis = (timeMs % 1000).toInt() / 10
    return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, millis)
}

@Composable
private fun FormattedTimeText(
    timeProvider: () -> Double,
    style: androidx.compose.ui.text.TextStyle,
    color: Color
) {
    val time = timeProvider()
    Text(
        text = formatTime(time),
        style = style,
        color = color
    )
}

@Composable
private fun PlaybackSlider(
    currentTimeProvider: () -> Double,
    maxTime: Double,
    onSeek: (Double) -> Unit
) {
    val currentTime = currentTimeProvider()
    val sliderState = rememberSliderState(
        value = currentTime.toFloat(),
        trackRange = 0f..maxTime.toFloat()
    )

    LaunchedEffect(currentTime) {
        if (sliderState.value != currentTime.toFloat()) {
            sliderState.value = currentTime.toFloat()
        }
    }

    Slider(
        state = sliderState,
        onValueChange = { onSeek(it.toDouble()) },
        modifier = Modifier.fillMaxWidth()
    )
}
