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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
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
import com.vodavodochka.osucore.playfield.Playfield
import com.vodavodochka.osucore.render.RenderState
import com.vodavodochka.osucore.render.model.CursorState
import com.vodavodochka.osucore.render.model.DrawableHitCircle
import com.vodavodochka.osucore.render.model.DrawableObject
import com.vodavodochka.osucore.render.model.DrawableSlider
import com.vodavodochka.osucore.render.model.DrawableSpinner
import com.vodavodochka.osucore.render.model.SliderPathSegmentProvider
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

    // Cache for slider path segment providers
    val sliderPathCacheMap = remember { mutableMapOf<DrawableSlider, SliderPathSegmentProvider>() }

    // slider state synced with currentTime
    val sliderState = remember { SliderState(value = 0f) }
    LaunchedEffect(currentTime, maxTime) {
        if (!sliderState.isDragging) {
            sliderState.value = (currentTime.doubleValue / maxTime).coerceIn(0.0, 1.0).toFloat()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // canvas for gameplay area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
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

                //read time in draw phase and update render state into reusable list
                val t = currentTime
                renderState.renderStateAtInto(playableBeatmap, { t.doubleValue }, reusableFrame)

                // draw hit objects
                drawObjects(reusableFrame, replayTimeline, playfield, textMeasurer, canvasWidth, canvasHeight, playableBeatmap.colors, sliderPathCacheMap) { t.doubleValue }
            }
        }

        // playback controls + replay picker(hardcoded for tests)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = {
                if (!isPlaying && currentTime.doubleValue >= maxTime) currentTime.doubleValue = 0.0
                isPlaying = !isPlaying
            }) {
                Text(if (isPlaying) "Pause" else "Play")
            }
            Button(onClick = { playbackSpeed = if (playbackSpeed >= 2f) 0.25f else playbackSpeed * 2f }) {
                Text("${playbackSpeed}x")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TestFiles.availableReplays().forEach { [label, assetPath] ->
                Button(
                    onClick = {
                        selectedReplay = label to assetPath

                        isPlaying = false
                    }
                ) {
                    Text(label, fontSize = 12.sp)
                }
            }
        }

        //time slider
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            TimeText { currentTime.doubleValue }
            Slider(
                state = sliderState,
                onValueChange = { newValue ->
                    sliderState.value = newValue
                    currentTime.doubleValue = newValue.toDouble() * maxTime

                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        //current time display
        PlaybackTimeText({ currentTime.doubleValue }, maxTime)


    }
}

@Composable
private fun TimeText(currentTime: () -> Double) {
    Text(
        text = formatTime(currentTime()) ,
        fontSize = 16.sp,
        color = Color.White
    )
}

@Composable
private fun PlaybackTimeText(currentTime: () -> Double, maxTime: Double) {
    Text(
        text = "Time: ${formatTime(currentTime())} / ${formatTime(maxTime)}",
        fontSize = 14.sp,
        color = Color.White.copy(alpha = 0.7f),
        modifier = Modifier.padding(16.dp)
    )
}

private fun DrawScope.drawObjects(
    frame: List<DrawableObject>,
    replayTimeline: ReplayTimeline,
    playfield: Playfield,
    textMeasurer: TextMeasurer,
    canvasWidth: Double,
    canvasHeight: Double,
    colors: List<RgbColor>,
    sliderPathCacheMap: MutableMap<DrawableSlider, SliderPathSegmentProvider>,
    time: () -> Double
) {
    val circleRadiusPx = playfield.circleRadiusPx
    val t = time()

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

private fun formatTime(ms: Double): String {
    val totalSeconds = (ms / 1000).toLong()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val millis = (ms % 1000).toLong()
    return String.format(Locale.ROOT, "%02d:%02d.%03d", minutes, seconds, millis)
}