package com.example.tudasudamaps.ui.theme.map

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.AStarPathfinder
import com.example.tudasudamaps.state.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.LinkedList

private const val METERS_PER_PIXEL = 1f
private const val WALK_SPEED_MPS = 1.389f

private fun isBlocked(r: Int, g: Int, b: Int): Boolean {
    if (g > r + 15 && g > b + 15 && g > 140) return true
    if (b > r + 20 && b > 150) return true
    if (r > 140 && r > g * 2.0 && r > b * 2.0) return true
    if (r in 151..231 && g in 141..221 && b in 131..214
        && kotlin.math.abs(r - g) < 22 && kotlin.math.abs(g - b) < 22
    ) return true
    return false
}

private fun formatTime(pathPixels: Int, context: Context): String {
    val meters = pathPixels * METERS_PER_PIXEL
    val seconds = (meters / WALK_SPEED_MPS).toInt()
    val secStr = context.getString(R.string.seconds_short)
    val minStr = context.getString(R.string.minutes_short)
    return if (seconds < 60) {
        "~$seconds $secStr"
    } else {
        "~${seconds / 60} $minStr ${seconds % 60} $secStr"
    }
}

private fun colorToDescription(r: Int, g: Int, b: Int, context: Context): String {
    return when {
        g > r + 15 && g > b + 15 && g > 140 -> context.getString(R.string.map_vegetation)
        b > r + 20 && b > 150 -> context.getString(R.string.map_water)
        r > 140 && r > g * 2.0 && r > b * 2.0 -> context.getString(R.string.map_marked_building)
        r in 151..231 && g in 141..221 && b in 131..214
                && kotlin.math.abs(r - g) < 22 && kotlin.math.abs(g - b) < 22 -> context.getString(R.string.map_building)

        r > 220 && g in 140..210 && b < 180 && r - b > 50 -> context.getString(R.string.map_road)
        else -> context.getString(R.string.map_sidewalk)
    }
}

private class MapData(
    val pixels: IntArray,
    val walkable: Array<BooleanArray>,
    val width: Int,
    val height: Int
)

private fun loadMap(context: Context): MapData {
    val options = BitmapFactory.Options().apply { inScaled = false }
    val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.tomsk_marked, options)
    val w = bmp.width
    val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    bmp.recycle()
    val walkable = Array(h) { y ->
        BooleanArray(w) { x ->
            val p = pixels[y * w + x]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            !isBlocked(r, g, b)
        }
    }
    return MapData(pixels, walkable, w, h)
}

private fun snapToNearestWalkable(mx: Int, my: Int, walkable: Array<BooleanArray>): Pair<Int, Int> {
    val h = walkable.size
    val w = walkable[0].size
    val cx = mx.coerceIn(0, w - 1)
    val cy = my.coerceIn(0, h - 1)
    if (walkable[cy][cx]) return Pair(cx, cy)
    val visited = Array(h) { BooleanArray(w) }
    val queue = LinkedList<Pair<Int, Int>>()
    queue.add(Pair(cx, cy))
    visited[cy][cx] = true
    while (queue.isNotEmpty()) {
        val (qx, qy) = queue.poll()
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0) continue
            val nx = qx + dx
            val ny = qy + dy
            if (nx !in 0 until w || ny !in 0 until h || visited[ny][nx]) continue
            visited[ny][nx] = true
            if (walkable[ny][nx]) return Pair(nx, ny)
            queue.add(Pair(nx, ny))
        }
    }
    return Pair(cx, cy)
}

private enum class TapMode { SET_START, SET_END, SET_USER }

private val segmentColors = listOf(
    Color(0xFF1A3A6B),
    Color(0xFFE53935),
    Color(0xFF4CAF50),
    Color(0xFFFF9800),
    Color(0xFF9C27B0)
)

