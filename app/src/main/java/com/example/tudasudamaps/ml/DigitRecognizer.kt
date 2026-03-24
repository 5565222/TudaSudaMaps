// ml/DigitRecognizer.kt
package com.example.tudasudamaps.ml

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

class DigitRecognizer(context: Context) {

    // Interpreter — движок который запускает нейронку
    private val interpreter: Interpreter

    // размер поля по ТЗ — 50x50 пикселей
    private val inputSize = 50

    init {
        // загружаем модель из res/raw при создании объекта
        interpreter = Interpreter(loadModelFile(context))
    }

    // загрузка .tflite файла из ресурсов
    private fun loadModelFile(context: Context): ByteBuffer {
        // открываем файл из res/raw
        val fileDescriptor = context.resources.openRawResourceFd(
            R.raw.digit_recognizer
        )
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel

        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength

        // mapReadOnly — загружаем файл в память как ByteBuffer
        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            startOffset,
            declaredLength
        )
    }

    // главный метод — принимает пиксели 50x50, возвращает цифру 0-9
    fun recognize(pixels: Array<FloatArray>): Int {
        // ByteBuffer для входных данных
        // 4 байта на каждый float * 50 * 50 пикселей
        val inputBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize)
        inputBuffer.order(ByteOrder.nativeOrder())  // порядок байт под процессор

        // заполняем буфер пикселями
        // pixels[y][x] — двумерный массив, 0.0f = белый, 1.0f = чёрный
        for (y in 0 until inputSize) {
            for (x in 0 until inputSize) {
                inputBuffer.putFloat(pixels[y][x])
            }
        }

        // выходной буфер — 10 вероятностей для цифр 0-9
        // Array(1) — батч размером 1 (одна картинка)
        val outputBuffer = Array(1) { FloatArray(10) }

        // запускаем нейронку
        interpreter.run(inputBuffer, outputBuffer)

        // outputBuffer[0] — массив из 10 вероятностей
        // indexOfMax — находим индекс максимальной вероятности
        // индекс = цифра (индекс 3 = цифра 3)
        return outputBuffer[0].indexOfMax()
    }

    // освобождаем ресурсы когда объект больше не нужен
    fun close() {
        interpreter.close()
    }
}

// extension функция на FloatArray — находит индекс максимального элемента
private fun FloatArray.indexOfMax(): Int {
    var maxIndex = 0
    var maxValue = this[0]
    for (i in 1 until size) {
        if (this[i] > maxValue) {
            maxValue = this[i]
            maxIndex = i
        }
    }
    return maxIndex
}