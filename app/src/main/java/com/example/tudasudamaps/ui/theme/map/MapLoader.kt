package com.example.tudasudamaps.map

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MapLoader(private val context: Context) {

    private var mapMatrix: Array<IntArray>? = null
    var width: Int = 0
    var height: Int = 0

    suspend fun loadMap(fileName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.assets.open(fileName)
            val reader = BufferedReader(InputStreamReader(inputStream))

            val rows = mutableListOf<IntArray>()
            var line: String?
            var rowCount = 0

            while (reader.readLine().also { line = it } != null && rowCount < 2000) {
                val values = line!!.split(",").mapNotNull { it.toIntOrNull() }.toIntArray()
                if (values.isNotEmpty()) {
                    if (width == 0) width = values.size
                    rows.add(values)
                    rowCount++
                }
            }
            reader.close()

            if (rows.isNotEmpty()) {
                height = rows.size
                if (width > 1000) width = 1000
                mapMatrix = rows.map { row ->
                    if (row.size > width) row.copyOf(width) else row
                }.toTypedArray()
                return@withContext true
            }
            return@withContext false
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        }
    }

    fun getValue(x: Int, y: Int): Int {
        return mapMatrix?.getOrNull(y)?.getOrNull(x) ?: 0
    }

    fun getMapMatrix(): Array<IntArray>? = mapMatrix

    fun getColorForValue(value: Int): Int {
        return when (value) {
            0 -> 0xFFF2EFE9.toInt()
            1 -> 0xFFD9D0C9.toInt()
            2 -> 0xFFF7C59F.toInt()
            3 -> 0xFFFFFFFF.toInt()
            4 -> 0xFFAAD6A0.toInt()
            5 -> 0xFFAAD3DF.toInt()
            6 -> 0xFFEEE8D5.toInt()
            7 -> 0xFFC0392B.toInt()
            else -> 0xFFF2EFE9.toInt()
        }
    }

    fun getDescriptionForValue(value: Int): String {
        return when (value) {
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
    }
}