@Composable
fun MapScreen(
    appState: AppState,
    onBack: () -> Unit,
    targetX: Int = -1,
    targetY: Int = -1,
    waypointsX: List<Int> = emptyList(),
    waypointsY: List<Int> = emptyList()
) {
    val context = LocalContext.current
    val isMultiRoute = waypointsX.isNotEmpty() && waypointsX.size == waypointsY.size

    var mapData by remember { mutableStateOf<MapData?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val initialTapInfo = stringResource(R.string.map_loading)
    var tapInfo by remember { mutableStateOf(initialTapInfo) }

    var tapMode by remember { mutableStateOf(TapMode.SET_START) }
    var startPoint by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var endPoint by remember {
        mutableStateOf<Pair<Int, Int>?>(
            if (targetX >= 0 && targetY >= 0) Pair(targetX, targetY) else null
        )
    }
    var pathPoints by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var multiPathPoints by remember { mutableStateOf<List<List<Pair<Int, Int>>>>(emptyList()) }
    var snappedWaypoints by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var isCalculating by remember { mutableStateOf(false) }

    val effectiveStart = startPoint ?: appState.userPosition?.let { Pair(it.x, it.y) }

    fun fitScale(md: MapData): Float {
        if (boxSize == IntSize.Zero) return 1f
        val scaleX = boxSize.width.toFloat() / md.width
        val scaleY = boxSize.height.toFloat() / md.height
        return minOf(scaleX, scaleY)
    }

    fun mapToScreen(mx: Int, my: Int, md: MapData): Offset {
        val fs = fitScale(md)
        val imgLeft = (boxSize.width - md.width * fs) / 2f
        val imgTop = (boxSize.height - md.height * fs) / 2f
        val rawX = imgLeft + mx * fs
        val rawY = imgTop + my * fs
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        return Offset(
            (rawX - cx) * scale + cx + offsetX,
            (rawY - cy) * scale + cy + offsetY
        )
    }

    fun screenToMap(tap: Offset, md: MapData): Pair<Int, Int>? {
        val fs = fitScale(md)
        val imgLeft = (boxSize.width - md.width * fs) / 2f
        val imgTop = (boxSize.height - md.height * fs) / 2f
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        val rawX = (tap.x - offsetX - cx) / scale + cx
        val rawY = (tap.y - offsetY - cy) / scale + cy
        val mapX = ((rawX - imgLeft) / fs).toInt()
        val mapY = ((rawY - imgTop) / fs).toInt()
        return if (mapX in 0 until md.width && mapY in 0 until md.height)
            Pair(mapX, mapY) else null
    }

    fun clampOffset(ox: Float, oy: Float, s: Float, md: MapData): Pair<Float, Float> {
        if (boxSize == IntSize.Zero) return Pair(ox, oy)
        val fs = fitScale(md)
        val maxX = ((md.width * fs * s - boxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((md.height * fs * s - boxSize.height) / 2f).coerceAtLeast(0f)
        return Pair(ox.coerceIn(-maxX, maxX), oy.coerceIn(-maxY, maxY))
    }

    fun DrawScope.buildAndDrawPath(
        points: List<Pair<Int, Int>>,
        md: MapData,
        color: Color,
        strokePx: Float
    ) {
        if (points.size < 2) return
        val path = Path()
        val first = mapToScreen(points[0].first, points[0].second, md)
        path.moveTo(first.x, first.y)
        for (i in 1 until points.size) {
            val pt = mapToScreen(points[i].first, points[i].second, md)
            path.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = path, color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    fun DrawScope.drawMarker(point: Pair<Int, Int>, md: MapData, color: Color) {
        val pos = mapToScreen(point.first, point.second, md)
        val r = (10f * scale).coerceAtLeast(8f)
        drawCircle(color, radius = r, center = pos)
        drawCircle(Color.White, radius = r, center = pos, style = Stroke(width = 2.5f))
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { loadMap(context) }
        mapData = loaded
        val userSet = appState.userPosition != null
        when {
            isMultiRoute -> {
                tapInfo = context.getString(R.string.map_route_building)
                tapMode = if (userSet) TapMode.SET_END else TapMode.SET_START
            }

            targetX >= 0 && targetY >= 0 -> {
                val snapped = withContext(Dispatchers.Default) {
                    snapToNearestWalkable(targetX, targetY, loaded.walkable)
                }
                endPoint = snapped
                if (userSet) {
                    tapInfo = context.getString(R.string.map_route_from_you)
                    tapMode = TapMode.SET_END
                } else {
                    tapInfo = context.getString(R.string.map_finish_set_tap_start)
                    tapMode = TapMode.SET_START
                }
            }

            else -> {
                if (userSet) {
                    tapInfo = context.getString(R.string.map_your_place_set_tap_finish)
                    tapMode = TapMode.SET_END
                } else {
                    tapInfo = context.getString(R.string.map_tap_start)
                    tapMode = TapMode.SET_START
                }
            }
        }
    }

    LaunchedEffect(effectiveStart, endPoint, mapData) {
        if (isMultiRoute) return@LaunchedEffect
        val data = mapData ?: return@LaunchedEffect
        val rawS = effectiveStart ?: return@LaunchedEffect
        val e = endPoint ?: return@LaunchedEffect
        isCalculating = true

        val s = withContext(Dispatchers.Default) {
            snapToNearestWalkable(rawS.first, rawS.second, data.walkable)
        }

        val result = withContext(Dispatchers.Default) {
            AStarPathfinder.findPath(data.walkable, s.first, s.second, e.first, e.second)
        }
        pathPoints = result.first
        isCalculating = false
        if (pathPoints.isNotEmpty()) {
            val timeStr = formatTime(pathPoints.size, context)
            tapInfo = context.getString(R.string.map_route_built_with_time).replace("%s", timeStr)
        }
    }

    LaunchedEffect(waypointsX, waypointsY, mapData) {
        if (!isMultiRoute) return@LaunchedEffect
        val data = mapData ?: return@LaunchedEffect
        snappedWaypoints = withContext(Dispatchers.Default) {
            waypointsX.zip(waypointsY).map { (wx, wy) ->
                snapToNearestWalkable(wx, wy, data.walkable)
            }
        }
    }

    LaunchedEffect(effectiveStart, snappedWaypoints, mapData) {
        if (!isMultiRoute) return@LaunchedEffect
        val data = mapData ?: return@LaunchedEffect
        val rawS = effectiveStart ?: return@LaunchedEffect
        if (snappedWaypoints.isEmpty()) return@LaunchedEffect

        val s = withContext(Dispatchers.Default) {
            snapToNearestWalkable(rawS.first, rawS.second, data.walkable)
        }

        isCalculating = true
        val allPoints = listOf(s) + snappedWaypoints
        val segments = mutableListOf<List<Pair<Int, Int>>>()
        var anyFailed = false
        for (i in 0 until allPoints.size - 1) {
            val seg = withContext(Dispatchers.Default) {
                AStarPathfinder.findPath(
                    data.walkable,
                    allPoints[i].first, allPoints[i].second,
                    allPoints[i + 1].first, allPoints[i + 1].second
                ).first
            }
            if (seg.isEmpty()) anyFailed = true
            segments.add(seg)
        }
        multiPathPoints = segments
        isCalculating = false
        val totalSteps = segments.sumOf { it.size }
        tapInfo = if (!anyFailed) {
            val timeStr = formatTime(totalSteps, context)
            context.getString(R.string.map_route_built_multi).replace("%s", timeStr)
        } else {
            context.getString(R.string.map_route_partial)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 32.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            }
            Text(
                text = stringResource(R.string.map_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (!isMultiRoute) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tapMode == TapMode.SET_START,
                    onClick = { tapMode = TapMode.SET_START },
                    label = { Text(stringResource(R.string.map_start_label)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = tapMode == TapMode.SET_END,
                    onClick = { tapMode = TapMode.SET_END },
                    label = { Text(stringResource(R.string.map_finish_label)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = tapMode == TapMode.SET_USER,
                    onClick = { tapMode = TapMode.SET_USER },
                    label = { Text(stringResource(R.string.map_my_place_label)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = if (isCalculating) stringResource(R.string.map_calculating) else tapInfo,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { boxSize = it }
                .graphicsLayer { clip = true }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val md = mapData ?: return@detectTransformGestures
                        val newScale = (scale * zoom).coerceIn(1f, 10f)
                        val newOffX = offsetX * (newScale / scale) + pan.x
                        val newOffY = offsetY * (newScale / scale) + pan.y
                        scale = newScale
                        val (cx, cy) = clampOffset(newOffX, newOffY, newScale, md)
                        offsetX = cx
                        offsetY = cy
                    }
                }
                .pointerInput(boxSize) {
                    detectTapGestures { tap ->
                        val md = mapData ?: return@detectTapGestures
                        val (mx, my) = screenToMap(tap, md) ?: return@detectTapGestures

                        val p = md.pixels[my * md.width + mx]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        val desc = colorToDescription(r, g, b, context)
                        val snapped = snapToNearestWalkable(mx, my, md.walkable)

                        if (isMultiRoute) {
                            startPoint = snapped
                            tapInfo = context.getString(R.string.map_start_redefined)
                        } else {
                            when (tapMode) {
                                TapMode.SET_START -> {
                                    startPoint = snapped
                                    tapInfo = context.getString(R.string.map_start_with_desc)
                                        .replace("%s", desc)
                                    tapMode = TapMode.SET_END
                                }

                                TapMode.SET_END -> {
                                    endPoint = snapped
                                    tapInfo = context.getString(R.string.map_finish_with_desc)
                                        .replace("%s", desc)
                                    tapMode = TapMode.SET_START
                                }

                                TapMode.SET_USER -> {
                                    appState.updateUserPosition(snapped.first, snapped.second)
                                    tapInfo = context.getString(R.string.map_place_marked)
                                }
                            }
                        }
                    }
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.tomsk_marked),
                contentDescription = stringResource(R.string.map_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
            )

            val md = mapData
            if (md != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = (6f * scale).coerceAtLeast(4f)

                    if (isMultiRoute) {
                        multiPathPoints.forEachIndexed { index, points ->
                            buildAndDrawPath(
                                points,
                                md,
                                segmentColors[index % segmentColors.size],
                                strokeW
                            )
                        }
                        snappedWaypoints.forEachIndexed { index, pt ->
                            drawMarker(pt, md, segmentColors[(index + 1) % segmentColors.size])
                        }
                    } else {
                        buildAndDrawPath(pathPoints, md, Color(0xFF1A3A6B), strokeW)
                        endPoint?.let { drawMarker(it, md, Color(0xFFE53935)) }
                    }

                    effectiveStart?.let { drawMarker(it, md, Color(0xFF4CAF50)) }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scale = 1f; offsetX = 0f; offsetY = 0f
                    startPoint = null; endPoint = null
                    pathPoints = emptyList()
                    multiPathPoints = emptyList()
                    tapInfo = if (appState.userPosition != null) {
                        context.getString(R.string.map_your_place_set_tap_finish)
                    } else {
                        context.getString(R.string.map_tap_start)
                    }
                    tapMode =
                        if (appState.userPosition != null) TapMode.SET_END else TapMode.SET_START
                },
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.map_button_reset)) }

            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) { Text(stringResource(R.string.map_button_back)) }
        }
    }
}
