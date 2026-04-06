package com.example.tudasudamaps.ml

import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.models.MapPoint
import kotlin.math.sqrt
import kotlin.random.Random

data class GeneticIteration(
    val generation: Int,
    val bestRoute: List<FoodPlace>,
    val bestDistance: Double,
    val bestTime: Double
)

fun distanceBetween(a: FoodPlace, b: FoodPlace): Double {
    val dx = (a.x - b.x).toDouble()
    val dy = (a.y - b.y).toDouble()
    return sqrt(dx * dx + dy * dy)
}

fun distanceToPoint(place: FoodPlace, point: MapPoint): Double {
    val dx = (place.x - point.x).toDouble()
    val dy = (place.y - point.y).toDouble()
    return sqrt(dx * dx + dy * dy)
}

fun pixelsToMinutes(pixels: Double, metersPerPixel: Double = 0.85): Double =
    pixels * metersPerPixel / 100.0

fun closingPenalty(place: FoodPlace): Double {
    val cal = java.util.Calendar.getInstance()
    val nowHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val nowMin = cal.get(java.util.Calendar.MINUTE)
    val nowMinutes = nowHour * 60 + nowMin

    val (openH, closeH) = place.getCurrentHours()
    val openMinutes = openH * 60
    val closeMinutes = closeH * 60

    return when {
        closeMinutes == 0 -> 100_000.0
        nowMinutes < openMinutes -> 50_000.0
        nowMinutes >= closeMinutes -> 100_000.0
        closeMinutes - nowMinutes < 60 -> 0.0
        else -> (closeMinutes - nowMinutes).toDouble() * 0.1
    }
}

object GeneticTSP {

    private const val POPULATION_SIZE = 60
    private const val ELITE_COUNT = 5
    private const val MUTATION_RATE = 0.15
    private const val METERS_PER_PIXEL = 0.85

    fun run(
        places: List<FoodPlace>,
        startPos: MapPoint? = null,
        generations: Int = 200,
        onIteration: (GeneticIteration) -> Unit
    ): List<FoodPlace> {
        if (places.isEmpty()) return emptyList()
        if (places.size == 1) {
            onIteration(GeneticIteration(0, places, 0.0, 0.0))
            return places
        }

        var population = (0 until POPULATION_SIZE).map {
            places.shuffled()
        }.toMutableList()

        var bestEver = population[0]
        var bestEverFitness = fitness(bestEver, startPos)

        for (gen in 1..generations) {
            val scored = population.map { it to fitness(it, startPos) }
                .sortedBy { it.second }

            val currentBest = scored[0].first
            val currentBestFit = scored[0].second

            if (currentBestFit < bestEverFitness) {
                bestEver = currentBest
                bestEverFitness = currentBestFit
            }

            val dist = routeDistance(bestEver, startPos)
            val minutes = pixelsToMinutes(dist, METERS_PER_PIXEL)
            onIteration(
                GeneticIteration(
                    generation = gen,
                    bestRoute = bestEver,
                    bestDistance = dist,
                    bestTime = minutes
                )
            )

            val nextGen = mutableListOf<List<FoodPlace>>()
            for (i in 0 until ELITE_COUNT) nextGen.add(scored[i].first)

            while (nextGen.size < POPULATION_SIZE) {
                val parentA = tournamentSelect(scored)
                val parentB = tournamentSelect(scored)
                var child = orderCrossover(parentA, parentB)
                if (Random.nextDouble() < MUTATION_RATE) child = mutate(child)
                nextGen.add(child)
            }
            population = nextGen
        }
        return bestEver
    }

    private fun fitness(route: List<FoodPlace>, startPos: MapPoint?): Double {
        var total = routeDistance(route, startPos)
        total += route.sumOf { closingPenalty(it) }
        return total
    }

    fun routeDistance(route: List<FoodPlace>, startPos: MapPoint? = null): Double {
        if (route.isEmpty()) return 0.0
        var d = 0.0
        if (startPos != null) {
            d += distanceToPoint(route[0], startPos)
        }
        for (i in 0 until route.size - 1) {
            d += distanceBetween(route[i], route[i + 1])
        }
        return d
    }

    private fun tournamentSelect(
        scored: List<Pair<List<FoodPlace>, Double>>,
        k: Int = 5
    ): List<FoodPlace> {
        return (0 until k)
            .map { scored[Random.nextInt(scored.size)] }
            .minByOrNull { it.second }!!
            .first
    }

    private fun orderCrossover(
        parentA: List<FoodPlace>,
        parentB: List<FoodPlace>
    ): List<FoodPlace> {
        val n = parentA.size
        val start = Random.nextInt(n)
        val end = Random.nextInt(start, n)

        val child = arrayOfNulls<FoodPlace>(n)
        for (i in start..end) child[i] = parentA[i]

        val remaining = parentB.filter { it !in child }
        var idx = 0
        for (i in 0 until n) {
            if (child[i] == null) {
                child[i] = remaining[idx++]
            }
        }
        return child.filterNotNull()
    }

    private fun mutate(route: List<FoodPlace>): List<FoodPlace> {
        val mutable = route.toMutableList()
        val i = Random.nextInt(mutable.size)
        val j = Random.nextInt(mutable.size)
        val tmp = mutable[i]; mutable[i] = mutable[j]; mutable[j] = tmp
        return mutable
    }
}