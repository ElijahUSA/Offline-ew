package com.example.data.ai

import com.example.data.model.CatalogueWork
import java.util.UUID

/**
 * 100% offline placeholder implementation of [CuratorAiRepository].
 * Answers directly from the local Ejay Weiss estate dataset with zero network connectivity
 * and clearly labels every reply as an offline placeholder response because live Gemini
 * requires Firebase AI Logic.
 */
class PlaceholderCuratorAiRepository : CuratorAiRepository {

    override suspend fun sendMessage(
        prompt: String,
        history: List<ChatMessage>,
        mode: CuratorMode,
        works: List<CatalogueWork>,
        focusedWork: CatalogueWork?,
    ): ChatMessage {
        val startNs = System.nanoTime()
        val normalized = prompt.trim().lowercase()

        val matchedRefWork = findReferencedWork(prompt, works)
            ?: focusedWork
            ?: findWorkFromHistory(history, works)

        val matchedSeries = findMatchingSeries(normalized, works)
        val referenced = mutableListOf<String>()

        val body = when {
            normalized.contains("need") || normalized.contains("missing") || normalized.contains("incomplete") -> {
                buildNeedsDataReport(works, matchedSeries, mode, referenced)
            }
            normalized.contains("price") || normalized.contains("value") || normalized.contains("valuation") || normalized.contains("highest") || normalized.contains("expensive") -> {
                buildValuationReport(works, matchedSeries, mode, referenced)
            }
            normalized.contains("draft") || normalized.contains("verso") || normalized.contains("provenance") || normalized.contains("description") -> {
                buildCuratorialDraft(matchedRefWork, mode, referenced)
            }
            matchedRefWork != null && (findReferencedWork(prompt, works) != null || normalized.contains("this work") || normalized.contains("focused")) -> {
                buildWorkSpotlight(matchedRefWork, mode, referenced)
            }
            matchedSeries != null -> {
                buildSeriesSummary(matchedSeries, works, mode, referenced)
            }
            normalized.contains("series") || normalized.contains("overview") || normalized.contains("summary") || normalized.contains("estate") || normalized.contains("how many") -> {
                buildEstateOverview(works, mode)
            }
            else -> {
                val searchHits = searchWorksByKeywords(normalized, works)
                if (searchHits.isNotEmpty()) {
                    buildKeywordMatches(prompt, searchHits, mode, referenced)
                } else {
                    buildHelpfulFallback(works, focusedWork, mode)
                }
            }
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        val modeTag = if (mode == CuratorMode.QUICK_LOOKUP) {
            "[Offline Placeholder · Quick Lookup]"
        } else {
            "[Offline Placeholder · Curatorial Assistant]"
        }

        return ChatMessage(
            id = UUID.randomUUID().toString(),
            role = ChatRole.ASSISTANT,
            text = "$modeTag\n\n$body",
            mode = mode,
            latencyMs = elapsedMs,
            isPlaceholder = true,
            referencedCodes = referenced.distinct().take(6),
        )
    }

    private fun findReferencedWork(prompt: String, works: List<CatalogueWork>): CatalogueWork? {
        val upper = prompt.uppercase()
        works.firstOrNull { work ->
            Regex("\\b${Regex.escape(work.referenceCode.uppercase())}\\b").containsMatchIn(upper)
        }?.let { return it }

        val catMatch = Regex("#(\\d{2,5})").find(prompt)
        if (catMatch != null) {
            val catNum = catMatch.groupValues[1].toIntOrNull()
            if (catNum != null) {
                return works.firstOrNull { it.catalogNumber == catNum }
            }
        }
        return null
    }

    private fun findWorkFromHistory(history: List<ChatMessage>, works: List<CatalogueWork>): CatalogueWork? {
        val lastRef = history.asReversed().firstNotNullOfOrNull { it.referencedCodes.firstOrNull() }
            ?: return null
        return works.firstOrNull { it.referenceCode.equals(lastRef, ignoreCase = true) }
    }

    private fun findMatchingSeries(normalizedPrompt: String, works: List<CatalogueWork>): String? {
        val distinctSeries = works.map { it.series }.filter { it.isNotBlank() }.distinct()
        return distinctSeries.firstOrNull { series ->
            val lower = series.lowercase()
            normalizedPrompt.contains(lower) ||
                lower.split("/", " ").filter { it.length >= 4 }.any { token ->
                    normalizedPrompt.contains(token)
                }
        }
    }

    private fun buildNeedsDataReport(
        works: List<CatalogueWork>,
        series: String?,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        val scope = if (series != null) works.filter { it.series == series } else works
        val needs = scope.filter { it.needsData }
        val missingCat = needs.count { it.catalogNumber == null }
        val missingMedium = needs.count { it.medium.isBlank() }
        val missingDims = needs.count { it.dimensions.isBlank() }
        val sample = needs.take(if (mode == CuratorMode.QUICK_LOOKUP) 5 else 10)
        referenced.addAll(sample.map { it.referenceCode })

        val scopeTitle = series ?: "Full Estate"
        return buildString {
            append("$scopeTitle: ${needs.size} of ${scope.size} works still need data.\n")
            append("• Missing catalogue #: $missingCat\n")
            append("• Missing medium: $missingMedium\n")
            append("• Missing dimensions: $missingDims\n")
            if (sample.isNotEmpty()) {
                append("\nPriority works to inspect:\n")
                sample.forEach { w ->
                    val gaps = buildList {
                        if (w.catalogNumber == null) add("cat #")
                        if (w.medium.isBlank()) add("medium")
                        if (w.dimensions.isBlank()) add("dimensions")
                    }.joinToString(", ")
                    append("• ${w.referenceCode} — ${w.title} (missing $gaps)\n")
                }
            }
            if (mode == CuratorMode.DEEP_CURATOR) {
                append("\nTip: Open the Worksheet tab to print a landscape checklist ordered by catalogue number for in-person studio inspection.")
            }
        }.trim()
    }

    private fun buildValuationReport(
        works: List<CatalogueWork>,
        series: String?,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        val scope = if (series != null) works.filter { it.series == series } else works
        val priced = scope.filter { it.price != null }.sortedByDescending { it.price }
        val total = priced.sumOf { it.price ?: 0.0 }
        val avg = if (priced.isNotEmpty()) total / priced.size else 0.0
        val top = priced.take(if (mode == CuratorMode.QUICK_LOOKUP) 3 else 6)
        referenced.addAll(top.map { it.referenceCode })

        val scopeTitle = series ?: "Ejay Weiss Estate"
        return buildString {
            append("$scopeTitle Valuation Summary (offline data):\n")
            append("• Priced works: ${priced.size} of ${scope.size}\n")
            append("• Combined listed value: $%,.2f\n".format(total))
            append("• Average price: $%,.2f\n".format(avg))
            if (top.isNotEmpty()) {
                append("\nHighest-listed works:\n")
                top.forEach { w ->
                    append("• ${w.referenceCode} — ${w.title} (${w.formattedPrice() ?: "—"})\n")
                }
            }
        }.trim()
    }

    private fun buildWorkSpotlight(
        work: CatalogueWork,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        referenced.add(work.referenceCode)
        val status = if (work.needsData) "Needs Data" else "Complete"
        return buildString {
            append("${work.referenceCode} · ${work.title}\n")
            append("Series: ${work.series.ifBlank { "Unspecified" }} · Year: ${work.year?.toString() ?: "Undated"} · Status: $status\n")
            append("Medium: ${work.medium.ifBlank { "Missing" }}\n")
            append("Dimensions: ${work.dimensions.ifBlank { "Missing" }}\n")
            append("Catalogue #: ${work.catalogNumber?.let { "#$it" } ?: "Missing"} · Price: ${work.formattedPrice() ?: "Unlisted"}\n")
            if (work.description.isNotBlank()) {
                append("\nCurrent notes: ${work.description}")
            }
            if (mode == CuratorMode.DEEP_CURATOR) {
                val missing = buildList {
                    if (work.medium.isBlank()) add("medium")
                    if (work.dimensions.isBlank()) add("dimensions")
                    if (work.catalogNumber == null) add("artist's catalogue number on verso")
                }
                if (missing.isNotEmpty()) {
                    append("\n\nNext archival step: Verify ${missing.joinToString(", ")} on the physical work and tap Save Entry in the Catalogue tab.")
                }
            }
        }.trim()
    }

    private fun buildCuratorialDraft(
        work: CatalogueWork?,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        if (work == null) {
            return "Select an artwork in the Catalogue tab and tap \"Ask Curator\" (or mention a reference code like BI001) so I can draft an archival description template for that piece."
        }
        referenced.add(work.referenceCode)
        val yearPhrase = work.year?.toString() ?: "n.d."
        val mediumPhrase = work.medium.ifBlank { "[medium to be confirmed]" }
        val dimPhrase = work.dimensions.ifBlank { "[dimensions to be measured]" }
        val catPhrase = work.catalogNumber?.let { "Artist's catalogue #$it." } ?: "Verso catalogue number pending verification."
        return buildString {
            append("Suggested Archival Entry Template for ${work.referenceCode}:\n\n")
            append("Ejay Weiss, \"${work.title}\", $yearPhrase (from the ${work.series} series). $mediumPhrase, $dimPhrase. ")
            if (work.description.isNotBlank()) {
                append("${work.description.trimEnd('.')}. ")
            }
            append(catPhrase)
            if (mode == CuratorMode.DEEP_CURATOR) {
                append("\n\nConnect Firebase AI Logic later to unlock live Gemini curatorial prose refinement.")
            }
        }.trim()
    }

    private fun buildSeriesSummary(
        series: String,
        works: List<CatalogueWork>,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        val inSeries = works.filter { it.series == series }
        val years = inSeries.mapNotNull { it.year }
        val yearSpan = when {
            years.isEmpty() -> "Undated"
            years.min() == years.max() -> years.min().toString()
            else -> "${years.min()}–${years.max()}"
        }
        val needsCount = inSeries.count { it.needsData }
        val sample = inSeries.take(if (mode == CuratorMode.QUICK_LOOKUP) 3 else 5)
        referenced.addAll(sample.map { it.referenceCode })

        return buildString {
            append("Series: $series\n")
            append("• Works in estate: ${inSeries.size} (${inSeries.size - needsCount} complete, $needsCount need data)\n")
            append("• Year span: $yearSpan\n")
            val topMedium = inSeries.map { it.medium }.filter { it.isNotBlank() }
                .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            if (topMedium != null) {
                append("• Primary medium: $topMedium\n")
            }
            if (sample.isNotEmpty()) {
                append("\nRepresentative works:\n")
                sample.forEach { w ->
                    append("• ${w.referenceCode} — ${w.title}${w.year?.let { " ($it)" }.orEmpty()}\n")
                }
            }
        }.trim()
    }

    private fun buildEstateOverview(works: List<CatalogueWork>, mode: CuratorMode): String {
        val needsCount = works.count { it.needsData }
        val editedCount = works.count { it.hasLocalEntry }
        val seriesCounts = works.groupingBy { it.series.ifBlank { "Other" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }

        return buildString {
            append("Ejay Weiss Estate Inventory Overview:\n")
            append("• Total catalogued works: ${works.size}\n")
            append("• Complete records: ${works.size - needsCount} · Still need data: $needsCount\n")
            append("• Entries saved on this device: $editedCount\n")
            append("• Series represented: ${seriesCounts.size}\n\n")
            val topCount = if (mode == CuratorMode.QUICK_LOOKUP) 5 else seriesCounts.size
            seriesCounts.take(topCount).forEach { (name, count) ->
                append("• $name: $count\n")
            }
        }.trim()
    }

    private fun searchWorksByKeywords(normalizedPrompt: String, works: List<CatalogueWork>): List<CatalogueWork> {
        val tokens = normalizedPrompt
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
        if (tokens.isEmpty()) return emptyList()
        return works
            .map { w ->
                val haystack = "${w.referenceCode} ${w.title} ${w.series} ${w.medium} ${w.description} ${w.year ?: ""}".lowercase()
                val score = tokens.count { haystack.contains(it) }
                w to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    private fun buildKeywordMatches(
        prompt: String,
        matches: List<CatalogueWork>,
        mode: CuratorMode,
        referenced: MutableList<String>,
    ): String {
        val shown = matches.take(if (mode == CuratorMode.QUICK_LOOKUP) 4 else 8)
        referenced.addAll(shown.map { it.referenceCode })
        return buildString {
            append("Found ${matches.size} local catalogue match(es) for \"$prompt\":\n\n")
            shown.forEach { w ->
                append("• ${w.referenceCode} — ${w.title} (${w.series}")
                w.year?.let { append(", $it") }
                append(")")
                if (w.needsData) append(" · Needs Data")
                append("\n")
            }
            append("\nTap any reference chip below to inspect or edit the artwork.")
        }.trim()
    }

    private fun buildHelpfulFallback(
        works: List<CatalogueWork>,
        focusedWork: CatalogueWork?,
        mode: CuratorMode,
    ): String = buildString {
        append("I can search all ${works.size} Ejay Weiss works offline. Try asking:\n")
        append("• \"Which works still need data?\"\n")
        append("• \"Summarize The Big Bang series\"\n")
        append("• \"Look up BI001\" or \"Look up #1796\"\n")
        append("• \"What is the estate valuation?\"\n")
        if (focusedWork != null) {
            append("• \"Draft a curatorial note for ${focusedWork.referenceCode}\"")
        }
        if (mode == CuratorMode.DEEP_CURATOR) {
            append("\n\nNote: Live Gemini conversation requires Firebase AI Logic.")
        }
    }.trim()

    companion object {
        private val STOP_WORDS = setOf(
            "the", "and", "for", "with", "about", "what", "which", "are", "from",
            "that", "this", "have", "show", "tell", "list", "give", "find", "work", "works",
        )
    }
}
