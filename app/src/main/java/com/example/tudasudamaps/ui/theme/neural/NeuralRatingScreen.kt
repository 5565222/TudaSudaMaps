package com.example.tudasudamaps.ui.theme.neural

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.DigitRecognizer
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.TsuBlue
import com.example.tudasudamaps.ui.theme.TsuWhite
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val GRID_SIZE = 50

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeuralRatingScreen(
    placeId: Int,
    placeName: String,
    appState: AppState,
    onBack: () -> Unit,
    onRatingSubmitted: () -> Unit,
    paddingValues: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val scope = remember { CoroutineScope(Dispatchers.Main) }
    val isDarkTheme = MaterialTheme.colorScheme.background == Color(0xFF0D1B2E)
    val drawingColor = if (isDarkTheme) Color.White else Color.Black
    val backgroundColor = if (isDarkTheme) Color.Black else Color.White
    val gridColor = if (isDarkTheme) Color.DarkGray else Color.LightGray

    var pixels by remember { mutableStateOf(Array(GRID_SIZE) { BooleanArray(GRID_SIZE) }) }
    var recognizedDigit by remember { mutableIntStateOf(-1) }
    val recognizer = remember { DigitRecognizer(context) }

    var lastX by remember { mutableIntStateOf(-1) }
    var lastY by remember { mutableIntStateOf(-1) }
    var recognizeJob by remember { mutableStateOf<Job?>(null) }

    fun setPixel(x: Int, y: Int) {
        if (x in 0 until GRID_SIZE && y in 0 until GRID_SIZE && !pixels[y][x]) {
            val newPixels = Array(GRID_SIZE) { row ->
                if (row == y) pixels[row].copyOf().also { it[x] = true } else pixels[row]
            }
            pixels = newPixels
        }
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int) {
        var x = x0;
        var y = y0
        val dx = kotlin.math.abs(x1 - x0);
        val dy = kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1;
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        while (true) {
            setPixel(x, y)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy; x += sx
            }
            if (e2 < dx) {
                err += dx; y += sy
            }
        }
    }

    fun clearCanvas() {
        pixels = Array(GRID_SIZE) { BooleanArray(GRID_SIZE) }
        recognizedDigit = -1
        lastX = -1; lastY = -1
        recognizeJob?.cancel()
    }

    fun triggerRecognition() {
        recognizeJob?.cancel()
        recognizeJob = scope.launch(Dispatchers.Default) {
            delay(50)
            val input = (0 until GRID_SIZE).flatMap { y ->
                (0 until GRID_SIZE).map { x -> if (pixels[y][x]) 1 else 0 }
            }
            val result = recognizer.predict(input)
            kotlinx.coroutines.withContext(Dispatchers.Main) { recognizedDigit = result }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.neural_rating_title, placeName.take(20)),
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.neural_rating_instruction_full),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(R.string.neural_rating_range_full),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.dp, TsuBlue, RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cellW = size.width / GRID_SIZE
                            val cellH = size.height / GRID_SIZE
                            val x = (offset.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                            val y = (offset.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)
                            setPixel(x, y); lastX = x; lastY = y; triggerRecognition()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val cellW = size.width / GRID_SIZE;
                                val cellH = size.height / GRID_SIZE
                                val x = (offset.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                                val y = (offset.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)
                                setPixel(x, y); lastX = x; lastY = y
                            },
                            onDrag = { change, _ ->
                                val cellW = size.width / GRID_SIZE;
                                val cellH = size.height / GRID_SIZE
                                val x =
                                    (change.position.x / cellW).toInt().coerceIn(0, GRID_SIZE - 1)
                                val y =
                                    (change.position.y / cellH).toInt().coerceIn(0, GRID_SIZE - 1)
                                if (lastX != -1 && lastY != -1) drawLine(lastX, lastY, x, y)
                                setPixel(x, y); lastX = x; lastY = y; triggerRecognition()
                            },
                            onDragEnd = { lastX = -1; lastY = -1 }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = size.width / GRID_SIZE;
                    val cellH = size.height / GRID_SIZE
                    drawRect(color = backgroundColor, topLeft = Offset.Zero, size = size)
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.neural_rating_recognized, recognizedDigit),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(TsuWhite, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (recognizedDigit >= 0) "$recognizedDigit/10" else "?/10",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (recognizedDigit in 0..9) {
                        appState.ratePlace(placeId, recognizedDigit.toFloat()); onRatingSubmitted()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = recognizedDigit in 0..9,
                colors = ButtonDefaults.buttonColors(containerColor = TsuBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Star, null, tint = TsuWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.neural_rating_submit))
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { clearCanvas() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.neural_clear))
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.back))
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}