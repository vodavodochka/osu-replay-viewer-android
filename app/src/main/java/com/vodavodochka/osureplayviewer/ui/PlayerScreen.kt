package com.vodavodochka.osureplayviewer.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableDoubleState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vodavodochka.osucore.beatmap.models.RgbColor
import com.vodavodochka.osucore.mods.models.Mod
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.processing.models.Slider
import com.vodavodochka.osucore.render.RenderState
import com.vodavodochka.osucore.render.model.CursorState
import com.vodavodochka.osucore.render.model.DrawableHitCircle
import com.vodavodochka.osucore.render.model.DrawableObject
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.render.model.DrawableSpinner
import com.vodavodochka.osucore.replay.models.ReplayTimeline
import com.vodavodochka.osureplayviewer.data.TestFiles
import com.vodavodochka.osureplayviewer.ui.drawables.SliderPathCache
import com.vodavodochka.osureplayviewer.ui.drawables.drawCursor
import com.vodavodochka.osureplayviewer.ui.drawables.drawCursorTrail
import com.vodavodochka.osureplayviewer.ui.drawables.drawHitCircle
import com.vodavodochka.osureplayviewer.ui.drawables.drawSlider
import com.vodavodochka.osureplayviewer.ui.drawables.drawSpinner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

// Data class for replay options
data class ReplayOption(
    val label: String,
    val oszAssetPath: String,
    val replayAssetPath: String,
    val useHardRockMods: Boolean
)


@Preview
@Composable
fun PlayerScreen() {
    val context = LocalContext.current

    // Selection state for beatmap+replay combinations
    val replayOptions = remember {
        listOf(
            ReplayOption("Beatmap from .osz + Replay", "beatmap.osz", "my_replay2.osr", false),
            ReplayOption("Beatmap from .osz + Replay (HR)", "beatmap.osz", "my_replay2HR.osr", true),
//            ReplayOption("Legacy: my_replay2.osr", "", "my_replay2.osr", false),
//            ReplayOption("Legacy: my_replay2HR.osr (HardRock)", "", "my_replay2HR.osr", true),
        )
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    var loadedReplay by remember { mutableStateOf<TestFiles.LoadedReplay?>(null) }
    var loadingError by remember { mutableStateOf<String?>(null) }

    val currentTime = remember { mutableDoubleStateOf(0.0) }

    // Reset loadedReplay and currentTime immediately when selection changes
    LaunchedEffect(selectedIndex) {
        loadedReplay = null
        loadingError = null
        currentTime.doubleValue = 0.0

        val option = replayOptions[selectedIndex]

        loadedReplay = withContext(Dispatchers.IO) {
            try {
                if (option.oszAssetPath.isNotBlank()) {
                    // NEW: Load from .osz archive
                    TestFiles.loadFromOszAndReplay(context, option.oszAssetPath, option.replayAssetPath, option.useHardRockMods)
                } else {
                    // LEGACY: Load from separate .osu/.osr assets
                    TestFiles.loadReplay(context, option.replayAssetPath, option.useHardRockMods)
                }
            } catch (e: Exception) {
                loadingError = e.message ?: "Failed to load: ${e.javaClass.simpleName}"
                null
            }
        }
    }

    // Show loading state
    if (loadedReplay == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Loading...", color = Color.White, fontSize = 24.sp)
                loadingError?.let {
                    Text("Error: $it", color = Color.Red, fontSize = 16.sp)
                }
            }
        }
        return
    }

    val loaded = loadedReplay!!
    val playableBeatmap = loaded.playableBeatmap
    val replayTimeline = loaded.replayTimeline
    val difficulty = playableBeatmap.difficulty

    // Audio file from extracted .osz (or null for legacy)
    val audioFile = loaded.audioFile

    // render state for drawing
    val renderState = remember { RenderState() }
    val reusableFrame = remember { ArrayList<DrawableObject>() }

    val maxTime = playableBeatmap.objects.maxOfOrNull { it.endTime } ?: 100000.0

    // playback clock state
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    // Audio player controller - single source of truth for play state
    val audioController = rememberAudioPlayer(audioFile, playbackSpeed)

    // Read the frame clock in composition: Canvas lambdas do not subscribe to
    // state reads, so updating only currentTime would leave the canvas stale.
    val frameTime = currentTime.doubleValue

    // Update once per display frame using deltaMs.
    // Audio is synchronized on play/pause/seek events
    LaunchedEffect(audioController.isPlaying, playbackSpeed, maxTime) {
        if (!audioController.isPlaying) return@LaunchedEffect

        var lastFrameNanos = withFrameNanos { it }
        while (audioController.isPlaying) {
            val frameNanos = withFrameNanos { it }
            val deltaMs = (frameNanos - lastFrameNanos) / 1_000_000.0 * playbackSpeed
            lastFrameNanos = frameNanos

            currentTime.doubleValue = (currentTime.doubleValue + deltaMs).coerceIn(0.0, maxTime)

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

                val t = frameTime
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
                } else if (!audioController.isPlaying) {
                    audioController.seekTo(currentTime.doubleValue.toLong())
                }
                audioController.togglePlayPause()
            },
            playbackSpeed = playbackSpeed,
            onSpeedClick = {
                playbackSpeed = if (playbackSpeed >= 2f) 0.25f else playbackSpeed * 2f
                audioController.updatePlaybackSpeed(playbackSpeed)
            },
            selectedReplayLabel = replayOptions[selectedIndex].label,
            onReplaySelected = { newIndex ->
                selectedIndex = newIndex
                audioController.pause()
                currentTime.doubleValue = 0.0
                audioController.seekTo(0)
            },
            onSeek = { newTime ->
                currentTime.doubleValue = newTime
                audioController.seekTo(newTime.toLong())
            },
            replayOptions = replayOptions.map { it.label },
            currentTimeState = currentTime,
            maxTime = maxTime,
            audioController = audioController,
            showAudio = audioFile != null,
            loadedBeatmapTitle = loaded.beatmap.metadata["Title"] ?: "Unknown"
        )
    }
}



