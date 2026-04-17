package com.example.tudasudamaps.ml

import java.util.PriorityQueue

object AStarPathfinder {

    fun findPath(
        grid: Array<BooleanArray>,
        startX: Int, startY: Int,
        endX: Int, endY: Int
    ): Pair<List<Pair<Int, Int>>, Float> {
        val width = grid[0].size
        val height = grid.size

        if (startX !in 0 until width || startY !in 0 until height) return Pair(emptyList(), Float.MAX_VALUE)
        if (endX !in 0 until width || endY !in 0 until height) return Pair(emptyList(), Float.MAX_VALUE)
        if (!grid[startY][startX] || !grid[endY][endX]) return Pair(emptyList(), Float.MAX_VALUE)

        val startId = startY * width + startX
        val endId = endY * width + endX

        val dist = FloatArray(width * height) { Float.MAX_VALUE }
        val visited = BooleanArray(width * height)
        val cameFrom = IntArray(width * height) { -1 }

        dist[startId] = 0f

        data class Node(val id: Int, val f: Float)
        val queue = PriorityQueue<Node>(compareBy { it.f })
        queue.add(Node(startId, 0f))

        val ex = endId % width
        val ey = endId / width

        while (queue.isNotEmpty()) {
            val node = queue.poll() ?: break
            val current = node.id
            if (current == endId) break
            if (visited[current]) continue
            visited[current] = true

            val cx = current % width
            val cy = current / width

            for (i in -1..1) {
                for (j in -1..1) {
                    if (i == 0 && j == 0) continue
                    val nx = cx + i
                    val ny = cy + j
                    if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue
                    if (!grid[ny][nx]) continue

                    val neighborId = ny * width + nx
                    val cost = if (i != 0 && j != 0) 1.4142135f else 1.0f
                    val newDist = dist[current] + cost

                    if (newDist < dist[neighborId]) {
                        dist[neighborId] = newDist
                        cameFrom[neighborId] = current
                        val dx = (nx - ex).toDouble()
                        val dy = (ny - ey).toDouble()
                        val h = kotlin.math.sqrt(dx * dx + dy * dy).toFloat()
                        queue.add(Node(neighborId, newDist + h))
                    }
                }
            }
        }

        if (cameFrom[endId] == -1 && startId != endId) return Pair(emptyList(), Float.MAX_VALUE)

        val path = mutableListOf<Pair<Int, Int>>()
        var step = endId
        while (step != -1) {
            path.add(Pair(step % width, step / width))
            step = cameFrom[step]
        }
        return Pair(path.reversed(), dist[endId])
    }
}