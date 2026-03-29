    package com.example.tudasudamaps.ui.theme.map

import android.content.Context
import android.graphics.BitmapFactory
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

private fun valueToDescription(value: Int): String = when (value) {
    0 -> "Фон"
    1 -> "Здание"
    2 -> "Автомобильная дорога"
    3 -> "Тротуар"
    4 -> "Растительность"
    5 -> "Вода"
    6 -> "Парковка/площадь"
    7 -> "Помеченное здание"
    else -> "Неизвестно"
}

private fun colorToValue(pixel: Int): Int = when (pixel) {
    0xFFF2EFE9.toInt() -> 0
    0xFFD9D0C9.toInt() -> 1
    0xFFF7C59F.toInt() -> 2
    0xFFFFFFFF.toInt() -> 3
    0xFFAAD6A0.toInt() -> 4
    0xFFAAD3DF.toInt() -> 5
    0xFFEEE8D5.toInt() -> 6
    0xFFC0392B.toInt() -> 7
    else -> 0
}

private fun loadMapPixels(context: Context): Triple<IntArray, Int, Int> {
    val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.tomsk_marked)
    val arr = IntArray(bmp.width * bmp.height)
    bmp.getPixels(arr, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    bmp.recycle()
    return Triple(arr, bmp.width, bmp.height)
}

@Composable
fun MapScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val pixels = remember { loadMapPixels(context) }
    val (pixelArray, mapW, mapH) = pixels

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var tapInfo by remember { mutableStateOf("Нажмите на карту") }

    fun clampOffset(x: Float, y: Float, currentScale: Float): Pair<Float, Float> {
        if (boxSize == IntSize.Zero) return Pair(x, y)

        val fitScale = minOf(
            boxSize.width.toFloat() / mapW,
            boxSize.height.toFloat() / mapH
        )
        val renderedW = mapW * fitScale * currentScale
        val renderedH = mapH * fitScale * currentScale

        val maxX = ((renderedW - boxSize.width) / 2f).coerceAtLeast(0f)
        val maxY = ((renderedH - boxSize.height) / 2f).coerceAtLeast(0f)

        return Pair(x.coerceIn(-maxX, maxX), y.coerceIn(-maxY, maxY))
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

        Text(
            text = tapInfo,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { boxSize = it }
                .then(Modifier.graphicsLayer { clip = true })
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (oldScale * zoom).coerceIn(1f, 10f)

                        val cx = boxSize.width / 2f
                        val cy = boxSize.height / 2f
                        val ratio = newScale / oldScale

                        val newX = (centroid.x - cx) - ((centroid.x - cx) - offsetX) * ratio + pan.x
                        val newY = (centroid.y - cy) - ((centroid.y - cy) - offsetY) * ratio + pan.y

                        scale = newScale
                        val (clampedX, clampedY) = clampOffset(newX, newY, newScale)
                        offsetX = clampedX
                        offsetY = clampedY
                    }
                }
                .pointerInput(boxSize) {
                    detectTapGestures { tap ->
                        if (boxSize == IntSize.Zero) return@detectTapGestures

                        val fitScale = minOf(
                            boxSize.width.toFloat() / mapW,
                            boxSize.height.toFloat() / mapH
                        )
                        val renderedW = mapW * fitScale
                        val renderedH = mapH * fitScale

                        val imgLeft = (boxSize.width - renderedW) / 2f
                        val imgTop = (boxSize.height - renderedH) / 2f

                        val cx = boxSize.width / 2f
                        val cy = boxSize.height / 2f

                        val localX = (tap.x - offsetX - cx) / scale + cx
                        val localY = (tap.y - offsetY - cy) / scale + cy

                        val mapX = ((localX - imgLeft) / fitScale).toInt()
                        val mapY = ((localY - imgTop) / fitScale).toInt()

                        if (mapX in 0 until mapW && mapY in 0 until mapH) {
                            val value = colorToValue(pixelArray[mapY * mapW + mapX])
                            tapInfo = "x=$mapX, y=$mapY — ${valueToDescription(value)}"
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
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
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