package com.example.ml

import com.example.core.Formatters
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure Kotlin two-stage categoriser:
 * 1. Keyword rules run first (normalized text, highest priority then longest match wins).
 * 2. Local TF-IDF (word 1-2 n-grams + char 3-5 n-grams) + calibrated multinomial linear model
 *    runs ONLY when no keyword matches AND calibrated probability >= 0.75.
 *    Manual corrections receive 5x training weight.
 * 3. Otherwise mark Uncategorised.
 */
class TransactionCategoriser {

    data class KeywordRule(
        val id: Long,
        val categoryId: Long,
        val normalizedKeyword: String,
        val priority: Int,
    )

    data class TrainingExample(
        val description: String,
        val categoryId: Long,
        val isManualOverride: Boolean,
    )

    data class ClassificationResult(
        val categoryId: Long?,
        val source: String, // KEYWORD, ML, UNCATEGORISED
        val confidence: Double,
        val matchedKeyword: String? = null,
    )

    data class RuleConflict(
        val keywordA: String,
        val categoryA: Long,
        val keywordB: String,
        val categoryB: Long,
        val reason: String,
    )

    private var idf: Map<String, Double> = emptyMap()
    private var weights: Map<Long, MutableMap<String, Double>> = emptyMap()
    private var bias: Map<Long, Double> = emptyMap()
    private var classIds: List<Long> = emptyList()

    val isTrained: Boolean get() = classIds.size >= 2 && weights.isNotEmpty()

    companion object {
        const val ML_CONFIDENCE_THRESHOLD = 0.75
        const val MANUAL_WEIGHT = 5.0
    }

    /**
     * Match rule engine first, then optional source category label hint, then ML fallback.
     */
    fun classify(
        description: String,
        rules: List<KeywordRule>,
        sourceCategoryId: Long? = null,
    ): ClassificationResult {
        val normDesc = Formatters.normalizeText(description)
        val matched = matchKeywordRule(normDesc, rules)
        if (matched != null) {
            return ClassificationResult(
                categoryId = matched.categoryId,
                source = "KEYWORD",
                confidence = 0.98,
                matchedKeyword = matched.normalizedKeyword,
            )
        }
        if (sourceCategoryId != null) {
            return ClassificationResult(
                categoryId = sourceCategoryId,
                source = "KEYWORD",
                confidence = 0.85,
                matchedKeyword = "bank_label",
            )
        }
        val mlPrediction = predictMl(normDesc)
        if (mlPrediction != null && mlPrediction.second >= ML_CONFIDENCE_THRESHOLD) {
            return ClassificationResult(
                categoryId = mlPrediction.first,
                source = "ML",
                confidence = mlPrediction.second,
            )
        }
        return ClassificationResult(
            categoryId = null,
            source = "UNCATEGORISED",
            confidence = mlPrediction?.second ?: 0.0,
        )
    }

    fun matchKeywordRule(normDesc: String, rules: List<KeywordRule>): KeywordRule? {
        if (normDesc.isEmpty()) return null
        return rules
            .filter { it.normalizedKeyword.isNotEmpty() && normDesc.contains(it.normalizedKeyword) }
            .sortedWith(compareByDescending<KeywordRule> { it.priority }.thenByDescending { it.normalizedKeyword.length })
            .firstOrNull()
    }

    fun detectRuleConflicts(rules: List<KeywordRule>): List<RuleConflict> {
        val conflicts = mutableListOf<RuleConflict>()
        for (i in rules.indices) {
            for (j in i + 1 until rules.size) {
                val a = rules[i]
                val b = rules[j]
                if (a.categoryId == b.categoryId) continue
                when {
                    a.normalizedKeyword == b.normalizedKeyword -> {
                        conflicts.add(RuleConflict(a.normalizedKeyword, a.categoryId, b.normalizedKeyword, b.categoryId, "Exact duplicate keyword"))
                    }
                    a.normalizedKeyword.contains(b.normalizedKeyword) && b.priority >= a.priority -> {
                        conflicts.add(RuleConflict(a.normalizedKeyword, a.categoryId, b.normalizedKeyword, b.categoryId, "Shorter rule '${b.normalizedKeyword}' has >= priority"))
                    }
                    b.normalizedKeyword.contains(a.normalizedKeyword) && a.priority >= b.priority -> {
                        conflicts.add(RuleConflict(a.normalizedKeyword, a.categoryId, b.normalizedKeyword, b.categoryId, "Shorter rule '${a.normalizedKeyword}' has >= priority"))
                    }
                }
            }
        }
        return conflicts.take(25)
    }

