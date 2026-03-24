package com.example.tudasudamaps.ui.theme.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.map.MapLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MapScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mapLoader = remember { MapLoader(context) }
    val coroutineScope = rememberCoroutineScope()

    var mapLoaded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var mapMatrix by remember { mutableStateOf<Array<IntArray>?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    fun loadMap() {
        coroutineScope.launch {
            isLoading = true
            error = null
            withContext(Dispatchers.IO) {
                try {
                    val success = mapLoader.loadMap("tomsk_marked.csv")
                    withContext(Dispatchers.Main) {
                        if (success) {
                            mapMatrix = mapLoader.getMapMatrix()
                            mapLoaded = true
                        } else {
                            error = "Не удалось загрузить карту"
                        }
                        isLoading = false
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        error = "Ошибка загрузки: ${e.message}"
                        isLoading = false
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Карта Томска",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Масштабируй двумя пальцами",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Загрузка карты...")
                        }
                    }
                }
                error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = error ?: "Ошибка",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { loadMap() }) {
                                Text("Повторить")
                            }
                        }
                    }
                }
                mapLoaded && mapMatrix != null -> {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { centroid, pan, zoom, _ ->

                                    val oldScale = scale
                                    val newScale = (scale * zoom).coerceIn(0.5f, 5f)

                                    if (newScale != oldScale) {

                                        val focalX = centroid.x
                                        val focalY = centroid.y

                                        val relativeX = (focalX - offsetX) / oldScale
                                        val relativeY = (focalY - offsetY) / oldScale

                                        scale = newScale

                                        offsetX = focalX - relativeX * newScale
                                        offsetY = focalY - relativeY * newScale
                                    } else {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    }
                                }
                            }
                    ) {
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        val mapWidth = mapLoader.width
                        val mapHeight = mapLoader.height

                        if (mapWidth > 0 && mapHeight > 0) {
                            val cellWidth = canvasWidth / mapWidth * scale
                            val cellHeight = canvasHeight / mapHeight * scale

                            translate(offsetX, offsetY) {
                                val startX = maxOf(0, ((-offsetX) / cellWidth).toInt())
                                val endX = minOf(mapWidth - 1, ((canvasWidth - offsetX) / cellWidth).toInt() + 1)
                                val startY = maxOf(0, ((-offsetY) / cellHeight).toInt())
                                val endY = minOf(mapHeight - 1, ((canvasHeight - offsetY) / cellHeight).toInt() + 1)

                                for (y in startY..endY) {
                                    for (x in startX..endX) {
                                        val value = mapMatrix!![y][x]
                                        val color = Color(mapLoader.getColorForValue(value))

                                        drawRect(
                                            color = color,
                                            topLeft = Offset(x * cellWidth, y * cellHeight),
                                            size = androidx.compose.ui.geometry.Size(cellWidth, cellHeight)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Сбросить масштаб")
            }

            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) {
                Text("Назад")
            }
        }
    }
}