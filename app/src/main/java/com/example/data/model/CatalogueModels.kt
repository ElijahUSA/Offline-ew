package com.example.data.model

data class BaseWork(
    val id: String,
    val referenceCode: String,
    val title: String,
    val series: String,
    val year: Int?,
    val medium: String,
    val dimensions: String,
    val price: Double?,
    val catalogNumber: Int?,
    val description: String,
    val photoAsset: String,
    val sortOrder: Int,
)

data class CatalogueWork(
    val base: BaseWork,
    val title: String,
    val year: Int?,
    val medium: String,
    val dimensions: String,
    val price: Double?,
    val catalogNumber: Int?,
    val description: String,
    val hasLocalEntry: Boolean,
    val localUpdatedAtMillis: Long?,
) {
    val referenceCode: String get() = base.referenceCode
    val series: String get() = base.series
    val photoAsset: String get() = base.photoAsset
    val photoUri: String get() = "file:///android_asset/${base.photoAsset}"

    /**
     * Exact parity with the estate inventory HTML rule:
     * a work needs data if medium, dimensions, or catalogNumber is missing.
     */
    val needsData: Boolean
        get() = medium.isBlank() || dimensions.isBlank() || catalogNumber == null

    fun formattedPrice(): String? {
        val p = price ?: return null
        return if (p % 1.0 == 0.0) {
            "$%,.0f".format(p)
        } else {
            "$%,.2f".format(p)
        }
    }
}

data class WorkDraft(
    val referenceCode: String,
    val title: String,
    val year: String,
    val medium: String,
    val dimensions: String,
    val price: String,
    val catalogNumber: String,
    val description: String,
    val isDirty: Boolean = false,
) {
    companion object {
        fun fromWork(work: CatalogueWork): WorkDraft = WorkDraft(
            referenceCode = work.referenceCode,
            title = work.title,
            year = work.year?.toString().orEmpty(),
            medium = work.medium,
            dimensions = work.dimensions,
            price = work.price?.let { p ->
                if (p % 1.0 == 0.0) p.toLong().toString() else p.toString()
            }.orEmpty(),
            catalogNumber = work.catalogNumber?.toString().orEmpty(),
            description = work.description,
            isDirty = false,
        )
    }
}

enum class CatalogueFilter {
    ALL,
    NEEDS_DATA,
    COMPLETE,
    EDITED,
}

data class CatalogueStats(
    val totalWorks: Int = 0,
    val needsDataCount: Int = 0,
    val completeCount: Int = 0,
    val enteredLocallyCount: Int = 0,
)

data class SyncStatus(
    val lastExportedAtMillis: Long? = null,
    val dirtySinceExport: Boolean = false,
    val isDarkTheme: Boolean = true,
)

data class ImportResult(
    val mergedWorksCount: Int,
    val skippedCount: Int,
)