    /**
     * Train on-device TF-IDF (word 1-2 + char 3-5) linear softmax classifier with L2 regularization.
     * Manual corrections receive 5x sample weight.
     */
    @Synchronized
    fun train(examples: List<TrainingExample>) {
        if (examples.size < 4) {
            classIds = emptyList()
            return
        }
        val distinctClasses = examples.map { it.categoryId }.distinct()
        if (distinctClasses.size < 2) {
            classIds = emptyList()
            return
        }

        // Build document frequencies
        val docFreq = mutableMapOf<String, Int>()
        val extracted = examples.map { ex ->
            val feats = extractNgrams(Formatters.normalizeText(ex.description))
            feats.keys.forEach { k -> docFreq[k] = (docFreq[k] ?: 0) + 1 }
            Triple(feats, ex.categoryId, if (ex.isManualOverride) MANUAL_WEIGHT else 1.0)
        }

        val nDocs = examples.size.toDouble()
        val newIdf = docFreq.mapValues { (_, df) ->
            ln((1.0 + nDocs) / (1.0 + df)) + 1.0
        }

        val vectors = extracted.map { (feats, catId, weight) ->
            val vec = feats.mapValues { (k, tf) -> tf * (newIdf[k] ?: 1.0) }
            val norm = sqrt(vec.values.sumOf { it * it }).coerceAtLeast(1e-9)
            Triple(vec.mapValues { it.value / norm }, catId, weight)
        }

        val newWeights = distinctClasses.associateWith { mutableMapOf<String, Double>() }
        val newBias = distinctClasses.associateWith { 0.0 }.toMutableMap()

        val lr = 0.25
        val reg = 0.002
        val epochs = 18

        repeat(epochs) {
            for ((vec, targetClass, sampleWeight) in vectors) {
                val scores = distinctClasses.associateWith { c ->
                    val w = newWeights[c]!!
                    var s = newBias[c] ?: 0.0
                    for ((k, v) in vec) {
                        s += (w[k] ?: 0.0) * v
                    }
                    s
                }
                val probs = softmax(scores)
                for (c in distinctClasses) {
                    val y = if (c == targetClass) 1.0 else 0.0
                    val grad = (probs[c]!! - y) * sampleWeight
                    val w = newWeights[c]!!
                    newBias[c] = (newBias[c] ?: 0.0) - lr * grad
                    for ((k, v) in vec) {
                        val old = w[k] ?: 0.0
                        w[k] = old - lr * (grad * v + reg * old)
                    }
                }
            }
        }

        idf = newIdf
        weights = newWeights
        bias = newBias
        classIds = distinctClasses
    }

    @Synchronized
    fun predictMl(normDesc: String): Pair<Long, Double>? {
        if (!isTrained || normDesc.isEmpty()) return null
        val feats = extractNgrams(normDesc)
        val rawVec = feats.mapNotNull { (k, tf) ->
            idf[k]?.let { k to (tf * it) }
        }.toMap()
        if (rawVec.isEmpty()) return null
        val norm = sqrt(rawVec.values.sumOf { it * it }).coerceAtLeast(1e-9)
        val vec = rawVec.mapValues { it.value / norm }

        val scores = classIds.associateWith { c ->
            val w = weights[c] ?: return@associateWith 0.0
            var s = bias[c] ?: 0.0
            for ((k, v) in vec) {
                s += (w[k] ?: 0.0) * v
            }
            s
        }
        val probs = softmax(scores)
        val best = probs.maxByOrNull { it.value } ?: return null
        return best.key to best.value
    }

    private fun extractNgrams(text: String): Map<String, Double> {
        val counts = mutableMapOf<String, Double>()
        val tokens = text.split(" ").filter { it.length >= 2 }
        // Word unigrams & bigrams
        for (i in tokens.indices) {
            val u = "w:${tokens[i]}"
            counts[u] = (counts[u] ?: 0.0) + 1.0
            if (i + 1 < tokens.size) {
                val b = "wb:${tokens[i]}_${tokens[i + 1]}"
                counts[b] = (counts[b] ?: 0.0) + 1.0
            }
        }
        // Character 3-5 n-grams (capped for speed)
        val compact = text.replace(" ", "_").take(42)
        for (n in 3..5) {
            if (compact.length < n) continue
            for (i in 0..compact.length - n) {
                val g = "c:${compact.substring(i, i + n)}"
                counts[g] = (counts[g] ?: 0.0) + 0.35
            }
        }
        return counts
    }

    private fun softmax(scores: Map<Long, Double>): Map<Long, Double> {
        val maxScore = scores.values.maxOrNull() ?: 0.0
        val exps = scores.mapValues { exp(max(-30.0, it.value - maxScore)) }
        val sum = exps.values.sum().coerceAtLeast(1e-12)
        return exps.mapValues { it.value / sum }
    }
}
