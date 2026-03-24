package com.example.tudasudamaps.ui.theme.neural

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.ml.DigitRecognizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val GRID_SIZE = 50

@Composable
fun NeuralScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val isDarkTheme = MaterialTheme.colorScheme.background == Color(0xFF0D1B2E)
    val drawingColor = if (isDarkTheme) Color.White else Color.Black
    val backgroundColor = if (isDarkTheme) Color.Black else Color.White
    val gridColor = if (isDarkTheme) Color.DarkGray else Color.LightGray

    var pixels by remember {
        mutableStateOf(Array(GRID_SIZE) { BooleanArray(GRID_SIZE) })
    }
    var recognizedDigit by remember { mutableIntStateOf(-1) }
    val recognizer = remember { DigitRecognizer(context) }

    var lastX by remember { mutableIntStateOf(-1) }
    var lastY by remember { mutableIntStateOf(-1) }

    var recognizeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val scope = remember { CoroutineScope(Dispatchers.Main) }

    fun setPixel(x: Int, y: Int) {
        if (x in 0 until GRID_SIZE && y in 0 until GRID_SIZE && !pixels[y][x]) {
            val newPixels = Array(GRID_SIZE) { row ->
                if (row == y) {
                    pixels[row].copyOf().also { it[x] = true }
                } else {
                    pixels[row]
                }
            }
            pixels = newPixels
        }
    }

    fun drawLineBresenham(x0: Int, y0: Int, x1: Int, y1: Int) {
        var x = x0
        var y = y0
        val dx = kotlin.math.abs(x1 - x0)
        val dy = kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy

        while (true) {
            setPixel(x, y)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                x += sx
            }
            if (e2 < dx) {
                err += dx
                y += sy
            }
        }
    }

    fun clearCanvas() {
        pixels = Array(GRID_SIZE) { BooleanArray(GRID_SIZE) }
        recognizedDigit = -1
        lastX = -1
        lastY = -1
        recognizeJob?.cancel()
    }

    fun triggerRecognition() {
        recognizeJob?.cancel()
        recognizeJob = scope.launch {
            delay(200)
            val floatPixels = Array(GRID_SIZE) { y ->
                FloatArray(GRID_SIZE) { x -> if (pixels[y][x]) 1.0f else 0.0f }
            }
            val bitmap = Bitmap.createBitmap(GRID_SIZE, GRID_SIZE, Bitmap.Config.ARGB_8888)
            for (y in 0 until GRID_SIZE) {
                for (x in 0 until GRID_SIZE) {
                    val color = if (pixels[y][x]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    bitmap.setPixel(x, y, color)
                }
            }
            val result = recognizer.predict(bitmap)
            recognizedDigit = result
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Нарисуй цифру",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Рисуй пальцем на сетке 50×50",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val cellW = size.width / GRID_SIZE
                        val cellH = size.height / GRID_SIZE
                        val x = (offset.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                        val y = (offset.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)
                        setPixel(x, y)
                        lastX = x
                        lastY = y
                        triggerRecognition()
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val cellW = size.width / GRID_SIZE
                            val cellH = size.height / GRID_SIZE
                            val x = (offset.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                            val y = (offset.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)
                            setPixel(x, y)
                            lastX = x
                            lastY = y
                        },
                        onDrag = { change, _ ->
                            val cellW = size.width / GRID_SIZE
                            val cellH = size.height / GRID_SIZE
                            val x = (change.position.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                            val y = (change.position.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)

                            if (lastX != -1 && lastY != -1) {
                                drawLineBresenham(lastX, lastY, x, y)
                            }
                            setPixel(x, y)
                            lastX = x
                            lastY = y
                            triggerRecognition()
                        },
                        onDragEnd = {
                            lastX = -1
                            lastY = -1
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / GRID_SIZE
                val cellH = size.height / GRID_SIZE

                drawRect(
                    color = backgroundColor,
                    topLeft = Offset.Zero,
                    size = size
                )

                for (y in 0 until GRID_SIZE) {
                    for (x in 0 until GRID_SIZE) {
                        if (pixels[y][x]) {
                            drawRect(
                                color = drawingColor,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = androidx.compose.ui.geometry.Size(cellW, cellH)
                            )
                        }
                    }
                }

                for (i in 0..GRID_SIZE step 5) {
                    drawLine(
                        color = gridColor,
                        start = Offset(i * cellW, 0f),
                        end = Offset(i * cellW, size.height),
                        strokeWidth = 0.5f
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, i * cellH),
                        end = Offset(size.width, i * cellH),
                        strokeWidth = 0.5f
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (recognizedDigit != -1) {
            Text(
                text = "Распознана цифра: $recognizedDigit",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    recognizeJob?.cancel()
                    val floatPixels = Array(GRID_SIZE) { y ->
                        FloatArray(GRID_SIZE) { x -> if (pixels[y][x]) 1.0f else 0.0f }
                    }
                    val bitmap = Bitmap.createBitmap(GRID_SIZE, GRID_SIZE, Bitmap.Config.ARGB_8888)
                    for (y in 0 until GRID_SIZE) {
                        for (x in 0 until GRID_SIZE) {
                            val color = if (pixels[y][x]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                            bitmap.setPixel(x, y, color)
                        }
                    }
                    val result = recognizer.predict(bitmap)
                    recognizedDigit = result
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Распознать")
            }

            OutlinedButton(
                onClick = { clearCanvas() },
                modifier = Modifier.weight(1f)
            ) {
                Text("Очистить")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Назад")
        }
    }
}