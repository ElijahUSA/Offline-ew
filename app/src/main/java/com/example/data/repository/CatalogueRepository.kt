package com.example.data.repository

import com.example.data.local.AssetWorksLoader
import com.example.data.local.SyncPrefsStore
import com.example.data.local.WorkEntryDao
import com.example.data.local.WorkEntryEntity
import com.example.data.model.BaseWork
import com.example.data.model.CatalogueWork
import com.example.data.model.ImportResult
import com.example.data.model.SyncStatus
import com.example.data.model.WorkDraft
import com.example.data.sync.SyncJsonCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow

class CatalogueRepository(
    private val assetWorksLoader: AssetWorksLoader,
    private val workEntryDao: WorkEntryDao,
    private val syncPrefsStore: SyncPrefsStore,
) {
    private val _baseWorks = MutableStateFlow<List<BaseWork>>(emptyList())
    val baseWorks: Flow<List<BaseWork>> = _baseWorks.asStateFlow()

    val syncStatus: Flow<SyncStatus> = syncPrefsStore.syncStatus

    val works: Flow<List<CatalogueWork>> = combine(
        _baseWorks,
        workEntryDao.observeAllEntries(),
    ) { baseList, entryList ->
        val entryByRef = entryList.associateBy { it.referenceCode }
        baseList.map { base ->
            val entry = entryByRef[base.referenceCode]
            mergeWork(base, entry)
        }
    }

    suspend fun initialize() {
        if (_baseWorks.value.isEmpty()) {
            _baseWorks.value = assetWorksLoader.loadBaseWorks()
        }
    }

    /**
     * Additive, non-destructive save: blank fields preserve whatever is already stored,
     * and no other artwork is ever modified.
     * Returns the number of populated fields committed.
     */
    suspend fun saveDraft(draft: WorkDraft): Int {
        val existing = workEntryDao.getByReferenceCode(draft.referenceCode)
        var committedFields = 0

        val nextTitle = draft.title.trim().takeIf { it.isNotEmpty() }?.also { committedFields++ }
            ?: existing?.title
        val nextYear = draft.year.trim().toIntOrNull()?.also { committedFields++ }
            ?: existing?.year
        val nextMedium = draft.medium.trim().takeIf { it.isNotEmpty() }?.also { committedFields++ }
            ?: existing?.medium
        val nextDimensions = draft.dimensions.trim().takeIf { it.isNotEmpty() }?.also { committedFields++ }
            ?: existing?.dimensions
        val nextPrice = draft.price.trim().replace(",", "").toDoubleOrNull()?.also { committedFields++ }
            ?: existing?.price
        val nextCatalogNumber = draft.catalogNumber.trim().toIntOrNull()?.also { committedFields++ }
            ?: existing?.catalogNumber
        val nextDescription = draft.description.trim().takeIf { it.isNotEmpty() }?.also { committedFields++ }
            ?: existing?.description

        if (committedFields == 0) return 0

        val merged = WorkEntryEntity(
            referenceCode = draft.referenceCode,
            title = nextTitle,
            year = nextYear,
            medium = nextMedium,
            dimensions = nextDimensions,
            price = nextPrice,
            catalogNumber = nextCatalogNumber,
            description = nextDescription,
            updatedAtMillis = System.currentTimeMillis(),
        )
        workEntryDao.upsert(merged)
        syncPrefsStore.markDirty()
        return committedFields
    }

    suspend fun buildExportSyncJson(): String? {
        val entries = workEntryDao.getAllEntriesOnce().filter { it.hasAnyField() }
        if (entries.isEmpty()) return null
        return SyncJsonCodec.encodeEntries(entries)
    }

    suspend fun markExported() {
        syncPrefsStore.markExported()
    }

    /**
     * Additive import from another device's exported `catalogue-entries.json`.
     * Only non-empty fields in the file are merged; existing data is never wiped.
     */
    suspend fun importSyncJson(rawJson: String): ImportResult {
        val incomingList = SyncJsonCodec.decodeIncomingEntries(rawJson)
        val existingMap = workEntryDao.getAllEntriesOnce().associateBy { it.referenceCode }.toMutableMap()
        val now = System.currentTimeMillis()
        var mergedCount = 0
        var skippedCount = 0

        val toUpsert = mutableListOf<WorkEntryEntity>()
        for (item in incomingList) {
            val existing = existingMap[item.referenceCode]
            val candidate = WorkEntryEntity(
                referenceCode = item.referenceCode,
                title = item.title ?: existing?.title,
                year = item.year ?: existing?.year,
                medium = item.medium ?: existing?.medium,
                dimensions = item.dimensions ?: existing?.dimensions,
                price = item.price ?: existing?.price,
                catalogNumber = item.catalogNumber ?: existing?.catalogNumber,
                description = item.description ?: existing?.description,
                updatedAtMillis = now,
            )
            if (candidate.hasAnyField()) {
                existingMap[item.referenceCode] = candidate
                toUpsert.add(candidate)
                mergedCount++
            } else {
                skippedCount++
            }
        }

        if (toUpsert.isNotEmpty()) {
            workEntryDao.upsertAll(toUpsert)
            syncPrefsStore.markDirty()
        }
        return ImportResult(mergedWorksCount = mergedCount, skippedCount = skippedCount)
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        syncPrefsStore.setDarkTheme(isDark)
    }

    companion object {
        fun mergeWork(base: BaseWork, entry: WorkEntryEntity?): CatalogueWork {
            val effectiveTitle = entry?.title?.takeIf { it.isNotBlank() } ?: base.title
            val effectiveYear = entry?.year ?: base.year
            val effectiveMedium = entry?.medium?.takeIf { it.isNotBlank() } ?: base.medium
            val effectiveDimensions = entry?.dimensions?.takeIf { it.isNotBlank() } ?: base.dimensions
            val effectivePrice = entry?.price ?: base.price
            val effectiveCatalogNumber = entry?.catalogNumber ?: base.catalogNumber
            val effectiveDescription = entry?.description?.takeIf { it.isNotBlank() } ?: base.description

            return CatalogueWork(
                base = base,
                title = effectiveTitle,
                year = effectiveYear,
                medium = effectiveMedium,
                dimensions = effectiveDimensions,
                price = effectivePrice,
                catalogNumber = effectiveCatalogNumber,
                description = effectiveDescription,
                hasLocalEntry = entry?.hasAnyField() == true,
                localUpdatedAtMillis = entry?.updatedAtMillis,
            )
        }
    }
}
