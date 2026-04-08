package com.example.tudasudamaps.ml.tree

data class DataSample(
    val features: Map<String, String>,
    val label: String
)

sealed class TreeNode {
    data class Leaf(val label: String, val count: Int) : TreeNode()
    data class Split(
        val feature: String,
        val children: Map<String, TreeNode>,
        val defaultLabel: String
    ) : TreeNode()
}

data class PredictionResult(
    val label: String,
    val path: List<Pair<String, String>>
)

data class DiningOption(
    val key: String,
    val label: String
)

data class DiningFeature(
    val key: String,
    val label: String,
    val options: List<DiningOption>
)