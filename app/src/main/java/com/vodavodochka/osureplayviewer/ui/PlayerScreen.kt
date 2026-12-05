package com.vodavodochka.osureplayviewer.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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


@Preview
@Composable
fun PlayerScreen() {
    val context = LocalContext.current

    // load example beatmap + replay from testFiles assets
    var selectedReplay by remember { mutableStateOf(TestFiles.availableReplays().first()) }
    var loadedReplay by remember { mutableStateOf<TestFiles.LoadedReplay?>(null) }

    // Reset loadedReplay and currentTime immediately when selectedReplay changes
    val currentTime = remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(selectedReplay) {
        loadedReplay = null  // Show loading state immediately
        currentTime.doubleValue = 0.0
        loadedReplay = withContext(Dispatchers.IO) {
            TestFiles.loadReplay(context, selectedReplay.second, selectedReplay.first.contains("HR"))
        }
    }

    val loaded = loadedReplay
    if (loaded == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading...", color = Color.White)
        }
        return
    }

    val playableBeatmap = loaded.playableBeatmap
    val replayTimeline = loaded.replayTimeline
    val difficulty = playableBeatmap.difficulty

    // render state for drawing
    val renderState = remember { RenderState() }
    val reusableFrame = remember { ArrayList<DrawableObject>() }

    val maxTime = playableBeatmap.objects.maxOfOrNull { it.endTime } ?: 100000.0

    // playback clock state
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }

    // playback clock: advance currentTime in real time while playing
    LaunchedEffect(isPlaying, playbackSpeed, maxTime) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (isPlaying) {
            val frameNanos = withFrameNanos { it }
            val deltaMs = (frameNanos - lastFrameNanos) / 1_000_000.0 * playbackSpeed
            lastFrameNanos = frameNanos
            currentTime.doubleValue = (currentTime.doubleValue + deltaMs).coerceIn(0.0, maxTime)
            if (currentTime.doubleValue >= maxTime) {
                isPlaying = false
                break
            }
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

                // read time in draw phase and update render state into reusable list
                val t = currentTime.doubleValue
                renderState.renderStateAtInto(playableBeatmap, t, reusableFrame)

                // draw hit objects
                drawObjects(reusableFrame, replayTimeline, playfield, textMeasurer, canvasWidth, canvasHeight, playableBeatmap.colors, sliderPathCacheMap, t)
            }
        }

        // Controls panel on the right
        ControlsPanel(
            isPlaying = isPlaying,
            onPlayPauseClick = {
                if (!isPlaying && currentTime.doubleValue >= maxTime) currentTime.doubleValue = 0.0
                isPlaying = !isPlaying
            },
            playbackSpeed = playbackSpeed,
            onSpeedClick = { playbackSpeed = if (playbackSpeed >= 2f) 0.25f else playbackSpeed * 2f },
            selectedReplay = selectedReplay,
            onReplaySelected = { label, assetPath ->
                selectedReplay = label to assetPath
                isPlaying = false
            },
            currentTimeState = currentTime,
            maxTime = maxTime
        )
    }
}



@Composable
private fun ControlsPanel(
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    playbackSpeed: Float,
    onSpeedClick: () -> Unit,
    selectedReplay: Pair<String, String>,
    onReplaySelected: (String, String) -> Unit,
    currentTimeState: androidx.compose.runtime.MutableDoubleState,
    maxTime: Double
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
            // Playback controls
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlayPauseClick, modifier = Modifier.weight(1f)) {
                    Text(if (isPlaying) "Pause" else "Play")
                }
                Button(onClick = onSpeedClick, modifier = Modifier.weight(1f)) {
                    Text("${playbackSpeed}x")
                }
            }

            // Replay picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Replays", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TestFiles.availableReplays().forEach { [label, assetPath] ->
                        val isSelected = selectedReplay.first == label
                        Card(
                            onClick = { onReplaySelected(label, assetPath) },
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
                    onSeek = { newTime -> currentTimeState.doubleValue = newTime }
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