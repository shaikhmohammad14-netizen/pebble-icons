package com.pebble.icons.iconpack

import com.pebble.icons.data.InstalledAppInfo
import kotlin.math.max
import kotlin.math.min

enum class MatchQuality(val score: Int) {
    EXACT_COMPONENT(100),
    PACKAGE(88),
    FUZZY_LABEL(68),
}

data class IconMatchResult(
    val app: InstalledAppInfo,
    val packId: String,
    val drawableName: String,
    val quality: MatchQuality,
    val similarity: Float,
)

object IconMatcher {
    fun normalize(value: String): String = value
        .lowercase()
        .replace(Regex("""[^a-z0-9]"""), "")

    fun matchApps(
        apps: List<InstalledAppInfo>,
        packId: String,
        entries: List<AppFilterEntry>,
        drawableNames: List<String>,
    ): List<IconMatchResult> {
        if (apps.isEmpty()) return emptyList()

        val byComponent = HashMap<String, AppFilterEntry>(entries.size)
        val byPackage = HashMap<String, AppFilterEntry>(entries.size)
        entries.forEach { entry ->
            byComponent.putIfAbsent(entry.componentRaw.lowercase(), entry)
            byPackage.putIfAbsent(entry.packageName.lowercase(), entry)
        }

        val normalizedDrawables = (drawableNames + entries.map { it.drawableName })
            .distinct()
            .map { it to normalize(it) }
            .filter { it.second.length >= 3 }

        val results = mutableListOf<IconMatchResult>()
        for (app in apps) {
            val compKey = app.componentString.lowercase()
            val pkgKey = app.packageName.lowercase()

            // 1. Exact component match
            val exact = byComponent[compKey]
            if (exact != null) {
                results += IconMatchResult(
                    app = app,
                    packId = packId,
                    drawableName = exact.drawableName,
                    quality = MatchQuality.EXACT_COMPONENT,
                    similarity = 1.0f,
                )
                continue
            }

            // 2. Package match
            val pkgMatch = byPackage[pkgKey]
            if (pkgMatch != null) {
                results += IconMatchResult(
                    app = app,
                    packId = packId,
                    drawableName = pkgMatch.drawableName,
                    quality = MatchQuality.PACKAGE,
                    similarity = 0.92f,
                )
                continue
            }

            // 3. Fuzzy label match against drawable names
            val normLabel = normalize(app.label)
            if (normLabel.length >= 3 && normalizedDrawables.isNotEmpty()) {
                var bestName: String? = null
                var bestScore = 0f
                for ((rawName, normDraw) in normalizedDrawables) {
                    val score = labelSimilarity(normLabel, normDraw)
                    if (score > bestScore) {
                        bestScore = score
                        bestName = rawName
                    }
                    if (score >= 0.99f) break
                }
                if (bestName != null && bestScore >= 0.78f) {
                    results += IconMatchResult(
                        app = app,
                        packId = packId,
                        drawableName = bestName,
                        quality = MatchQuality.FUZZY_LABEL,
                        similarity = bestScore,
                    )
                }
            }
        }
        return results
    }

    fun labelSimilarity(a: String, b: String): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        if (a == b) return 1.0f
        if (a.length >= 4 && (b == "${a}icon" || b == "ic$a" || b == "${a}app")) return 0.94f
        if (a.length >= 5 && b.startsWith(a) && (b.length - a.length) <= 4) return 0.85f
        val maxLen = max(a.length, b.length)
        if (maxLen > 32 || kotlin.math.abs(a.length - b.length) > max(3, maxLen / 3)) return 0f
        val dist = levenshtein(a, b)
        return 1f - dist.toFloat() / maxLen.toFloat()
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    fun buildRequestListText(unmatched: List<InstalledAppInfo>): String = buildString {
        appendLine("Pebble Icons — Icon Request List")
        appendLine("Apps needing icons: ${unmatched.size}")
        appendLine()
        unmatched.sortedBy { it.label.lowercase() }.forEach { app ->
            appendLine("<!-- ${app.label} -->")
            appendLine("""<item component="${app.componentString}" drawable="${toDrawableSlug(app.label)}" />""")
        }
    }

    fun toDrawableSlug(label: String): String {
        val cleaned = label.lowercase()
            .replace(Regex("""[^a-z0-9]+"""), "_")
            .trim('_')
        return if (cleaned.isEmpty() || cleaned.first().isDigit()) "ic_${cleaned.ifEmpty { "app" }}" else cleaned
    }
}
