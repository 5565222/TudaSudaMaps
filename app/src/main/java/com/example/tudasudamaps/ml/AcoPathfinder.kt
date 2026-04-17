package com.example.tudasudamaps.ml

import kotlin.math.pow
import kotlin.random.Random

object AcoPathfinder {

    fun findRoute(
        grid: Array<BooleanArray>,
        points: Array<Pair<Int, Int>>
    ): Pair<IntArray, List<List<Pair<Int, Int>>>> {
        val len = points.size
        val pheromones = Array(len) { FloatArray(len) { 0.2f } }
        val matrix = Array(len) { FloatArray(len) }
        val b = 4
        val q = 4
        var bestRoute = IntArray(len) { it }
        var bestCost = Float.MAX_VALUE

        for (i in 0 until len) {
            for (j in i + 1 until len) {
                val dist = AStarPathfinder.findPath(
                    grid,
                    points[i].first, points[i].second,
                    points[j].first, points[j].second
                ).second
                matrix[i][j] = dist
                matrix[j][i] = dist
            }
        }

        for (i in 0 until 1000) {
            val pheromones2 = Array(len) { FloatArray(len) { 0.0f } }
            for (k in 0 until len) {
                var current = 0
                var pathLength = 0.0f
                val visited = BooleanArray(len) { false }
                val route = mutableListOf(0)
                for (step in 0 until len - 1) {
                    visited[current] = true
                    val random = Random.nextFloat()
                    var s = 0.0f
                    val probs = FloatArray(len) { 0.0f }
                    for (j in 0 until len) {
                        if (visited[j]) continue
                        val d = matrix[current][j]
                        if (d <= 0f || d == Float.MAX_VALUE) continue
                        probs[j] = (100f / d).pow(b) * pheromones[current][j]
                        s += probs[j]
                    }
                    var way = -1
                    if (s > 0f) {
                        val threshold = random * s
                        var cumul = 0f
                        for (j in 0 until len) {
                            if (visited[j]) continue
                            cumul += probs[j]
                            if (cumul >= threshold) {
                                way = j
                                break
                            }
                        }
                    }
                    if (way == -1) {
                        for (j in 0 until len) {
                            if (!visited[j]) {
                                way = j
                                break
                            }
                        }
                    }
                    route.add(way)
                    pathLength += matrix[current][way]
                    current = way
                }
                if (pathLength < bestCost) {
                    bestCost = pathLength
                    bestRoute = route.toIntArray()
                }
                val delta = q / pathLength
                for (step in 0 until route.size - 1) {
                    val aa = route[step]
                    val bb = route[step + 1]
                    pheromones2[aa][bb] += delta
                    pheromones2[bb][aa] += delta
                }
            }
            for (ii in 0 until len) {
                for (jj in ii + 1 until len) {
                    pheromones[ii][jj] /= 2
                    pheromones[ii][jj] += pheromones2[ii][jj]
                    pheromones[jj][ii] = pheromones[ii][jj]
                }
            }
        }

        val fullPath = mutableListOf<List<Pair<Int, Int>>>()
        for (step in 0 until bestRoute.size - 1) {
            val a = bestRoute[step]
            val bb = bestRoute[step + 1]
            val path = AStarPathfinder.findPath(
                grid,
                points[a].first, points[a].second,
                points[bb].first, points[bb].second
            ).first
            fullPath.add(path)
        }
        return Pair(bestRoute, fullPath)
    }
}