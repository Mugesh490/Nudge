package com.calmtodo.app.domain.voice

import com.calmtodo.app.domain.model.Task
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

sealed interface VoiceIntent {
    data class CreateTask(val rawText: String) : VoiceIntent
    data class MarkTaskDone(val targetQuery: String) : VoiceIntent
}

data class FuzzyMatchResult(
    val task: Task,
    val score: Double
)

/**
 * Pure Kotlin voice command classifier and fuzzy matcher for commands like:
 * - "Mark pay electricity bill as read"
 * - "Complete buy groceries"
 * - "Finish dentist appointment"
 * - Otherwise treated as a natural-language task creation command.
 */
object FuzzyTaskMatcher {

    private val completePatterns = listOf(
        Regex("""(?i)^(?:please\s+)?mark\s+(.+?)\s+(?:as\s+)?(?:done|read|complete|completed|finished)\.?$"""),
        Regex("""(?i)^(?:please\s+)?(?:complete|finish|check\s+off|close|done\s+with)\s+(.+?)\.?$"""),
        Regex("""(?i)^(?:set|tick)\s+(.+?)\s+(?:as\s+)?(?:done|read|complete|completed)\.?$"""),
        // Tamil completion patterns (script + transliterated)
        Regex("""^(.+?)\s+(?:முடிந்தது|முடித்துவிட்டேன்|முடிச்சிட்டேன்|முடி|முடிந்துவிட்டது)\.?$"""),
        Regex("""(?i)^(.+?)\s+(?:mudinjuchu|mudichitten|mudinthathu|mudinjudhu)\.?$""")
    )

    private val stopWords = setOf("the", "a", "an", "my", "to", "task", "reminder", "for", "of", "பணி")

    fun classifyIntent(transcript: String): VoiceIntent {
        val trimmed = transcript.trim()
        for (pattern in completePatterns) {
            val match = pattern.find(trimmed)
            if (match != null) {
                val query = match.groupValues[1].trim()
                if (query.isNotEmpty()) {
                    return VoiceIntent.MarkTaskDone(query)
                }
            }
        }
        return VoiceIntent.CreateTask(trimmed)
    }

    fun findBestMatch(
        query: String,
        candidates: List<Task>,
        minScore: Double = 0.45
    ): FuzzyMatchResult? {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return null

        val queryTokens = tokenize(normQuery)
        var best: FuzzyMatchResult? = null

        for (task in candidates) {
            if (task.isCompleted) continue
            val normTitle = normalize(task.title)
            if (normTitle.isEmpty()) continue

            val score = computeScore(normQuery, queryTokens, normTitle, tokenize(normTitle))
            if (score >= minScore && (best == null || score > best.score)) {
                best = FuzzyMatchResult(task, score)
            }
        }
        return best
    }

    internal fun computeScore(
        normQuery: String,
        queryTokens: Set<String>,
        normTitle: String,
        titleTokens: Set<String>
    ): Double {
        if (normQuery == normTitle) return 1.0
        if (normTitle.contains(normQuery) || normQuery.contains(normTitle)) {
            val ratio = min(normQuery.length, normTitle.length).toDouble() /
                max(normQuery.length, normTitle.length).toDouble()
            return 0.72 + (0.25 * ratio)
        }

        val tokenScore = if (queryTokens.isNotEmpty() && titleTokens.isNotEmpty()) {
            val intersection = queryTokens.intersect(titleTokens).size.toDouble()
            val recall = intersection / queryTokens.size.toDouble()
            val jaccard = intersection / queryTokens.union(titleTokens).size.toDouble()
            (recall * 0.7) + (jaccard * 0.3)
        } else 0.0

        val editDistance = levenshtein(normQuery, normTitle)
        val maxLen = max(normQuery.length, normTitle.length).coerceAtLeast(1)
        val charSimilarity = 1.0 - (editDistance.toDouble() / maxLen.toDouble())

        return max(tokenScore, charSimilarity)
    }

    private fun normalize(text: String): String =
        text.lowercase(Locale.US)
            .replace(Regex("""[^\p{L}\p{M}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun tokenize(normalized: String): Set<String> =
        normalized.split(" ")
            .filter { it.isNotBlank() && it !in stopWords }
            .toSet()

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
