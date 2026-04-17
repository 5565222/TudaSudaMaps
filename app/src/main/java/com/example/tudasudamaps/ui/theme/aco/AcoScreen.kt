package com.example.tudasudamaps.ui.theme.aco

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.graphics.nativeCanvas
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
import com.example.tudasudamaps.ml.AcoPathfinder
import com.example.tudasudamaps.state.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val METERS_PER_PIXEL = 1f
private const val WALK_SPEED_MPS = 1.389f

private val segmentColors = listOf(
    Color(0xFF1A3A6B), Color(0xFFE53935), Color(0xFF4CAF50),
    Color(0xFFFF9800), Color(0xFF9C27B0), Color(0xFF00BCD4)
)

private class AcoMapData(val walkable: Array<BooleanArray>, val width: Int, val height: Int)

private fun isBlocked(r: Int, g: Int, b: Int): Boolean {
    if (g > r + 15 && g > b + 15 && g > 140) return true
    if (b > r + 20 && b > 150) return true
    if (r > 140 && r > g * 2.0 && r > b * 2.0) return true
    if (r in 151..231 && g in 141..221 && b in 131..214 &&
        kotlin.math.abs(r - g) < 22 && kotlin.math.abs(g - b) < 22) return true
    return false
}

private fun loadAcoMap(context: Context): AcoMapData {
    val options = BitmapFactory.Options().apply { inScaled = false }
    val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.tomsk_marked, options)
    val w = bmp.width
    val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    bmp.recycle()
    return AcoMapData(Array(h) { y ->
        BooleanArray(w) { x ->
            val p = pixels[y * w + x]
            !isBlocked((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
        }
    }, w, h)
}

private fun formatTime(steps: Int): String {
    val seconds = ((steps * METERS_PER_PIXEL) / WALK_SPEED_MPS).toInt()
    return if (seconds < 60) "~$seconds сек" else "~${seconds / 60} мин ${seconds % 60} сек"
}

@Composable
fun AcoScreen(appState: AppState, paddingValues: PaddingValues, onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var mapData by remember { mutableStateOf<AcoMapData?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    var pathSegments by remember { mutableStateOf<List<List<Pair<Int, Int>>>>(emptyList()) }
    var routeOrder by remember { mutableStateOf<IntArray?>(null) }
    var isCalculating by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Выберите точки (первая — старт)") }
    var startLandmarkId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) { mapData = withContext(Dispatchers.IO) { loadAcoMap(context) } }

    fun fitScale(md: AcoMapData) = if (boxSize == IntSize.Zero) 1f else minOf(boxSize.width.toFloat() / md.width, boxSize.height.toFloat() / md.height)

    fun mapToScreen(mx: Int, my: Int, md: AcoMapData): Offset {
        val fs = fitScale(md)
        val cx = boxSize.width / 2f
        val cy = boxSize.height / 2f
        return Offset(((boxSize.width - md.width * fs) / 2f + mx * fs - cx) * scale + cx + offsetX, ((boxSize.height - md.height * fs) / 2f + my * fs - cy) * scale + cy + offsetY)
    }

    fun DrawScope.drawMarker(x: Int, y: Int, md: AcoMapData, color: Color, label: String) {
        val pos = mapToScreen(x, y, md)
        val r = (14f * scale).coerceAtLeast(12f)
        drawCircle(color, radius = r, center = pos)
        drawCircle(Color.White, radius = r, center = pos, style = Stroke(2f))
        if (label.isNotEmpty()) {
            drawContext.canvas.nativeCanvas.drawText(label, pos.x, pos.y + (10f * scale), Paint().apply {
                this.color = android.graphics.Color.WHITE; textSize = 26f * scale; textAlign = Paint.Align.CENTER; isFakeBoldText = true
            })
        }
    }

    Column(Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Text("Маршрут", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(if (isCalculating) "Считаем..." else statusText, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)

        Box(Modifier.weight(1f).onSizeChanged { boxSize = it }.graphicsLayer { clip = true }
            .pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 10f); offsetX += pan.x; offsetY += pan.y } }) {
            Image(painterResource(R.drawable.tomsk_marked), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offsetX, translationY = offsetY))
            mapData?.let { md ->
                Canvas(Modifier.fillMaxSize()) {
                    pathSegments.forEachIndexed { i, seg ->
                        val p = Path().apply {
                            val first = mapToScreen(seg[0].first, seg[0].second, md)
                            moveTo(first.x, first.y)
                            seg.drop(1).forEach { pt ->
                                val next = mapToScreen(pt.first, pt.second, md)
                                lineTo(next.x, next.y)
                            }
                        }
                        drawPath(p, segmentColors[i % segmentColors.size], style = Stroke((6f * scale).coerceAtLeast(4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    val currentSelection = appState.landmarks.filter { it.isSelected }
                    if (routeOrder != null) {
                        val sorted = currentSelection.sortedBy { if (it.id == startLandmarkId) -1 else it.id }
                        routeOrder?.forEachIndexed { visitIdx, lmIdx ->
                            val lm = sorted.getOrNull(lmIdx) ?: return@forEachIndexed
                            drawMarker(lm.x, lm.y, md, if (visitIdx == 0) Color(0xFF4CAF50) else Color(0xFF1A3A6B), (visitIdx + 1).toString())
                        }
                    } else {
                        currentSelection.forEach { drawMarker(it.x, it.y, md, if (it.id == startLandmarkId) Color(0xFF4CAF50) else Color.Gray, if (it.id == startLandmarkId) "1" else "") }
                    }
                }
            }
        }

        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 150.dp)) {
            items(appState.landmarks, key = { it.id }) { lm ->
                Card(Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(lm.isSelected, onCheckedChange = {
                            if (!lm.isSelected && startLandmarkId == null) startLandmarkId = lm.id
                            else if (lm.isSelected && startLandmarkId == lm.id) {
                                startLandmarkId = appState.landmarks.firstOrNull { it.isSelected && it.id != lm.id }?.id
                            }
                            appState.redactLandmark(lm.id)
                            pathSegments = emptyList(); routeOrder = null
                        })
                        Text(lm.name, Modifier.weight(1f), fontSize = 14.sp)
                        if (startLandmarkId == lm.id && lm.isSelected) SuggestionChip({}, { Text("старт", fontSize = 10.sp) })
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val md = mapData ?: return@Button
                coroutineScope.launch {
                    isCalculating = true
                    val selected = appState.landmarks.filter { it.isSelected }
                    val sortedPoints = selected.sortedBy { if (it.id == startLandmarkId) -1 else it.id }.map { it.x to it.y }.toTypedArray()
                    val result = withContext(Dispatchers.Default) { AcoPathfinder.findRoute(md.walkable, sortedPoints) }
                    routeOrder = result.first; pathSegments = result.second
                    statusText = "Путь: ${formatTime(result.second.sumOf { it.size })}"; isCalculating = false
                }
            }, Modifier.weight(1f), enabled = appState.landmarks.count { it.isSelected } >= 2 && !isCalculating) { Text("Старт") }
            Button({ startLandmarkId = null; appState.landmarks.filter { it.isSelected }.forEach { appState.redactLandmark(it.id) }; pathSegments = emptyList(); routeOrder = null }, Modifier.weight(1f)) { Text("Сброс") }
        }
    }
}