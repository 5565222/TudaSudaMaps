package com.example.tudasudamaps.ui.theme.clustering

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.AStarPathfinder
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.state.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

private data class MapData(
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

private fun isBlocked(r: Int, g: Int, b: Int): Boolean {
    if (g > r + 15 && g > b + 15 && g > 140) return true
    if (b > r + 20 && b > 150) return true
    if (r > 140 && r > g * 2.0 && r > b * 2.0) return true
    if (r in 151..231 && g in 141..221 && b in 131..214 && abs(r - g) < 22 && abs(g - b) < 22) return true
    return false
}

private enum class DistanceMetric {
    EUCLIDEAN,
    ASTAR
}

private val clusterColors = listOf(
    Color(0xFFE53935),
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFFFF9800),
    Color(0xFF9C27B0),
    Color(0xFF00BCD4),
    Color(0xFFFFEB3B),
    Color(0xFF795548),
    Color(0xFF607D8B),
    Color(0xFFE91E63),
    Color(0xFF3F51B5),
    Color(0xFF009688),
    Color(0xFFFF5722),
    Color(0xFF673AB7),
    Color(0xFF8BC34A)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClusteringScreen(
    appState: AppState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mapData by remember { mutableStateOf<MapData?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var distanceMetric by remember { mutableStateOf(DistanceMetric.EUCLIDEAN) }
    var thresholdDistance by remember { mutableFloatStateOf(300f) }
    var clusters by remember { mutableStateOf<List<List<FoodPlace>>>(emptyList()) }
    var clusterAssignments by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var isCalculating by remember { mutableStateOf(false) }
    var showClusters by remember { mutableStateOf(false) }

    val places = appState.places

    LaunchedEffect(Unit) {
        mapData = withContext(Dispatchers.IO) { loadMap(context) }
    }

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

    fun clampOffset(ox: Float, oy: Float, s: Float, md: MapData): Pair<Float, Float> {
        if (boxSize == IntSize.Zero) return Pair(ox, oy)
        val fs = fitScale(md)
        val maxX = ((md.width * fs * s - boxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((md.height * fs * s - boxSize.height) / 2f).coerceAtLeast(0f)
        return Pair(ox.coerceIn(-maxX, maxX), oy.coerceIn(-maxY, maxY))
    }

    fun euclideanDistance(a: FoodPlace, b: FoodPlace): Float {
        val dx = (a.x - b.x).toFloat()
        val dy = (a.y - b.y).toFloat()
        return sqrt(dx * dx + dy * dy)
    }

    suspend fun astarDistance(a: FoodPlace, b: FoodPlace, md: MapData): Float {
        return withContext(Dispatchers.Default) {
            val result = AStarPathfinder.findPath(md.walkable, a.x, a.y, b.x, b.y)
            if (result.second == Float.MAX_VALUE) {
                euclideanDistance(a, b) * 2.5f
            } else {
                result.second
            }
        }
    }

    suspend fun calculateDistanceMatrix(places: List<FoodPlace>, md: MapData): Array<FloatArray> {
        val n = places.size
        val matrix = Array(n) { FloatArray(n) { Float.MAX_VALUE } }
        for (i in 0 until n) {
            matrix[i][i] = 0f
            for (j in i + 1 until n) {
                val dist = when (distanceMetric) {
                    DistanceMetric.EUCLIDEAN -> euclideanDistance(places[i], places[j])
                    DistanceMetric.ASTAR -> astarDistance(places[i], places[j], md)
                }
                matrix[i][j] = dist
                matrix[j][i] = dist
            }
        }
        return matrix
    }

    fun hierarchicalClustering(matrix: Array<FloatArray>, threshold: Float): List<List<Int>> {
        val n = matrix.size
        if (n == 0) return emptyList()
        if (n == 1) return listOf(listOf(0))

        val visited = BooleanArray(n)
        val clusters = mutableListOf<MutableList<Int>>()

        for (i in 0 until n) {
            if (visited[i]) continue

            val cluster = mutableListOf(i)
            visited[i] = true

            var changed = true
            while (changed) {
                changed = false
                for (j in 0 until n) {
                    if (visited[j]) continue
                    val minDist = cluster.minOf { matrix[it][j] }
                    if (minDist <= threshold) {
                        cluster.add(j)
                        visited[j] = true
                        changed = true
                    }
                }
            }

            clusters.add(cluster)
        }

        return clusters
    }

    fun runClustering(md: MapData) {
        isCalculating = true
        scope.launch {
            val matrix = calculateDistanceMatrix(places, md)
            val clusterIndices = hierarchicalClustering(matrix, thresholdDistance)

            val placeClusters = clusterIndices.map { cluster ->
                cluster.map { idx -> places[idx] }
            }

            val assignments = mutableMapOf<Int, Int>()
            clusterIndices.forEachIndexed { clusterId, indices ->
                indices.forEach { idx ->
                    assignments[places[idx].id] = clusterId
                }
            }

            clusters = placeClusters
            clusterAssignments = assignments
            showClusters = true
            isCalculating = false
        }
    }

    fun DrawScope.drawClusterRegion(cluster: List<FoodPlace>, color: Color, md: MapData) {
        if (cluster.isEmpty()) return

        val padding = when (cluster.size) {
            1 -> 150
            2 -> 130
            3 -> 110
            else -> 80
        }

        val allX = cluster.map { it.x }
        val allY = cluster.map { it.y }
        val minX = (allX.minOrNull() ?: 0) - padding
        val maxX = (allX.maxOrNull() ?: md.width) + padding
        val minY = (allY.minOrNull() ?: 0) - padding
        val maxY = (allY.maxOrNull() ?: md.height) + padding

        val bounds = mutableListOf<Pair<Int, Int>>()
        val steps = 12

        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = minX + ((maxX - minX) * t).toInt()
            bounds.add(Pair(x.coerceIn(0, md.width), minY.coerceIn(0, md.height)))
        }
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val y = minY + ((maxY - minY) * t).toInt()
            bounds.add(Pair(maxX.coerceIn(0, md.width), y.coerceIn(0, md.height)))
        }
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = maxX - ((maxX - minX) * t).toInt()
            bounds.add(Pair(x.coerceIn(0, md.width), maxY.coerceIn(0, md.height)))
        }
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val y = maxY - ((maxY - minY) * t).toInt()
            bounds.add(Pair(minX.coerceIn(0, md.width), y.coerceIn(0, md.height)))
        }

        val path = Path()
        var first = true

        bounds.forEach { point ->
            val screen = mapToScreen(point.first, point.second, md)
            if (first) {
                path.moveTo(screen.x, screen.y)
                first = false
            } else {
                path.lineTo(screen.x, screen.y)
            }
        }
        path.close()

        drawPath(
            path = path,
            color = color.copy(alpha = 0.12f),
            style = androidx.compose.ui.graphics.drawscope.Fill
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.5f)
        )
    }

    fun DrawScope.drawPlace(place: FoodPlace, md: MapData, color: Color) {
        val pos = mapToScreen(place.x, place.y, md)
        val r = (10f * scale).coerceAtLeast(8f)
        drawCircle(color = Color.Black, radius = r + 2f, center = pos)
        drawCircle(color = color, radius = r, center = pos)
        drawCircle(color = color.copy(alpha = 0.5f), radius = r - 3f, center = pos)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.clustering_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { distanceMetric = DistanceMetric.EUCLIDEAN },
                    modifier = Modifier.weight(1f),
                    enabled = !isCalculating
                ) {
                    Text(stringResource(R.string.clustering_euclidean), fontSize = 12.sp)
                }
                Button(
                    onClick = { distanceMetric = DistanceMetric.ASTAR },
                    modifier = Modifier.weight(1f),
                    enabled = !isCalculating
                ) {
                    Text(stringResource(R.string.clustering_astar), fontSize = 12.sp)
                }
            }

            Text(
                text = stringResource(R.string.clustering_threshold, thresholdDistance.toInt()),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Slider(
                value = thresholdDistance,
                onValueChange = { thresholdDistance = it },
                valueRange = 100f..800f,
                modifier = Modifier.padding(horizontal = 16.dp),
                enabled = !isCalculating
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        mapData?.let { md ->
                            runClustering(md)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isCalculating && mapData != null
                ) {
                    Text(
                        if (isCalculating) stringResource(R.string.clustering_calculating) else stringResource(
                            R.string.clustering_clusterize
                        )
                    )
                }
                Button(
                    onClick = {
                        showClusters = false
                        clusters = emptyList()
                        clusterAssignments = emptyMap()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isCalculating
                ) {
                    Text(stringResource(R.string.clustering_reset))
                }
            }

            if (clusters.isNotEmpty() && showClusters) {
                Text(
                    text = stringResource(R.string.clustering_found, clusters.size),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(
                        R.string.clustering_metric,
                        if (distanceMetric == DistanceMetric.EUCLIDEAN) {
                            stringResource(R.string.clustering_metric_euclidean)
                        } else {
                            stringResource(R.string.clustering_metric_astar)
                        }
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                        if (showClusters && clusters.isNotEmpty()) {
                            clusters.forEachIndexed { index, cluster ->
                                drawClusterRegion(
                                    cluster = cluster,
                                    color = clusterColors[index % clusterColors.size],
                                    md = md
                                )
                            }
                        }

                        places.forEach { place ->
                            val clusterId = clusterAssignments[place.id] ?: -1
                            val color = if (showClusters && clusterId >= 0) {
                                clusterColors[clusterId % clusterColors.size]
                            } else {
                                Color(0xFF1976D2)
                            }

                            drawPlace(
                                place = place,
                                md = md,
                                color = color
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}