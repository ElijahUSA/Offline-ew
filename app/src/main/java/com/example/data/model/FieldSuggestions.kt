package com.example.data.model

data class FieldSuggestion(
    val value: String,
    val sourceLabel: String,
)

data class WorkFieldSuggestions(
    val titles: List<FieldSuggestion> = emptyList(),
    val years: List<FieldSuggestion> = emptyList(),
    val mediums: List<FieldSuggestion> = emptyList(),
    val dimensions: List<FieldSuggestion> = emptyList(),
    val prices: List<FieldSuggestion> = emptyList(),
    val catalogNumbers: List<FieldSuggestion> = emptyList(),
    val descriptions: List<FieldSuggestion> = emptyList(),
)

/**
 * Computes offline auto-fill suggestions for each catalogue entry field, prioritizing:
 * 1. Values previously filled in locally on this device (same series first, then recent).
 * 2. Most common values from similar works in the same series.
 * 3. Most common values across the entire Ejay Weiss estate catalogue.
 */
object FieldSuggestionsEngine {

    fun buildFor(work: CatalogueWork, allWorks: List<CatalogueWork>): WorkFieldSuggestions {
        val others = allWorks.filter { it.referenceCode != work.referenceCode }
        return WorkFieldSuggestions(
            titles = rankSuggestions(work, others) { it.title },
            years = rankSuggestions(work, others) { it.year?.toString().orEmpty() },
            mediums = rankSuggestions(work, others) { it.medium },
            dimensions = rankSuggestions(work, others) { it.dimensions },
            prices = rankSuggestions(work, others) { w ->
                w.price?.let { p ->
                    if (p % 1.0 == 0.0) p.toLong().toString() else p.toString()
                }.orEmpty()
            },
            catalogNumbers = buildCatalogNumberSuggestions(work, others),
            descriptions = rankSuggestions(work, others) { it.description },
        )
    }

    fun filter(
        suggestions: List<FieldSuggestion>,
        currentInput: String,
        limit: Int = 8,
    ): List<FieldSuggestion> {
        val q = currentInput.trim().lowercase()
        if (q.isEmpty()) return suggestions.take(limit)
        val matching = suggestions.filter {
            it.value.lowercase().contains(q) && !it.value.equals(currentInput.trim(), ignoreCase = true)
        }
        // If user already typed an exact match or wants to switch to another preset, keep top alternatives visible
        return (if (matching.isNotEmpty()) matching else suggestions.filter {
            !it.value.equals(currentInput.trim(), ignoreCase = true)
        }).take(limit)
    }

    private fun rankSuggestions(
        currentWork: CatalogueWork,
        others: List<CatalogueWork>,
        extractor: (CatalogueWork) -> String,
    ): List<FieldSuggestion> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<FieldSuggestion>()

        fun addUnique(value: String, sourceLabel: String) {
            val cleaned = value.trim()
            if (cleaned.isEmpty()) return
            val key = cleaned.lowercase()
            if (seen.add(key)) {
                result.add(FieldSuggestion(value = cleaned, sourceLabel = sourceLabel))
            }
        }

        // 1. Previously filled in locally in the same series (newest first)
        others
            .filter { it.hasLocalEntry && it.series == currentWork.series }
            .sortedByDescending { it.localUpdatedAtMillis ?: 0L }
            .forEach { w -> addUnique(extractor(w), "Recent · ${currentWork.series}") }

        // 2. Previously filled in locally anywhere on this device (newest first)
        others
            .filter { it.hasLocalEntry && it.series != currentWork.series }
            .sortedByDescending { it.localUpdatedAtMillis ?: 0L }
            .forEach { w -> addUnique(extractor(w), "Recently entered") }

        // 3. Frequent values in the same series
        val sameSeriesCounts = others
            .filter { it.series == currentWork.series }
            .map { extractor(it).trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }

        sameSeriesCounts.forEach { (value, count) ->
            addUnique(value, "${currentWork.series} (${count}×)")
        }

        // 4. Frequent values across the entire estate
        val estateCounts = others
            .map { extractor(it).trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }

        estateCounts.forEach { (value, count) ->
            addUnique(value, "Estate (${count}×)")
        }

        return result.take(16)
    }

    private fun buildCatalogNumberSuggestions(
        currentWork: CatalogueWork,
        others: List<CatalogueWork>,
    ): List<FieldSuggestion> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<FieldSuggestion>()
        val usedNumbers = others.mapNotNull { it.catalogNumber }.toSet()

        fun addUnique(num: Int, label: String) {
            val str = num.toString()
            if (seen.add(str)) {
                result.add(FieldSuggestion(value = str, sourceLabel = label))
            }
        }

        // Suggest next unused sequential catalogue number after the most recently entered local work
        val latestLocalNum = others
            .filter { it.hasLocalEntry && it.catalogNumber != null }
            .maxByOrNull { it.localUpdatedAtMillis ?: 0L }
            ?.catalogNumber
        if (latestLocalNum != null) {
            var next = latestLocalNum + 1
            while (next in usedNumbers) next++
            addUnique(next, "Next after recent #$latestLocalNum")
        }

        // Suggest next unused sequential number after max catalogue # in the same series
        val maxSeriesNum = others
            .filter { it.series == currentWork.series }
            .mapNotNull { it.catalogNumber }
            .maxOrNull()
        if (maxSeriesNum != null) {
            var next = maxSeriesNum + 1
            while (next in usedNumbers) next++
            addUnique(next, "Next in ${currentWork.series}")
        }

        // Suggest recently entered local catalogue numbers for reference
        others
            .filter { it.hasLocalEntry && it.catalogNumber != null }
            .sortedByDescending { it.localUpdatedAtMillis ?: 0L }
            .take(4)
            .forEach { w ->
                w.catalogNumber?.let { addUnique(it, "Recent · ${w.referenceCode}") }
            }

        // Nearby catalogue numbers from the same series
        others
            .filter { it.series == currentWork.series && it.catalogNumber != null }
            .sortedByDescending { it.catalogNumber }
            .take(5)
            .forEach { w ->
                w.catalogNumber?.let { addUnique(it, "${w.referenceCode} (${currentWork.series})") }
            }

        return result.take(10)
    }
}
