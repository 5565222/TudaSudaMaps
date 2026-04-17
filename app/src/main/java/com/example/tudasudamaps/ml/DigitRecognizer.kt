package com.example.tudasudamaps.ml

import android.content.Context

class DigitRecognizer(private val context: Context) {

    private val w0: List<List<Double>> by lazy { loadWeights("W0.txt") }
    private val b0: List<Double> by lazy { loadBiases("b0.txt") }
    private val w1: List<List<Double>> by lazy { loadWeights("W1.txt") }
    private val b1: List<Double> by lazy { loadBiases("b1.txt") }
    private val w2: List<List<Double>> by lazy { loadWeights("W2.txt") }
    private val b2: List<Double> by lazy { loadBiases("b2.txt") }

    private fun loadWeights(name: String): List<List<Double>> =
        context.assets.open(name).bufferedReader().use { reader ->
            reader.readLines()
                .filter { it.isNotBlank() }
                .map { line -> line.trim().split(" ").map { it.toDouble() } }
        }

    private fun loadBiases(name: String): List<Double> =
        context.assets.open(name).bufferedReader().use { reader ->
            reader.readLines()
                .filter { it.isNotBlank() }
                .map { it.trim().toDouble() }
        }

    private fun layerForward(
        input: List<Double>,
        weights: List<List<Double>>,
        biases: List<Double>,
        relu: Boolean
    ): List<Double> = weights.indices.map { i ->
        val z = input.zip(weights[i]).sumOf { (x, w) -> x * w } + biases[i]
        if (relu) maxOf(0.0, z) else z
    }

    fun predict(pixels: List<Int>): Int {
        val x = pixels.map { it.toDouble() }
        val h0 = layerForward(x, w0, b0, relu = true)
        val h1 = layerForward(h0, w1, b1, relu = true)
        val h2 = layerForward(h1, w2, b2, relu = false)
        return h2.indices.maxByOrNull { h2[it] } ?: 0
    }
}