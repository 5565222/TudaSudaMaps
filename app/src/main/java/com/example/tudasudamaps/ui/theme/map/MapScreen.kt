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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.AStarPathfinder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.LinkedList

private fun colorToDescription(pixel: Int): String = when (pixel) {
    0xFFF2EFE9.toInt() -> "Фон"
    0xFFD9D0C9.toInt() -> "Здание"
    0xFFF7C59F.toInt() -> "Автомобильная дорога"
    0xFFFFFFFF.toInt() -> "Тротуар"
    0xFFAAD6A0.toInt() -> "Растительность"
    0xFFAAD3DF.toInt() -> "Вода"
    0xFFEEE8D5.toInt() -> "Парковка / площадь"
    0xFFC0392B.toInt() -> "Помеченное здание"
    else -> "Неизвестно"
}

private class MapData(
    val pixels: IntArray,
    val walkable: Array<BooleanArray>,
    val width: Int,
    val height: Int
)

private fun loadMap(context: Context): MapData {
    val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.tomsk_marked)
    val w = bmp.width
    val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    bmp.recycle()
    val walkable = Array(h) { y ->
        BooleanArray(w) { x -> (pixels[y * w + x] == 0xFFFFFFFF.toInt())}
    }
    return MapData(pixels, walkable, w, h)
}

private fun snapToNearestWalkable(
    mx: Int, my: Int,
    walkable: Array<BooleanArray>
): Pair<Int, Int> {
    val h = walkable.size
    val w = walkable[0].size
    val clampedX = mx.coerceIn(0, w - 1)
    val clampedY = my.coerceIn(0, h - 1)

    if (walkable[clampedY][clampedX]) return Pair(clampedX, clampedY)

    val visited = Array(h) { BooleanArray(w) }
    val queue = LinkedList<Pair<Int, Int>>()
    queue.add(Pair(clampedX, clampedY))
    visited[clampedY][clampedX] = true

    while (queue.isNotEmpty()) {
        val (cx, cy) = queue.poll()
        for (dy in -1..1) {
            for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val nx = cx + dx
                val ny = cy + dy
                if (nx !in 0 until w || ny !in 0 until h) continue
                if (visited[ny][nx]) continue
                visited[ny][nx] = true
                if (walkable[ny][nx]) return Pair(nx, ny)
                queue.add(Pair(nx, ny))
            }
        }
    }
    return Pair(clampedX, clampedY)
}
private enum class TapMode { SET_START, SET_END }

