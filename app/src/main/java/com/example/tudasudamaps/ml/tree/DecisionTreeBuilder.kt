package com.example.tudasudamaps.ml.tree

import kotlin.math.log2

object DecisionTreeBuilder {

    fun parseCsv(csv: String): Pair<List<DataSample>, List<DiningFeature>> {
        val lines = csv.trim().lines().filter { it.isNotBlank() }
        if (lines.size < 2) return Pair(emptyList(), emptyList())

        val headers = lines.first().split(",").map { it.trim() }
        val featureNames = headers.dropLast(1)

        val samples = lines.drop(1).mapNotNull { line ->
            val values = line.split(",").map { it.trim() }
            if (values.size == headers.size) {
                val features = featureNames.zip(values.dropLast(1)).toMap()
                DataSample(features, values.last())
            } else null
        }

        val diningFeatures = featureNames.map { featureName ->
            val uniqueValues = samples.mapNotNull { it.features[featureName] }.distinct()
            val options = uniqueValues.map { DiningOption(it, it) }
            DiningFeature(featureName, featureName, options)
        }

        return Pair(samples, diningFeatures)
    }

    fun buildTree(
        samples: List<DataSample>,
        features: List<String>,
        depth: Int = 0,
        maxDepth: Int = 10,
        minSamples: Int = 1
    ): TreeNode {
        if (samples.isEmpty()) return TreeNode.Leaf("Неизвестно", 0)

        val labelCounts = samples.groupingBy { it.label }.eachCount()
        val majorityLabel = labelCounts.maxByOrNull { it.value }!!.key

        if (labelCounts.size == 1 || features.isEmpty() || depth >= maxDepth || samples.size <= minSamples) {
            return TreeNode.Leaf(majorityLabel, samples.size)
        }

        val parentEntropy = entropy(samples)
        val bestFeature = features.maxByOrNull { feature ->
            informationGain(samples, feature, parentEntropy)
        } ?: return TreeNode.Leaf(majorityLabel, samples.size)

        if (informationGain(samples, bestFeature, parentEntropy) <= 0.0) {
            return TreeNode.Leaf(majorityLabel, samples.size)
        }

        val remainingFeatures = features - bestFeature
        val valueGroups = samples.groupBy { it.features[bestFeature] ?: "?" }

        val children = valueGroups.mapValues { (_, subset) ->
            buildTree(subset, remainingFeatures, depth + 1, maxDepth, minSamples)
        }

        return TreeNode.Split(bestFeature, children, majorityLabel)
    }

    fun predict(node: TreeNode, features: Map<String, String>): PredictionResult {
        val path = mutableListOf<Pair<String, String>>()
        return predictStep(node, features, path)
    }

    private fun predictStep(
        node: TreeNode,
        features: Map<String, String>,
        path: MutableList<Pair<String, String>>
    ): PredictionResult {
        return when (node) {
            is TreeNode.Leaf -> PredictionResult(node.label, path.toList())
            is TreeNode.Split -> {
                val value = features[node.feature] ?: "?"
                path.add(Pair(node.feature, value))
                val child = node.children[value]
                if (child != null) {
                    predictStep(child, features, path)
                } else {
                    PredictionResult(node.defaultLabel, path.toList())
                }
            }
        }
    }

    private fun entropy(samples: List<DataSample>): Double {
        if (samples.isEmpty()) return 0.0
        val total = samples.size.toDouble()
        return samples.groupingBy { it.label }.eachCount().values
            .filter { it > 0 }
            .sumOf { count ->
                val p = count / total
                -p * log2(p)
            }
    }

    private fun informationGain(
        samples: List<DataSample>,
        feature: String,
        parentEntropy: Double
    ): Double {
        val total = samples.size.toDouble()
        val weightedChild = samples.groupBy { it.features[feature] ?: "?" }
            .values
            .sumOf { subset -> (subset.size / total) * entropy(subset) }
        return parentEntropy - weightedChild
    }
}