@Composable
private fun ControlsPanel(
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    playbackSpeed: Float,
    onSpeedClick: () -> Unit,
    selectedReplayLabel: String,
    onReplaySelected: (Int) -> Unit,
    onSeek: (Double) -> Unit,
    replayOptions: List<String>,
    currentTimeState: MutableDoubleState,
    maxTime: Double,
    audioController: AudioPlayerController,
    showAudio: Boolean,
    loadedBeatmapTitle: String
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
            // Current beatmap title
            Text(
                text = loadedBeatmapTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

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
            if (showAudio) {
                if (audioController.currentState.isPrepared) {
                    Text(
                        text = "Audio: ${formatTime(audioController.currentState.currentPosition.toDouble())} / ${formatTime(audioController.currentState.duration.toDouble())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                } else if (audioController.currentState.error != null) {
                    Text(
                        text = "Audio Error: ${audioController.currentState.error}",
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

            // Beatmap/Replay picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Beatmap + Replay", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    replayOptions.forEachIndexed { index, label ->
                        val isSelected = selectedReplayLabel == label
                        Card(
                            onClick = { onReplaySelected(index) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Time slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatTime(currentTimeState.doubleValue),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                PlaybackSlider(
                    currentTime = currentTimeState.doubleValue,
                    maxTime = maxTime,
                    onSeek = onSeek
                )
                Text(
                    text = "Time: ${formatTime(currentTimeState.doubleValue)} / ${formatTime(maxTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun PlaybackSlider(
    currentTime: Double,
    maxTime: Double,
    onSeek: (Double) -> Unit
) {
    val sliderState = rememberSliderState()

    if (!sliderState.isDragging && maxTime > 0) {
        sliderState.value = (currentTime / maxTime)
            .coerceIn(0.0, 1.0)
            .toFloat()
    }

    Slider(
        state = sliderState,
        onValueChange = { newValue ->
            sliderState.value = newValue
            onSeek(newValue * maxTime)
        },
        onValueChangeFinished = {
            onSeek(sliderState.value * maxTime)
        },
        modifier = Modifier.fillMaxWidth()
    )
}

private fun formatTime(ms: Double): String {
    val totalSeconds = (ms / 1000).toLong()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val millis = (ms % 1000).toLong()
    return String.format(Locale.ROOT, "%02d:%02d.%03d", minutes, seconds, millis)
}

private fun DrawScope.drawObjects(
    frame: List<DrawableObject>,
    replayTimeline: ReplayTimeline,
    playfield: Playfield,
    textMeasurer: TextMeasurer,
    canvasWidth: Double,
    canvasHeight: Double,
    colors: List<RgbColor>,
    sliderPathCacheMap: MutableMap<DrawableSlider, SliderPathCache>,
    time: Double
) {
    val circleRadiusPx = playfield.circleRadiusPx
    val t = time

    for (obj in frame) {
        val screenPos = playfield.objectToScreen(obj.position.x, obj.position.y, obj.hitObject.stackHeight)
        val x = screenPos.x
        val y = screenPos.y

        if (obj !is DrawableSlider &&
            (x < -circleRadiusPx || x > canvasWidth + circleRadiusPx ||
             y < -circleRadiusPx || y > canvasHeight + circleRadiusPx)) continue

        val alpha = obj.alpha

        when (obj) {
            is DrawableHitCircle -> {
                drawHitCircle(obj, textMeasurer, x, y, circleRadiusPx, alpha, colors)
            }
            is DrawableSlider -> {
                val segmentProvider = sliderPathCacheMap.getOrPut(obj) {
                    SliderPathCache(obj.hitObject.path)
                }
                drawSlider(obj, playfield, textMeasurer, x, y, circleRadiusPx, alpha, colors, segmentProvider)
            }
            is DrawableSpinner -> {
                drawSpinner(obj, x, y, circleRadiusPx, alpha)
            }
        }
    }

    val cursorPosition = replayTimeline.cursorAt(t)
    val cursor = cursorPosition?.let { position ->
        replayTimeline.keysAt(t)?.let { keys -> CursorState(position, keys) }
    }
    val trailStartTime = max(t - 100.0, min(t, replayTimeline.startTime ?: t))
    val cursorTrail = if (cursor != null) {
        replayTimeline.positionsBetween(trailStartTime, t)
    } else {
        emptyList()
    }

    drawCursorTrail(cursorTrail, playfield, circleRadiusPx)

    cursor?.let { cur -> drawCursor(cur, playfield, circleRadiusPx) }
}