@Composable
fun MapScreen(
    onBack: () -> Unit,
    targetX: Int = -1,
    targetY: Int = -1
) {
    val context = LocalContext.current

    var mapData by remember { mutableStateOf<MapData?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var tapInfo by remember { mutableStateOf("Загрузка карты…") }
    var tapMode by remember { mutableStateOf(TapMode.SET_START) }
    var startPoint by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var endPoint by remember { mutableStateOf<Pair<Int, Int>?>(
        if (targetX >= 0 && targetY >= 0) Pair(targetX, targetY) else null
    ) }
    var pathPoints by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var isCalculating by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { loadMap(context) }
        mapData = loaded
        if (targetX >= 0 && targetY >= 0) {
            val snapped = withContext(Dispatchers.Default) {
                snapToNearestWalkable(targetX, targetY, loaded.walkable)
            }
            endPoint = snapped
            tapInfo = "Финиш задан. Тапните старт на карте"
            tapMode = TapMode.SET_START
        } else {
            tapInfo = "Тапните старт на карте"
        }
    }

    LaunchedEffect(startPoint, endPoint) {
        val data = mapData ?: return@LaunchedEffect
        val s = startPoint ?: return@LaunchedEffect
        val e = endPoint ?: return@LaunchedEffect
        isCalculating = true
        pathPoints = withContext(Dispatchers.Default) {
            AStarPathfinder.findPath(data.walkable, s.first, s.second, e.first, e.second)
        }
        isCalculating = false
        tapInfo = if (pathPoints.isEmpty())
            "Путь не найден (${s.first},${s.second})→(${e.first},${e.second})"
        else
            "Путь: ${pathPoints.size/2} шагов, примерно ${pathPoints.size/4} секунд"
    }

    fun clampOffset(x: Float, y: Float, s: Float): Pair<Float, Float> {
        if (boxSize == IntSize.Zero || mapData == null) return Pair(x, y)
        val md = mapData!!
        val fitScale = minOf(
            boxSize.width.toFloat() / md.width,
            boxSize.height.toFloat() / md.height
        )
        val rw = md.width * fitScale * s
        val rh = md.height * fitScale * s
        val maxX = ((rw - boxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((rh - boxSize.height) / 2f).coerceAtLeast(0f)
        return Pair(x.coerceIn(-maxX, maxX), y.coerceIn(-maxY, maxY))
    }

    fun screenToMap(tap: Offset, md: MapData): Pair<Int, Int>? {
        if (boxSize == IntSize.Zero) return null
        val fitScale = minOf(
            boxSize.width.toFloat() / md.width,
            boxSize.height.toFloat() / md.height
        )
        val renderedW = md.width * fitScale
        val renderedH = md.height * fitScale
        val imgLeft = (boxSize.width - renderedW) / 2f
        val imgTop = (boxSize.height - renderedH) / 2f
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        val localX = (tap.x - offsetX - cx) / scale + cx
        val localY = (tap.y - offsetY - cy) / scale + cy
        val mapX = ((localX - imgLeft) / fitScale).toInt()
        val mapY = ((localY - imgTop) / fitScale).toInt()
        return if (mapX in 0 until md.width && mapY in 0 until md.height)
            Pair(mapX, mapY) else null
    }

    fun mapToScreen(mx: Int, my: Int, md: MapData): Offset {
        if (boxSize == IntSize.Zero) return Offset.Zero
        val fitScale = minOf(
            boxSize.width.toFloat() / md.width,
            boxSize.height.toFloat() / md.height
        )
        val renderedW = md.width * fitScale
        val renderedH = md.height * fitScale
        val imgLeft = (boxSize.width - renderedW) / 2f
        val imgTop = (boxSize.height - renderedH) / 2f
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        val screenX = (mx * fitScale + imgLeft - cx) * scale + cx + offsetX
        val screenY = (my * fitScale + imgTop - cy) * scale + cy + offsetY
        return Offset(screenX, screenY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 32.dp)
    ) {
        Text(
            text = "Карта Томска",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = tapMode == TapMode.SET_START,
                onClick = { tapMode = TapMode.SET_START },
                label = { Text("Старт") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = tapMode == TapMode.SET_END,
                onClick = { tapMode = TapMode.SET_END },
                label = { Text("Финиш") },
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = if (isCalculating) "Вычисляем маршрут…" else tapInfo,
            fontSize = 13.sp,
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
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(1f, 10f)
                        val cx = boxSize.width / 2f
                        val cy = boxSize.height / 2f
                        val ratio = newScale / oldScale
                        val newX = (centroid.x - cx) -
                                ((centroid.x - cx) - offsetX) * ratio + pan.x
                        val newY = (centroid.y - cy) -
                                ((centroid.y - cy) - offsetY) * ratio + pan.y
                        scale = newScale
                        val (cx2, cy2) = clampOffset(newX, newY, newScale)
                        offsetX = cx2
                        offsetY = cy2
                    }
                }
                .pointerInput(boxSize) {
                    detectTapGestures { tap ->
                        val md = mapData ?: return@detectTapGestures
                        val (mx, my) = screenToMap(tap, md)
                            ?: return@detectTapGestures
                        val desc = colorToDescription(md.pixels[my * md.width + mx])
                        val snapped = snapToNearestWalkable(mx, my, md.walkable)

                        when (tapMode) {
                            TapMode.SET_START -> {
                                startPoint = snapped
                                tapInfo = "Старт: (${snapped.first},${snapped.second}) — $desc"
                                tapMode = TapMode.SET_END
                            }
                            TapMode.SET_END -> {
                                endPoint = snapped
                                tapInfo = "Финиш: (${snapped.first},${snapped.second}) — $desc"
                                tapMode = TapMode.SET_START
                            }
                        }
                    }
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.tomsk_marked),
                contentDescription = "Карта Томска",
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
                    if (pathPoints.size >= 2) {
                        val pts = pathPoints.map { (x, y) -> mapToScreen(x, y, md) }
                        for (i in 0 until pts.size - 1) {
                            drawLine(
                                color = Color(0xFF1A3A6B),
                                start = pts[i],
                                end = pts[i + 1],
                                strokeWidth = 4f * scale.coerceAtLeast(1f)
                            )
                        }
                    }
                    startPoint?.let { (x, y) ->
                        val pos = mapToScreen(x, y, md)
                        val r = 10f * scale.coerceAtLeast(1f)
                        drawCircle(Color(0xFF4CAF50), radius = r, center = pos)
                        drawCircle(Color.White, radius = r, center = pos, style = Stroke(2f))
                    }
                    endPoint?.let { (x, y) ->
                        val pos = mapToScreen(x, y, md)
                        val r = 10f * scale.coerceAtLeast(1f)
                        drawCircle(Color(0xFFE53935), radius = r, center = pos)
                        drawCircle(Color.White, radius = r, center = pos, style = Stroke(2f))
                    }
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
                    tapInfo = "Тапните старт на карте"
                    tapMode = TapMode.SET_START
                },
                modifier = Modifier.weight(1f)
            ) { Text("Сбросить") }

            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) { Text("Назад") }
        }
    }
}