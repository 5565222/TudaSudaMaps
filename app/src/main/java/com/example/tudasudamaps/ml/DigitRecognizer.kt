package com.example.tudasudamaps.ml

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.scale
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DigitRecognizer(context: Context) {

    private val interpreter: Interpreter

    init {
        val model = context.assets.open("digit_recognizer.tflite")
            .readBytes()
        val buffer = ByteBuffer.allocateDirect(model.size).apply {
            order(ByteOrder.nativeOrder())
            put(model)
        }
        interpreter = Interpreter(buffer)
    }

    fun predict(bitmap: Bitmap): Int {
        val scaled = bitmap.scale(50, 50)
        val centered = centerDigit(scaled)

        val input = ByteBuffer.allocateDirect(1 * 50 * 50 * 1 * 4).apply {
            order(ByteOrder.nativeOrder())
            for (y in 0 until 50) {
                for (x in 0 until 50) {
                    val pixel = centered[x, y] and 0xFF
                    putFloat(if (pixel < 128) 1f else 0f)
                }
            }
        }

        val output = Array(1) { FloatArray(10) }
        interpreter.run(input, output)

        return output[0].indices.maxByOrNull { output[0][it] } ?: 0
    }

    private fun centerDigit(src: Bitmap): Bitmap {
        var minX = 50; var maxX = 0; var minY = 50; var maxY = 0
        for (y in 0 until 50) for (x in 0 until 50) {
            if ((src[x, y] and 0xFF) < 128) {
                if (x < minX) minX = x; if (x > maxX) maxX = x
                if (y < minY) minY = y; if (y > maxY) maxY = y
            }
        }
        if (minX > maxX) return src

        val result = createBitmap(50, 50).also {
            it.eraseColor(android.graphics.Color.WHITE)
        }
        val crop = Bitmap.createBitmap(src, minX, minY, maxX - minX + 1, maxY - minY + 1)
        val scaled44 = crop.scale(44, 44)
        android.graphics.Canvas(result).drawBitmap(scaled44, 3f, 3f, null)
        return result
    }

    fun close() = interpreter.close()
}