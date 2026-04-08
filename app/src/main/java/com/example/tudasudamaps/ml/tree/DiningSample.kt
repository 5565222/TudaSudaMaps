package com.example.tudasudamaps.ml.tree

data class DiningSample(
    val location: String,
    val budget: String,
    val time: String,
    val foodType: String,
    val queueTolerance: String,
    val weather: String,
    val label: String
)

fun DiningSample.toDataSample(): DataSample {
    return DataSample(
        features = mapOf(
            "Местоположение" to location,
            "Бюджет" to budget,
            "Время" to time,
            "Еда" to foodType,
            "Очередь" to queueTolerance,
            "Погода" to weather
        ),
        label = label
    )
}