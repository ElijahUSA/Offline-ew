package com.example.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.CatalogueFilter
import com.example.data.model.CatalogueStats
import com.example.data.model.CatalogueWork
import com.example.data.model.SyncStatus
import com.example.data.model.WorkDraft
import com.example.data.repository.CatalogueRepository
import com.example.print.WorksheetSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WorksheetScope(val label: String) {
    ALL("All Works"),
    NEEDS_DATA("Needs Data Only"),
    FILTERED("Current Catalogue Filter"),
}

data class SeriesSummary(
    val name: String,
    val count: Int,
    val needsDataCount: Int,
)

data class CatalogueUiState(
    val isLoading: Boolean = true,
    val allWorks: List<CatalogueWork> = emptyList(),
    val filteredWorks: List<CatalogueWork> = emptyList(),
    val worksheetWorks: List<CatalogueWork> = emptyList(),
    val seriesSummaries: List<SeriesSummary> = emptyList(),
    val stats: CatalogueStats = CatalogueStats(),
    val syncStatus: SyncStatus = SyncStatus(),
    val searchQuery: String = "",
    val selectedSeries: String? = null,
    val selectedFilter: CatalogueFilter = CatalogueFilter.ALL,
    val worksheetScope: WorksheetScope = WorksheetScope.ALL,
    val selectedWorkRef: String? = null,
    val draft: WorkDraft? = null,
    val saveMessage: String? = null,
    val snackbarMessage: String? = null,
) {
    val selectedWork: CatalogueWork?
        get() = selectedWorkRef?.let { ref -> allWorks.firstOrNull { it.referenceCode == ref } }
}

private data class FilterSelection(
    val query: String,
    val series: String?,
    val filter: CatalogueFilter,
    val worksheetScope: WorksheetScope,
)

private data class EditorSelection(
    val selectedRef: String?,
    val draft: WorkDraft?,
    val saveMessage: String?,
    val snackbarMessage: String?,
)

class CatalogueViewModel(
    private val repository: CatalogueRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedSeries = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(CatalogueFilter.ALL)
    private val worksheetScope = MutableStateFlow(WorksheetScope.ALL)
    private val selectedWorkRef = MutableStateFlow<String?>(null)
    private val draftState = MutableStateFlow<WorkDraft?>(null)
    private val saveMessage = MutableStateFlow<String?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private val isInitialized = MutableStateFlow(false)

    private val filterFlow = combine(
        searchQuery,
        selectedSeries,
        selectedFilter,
        worksheetScope,
    ) { q, series, filter, wsScope ->
        FilterSelection(q, series, filter, wsScope)
    }

    private val editorFlow = combine(
        selectedWorkRef,
        draftState,
        saveMessage,
        snackbarMessage,
    ) { ref, draft, saveMsg, snack ->
        EditorSelection(ref, draft, saveMsg, snack)
    }

    val uiState: StateFlow<CatalogueUiState> = combine(
        repository.works,
        repository.syncStatus,
        filterFlow,
        editorFlow,
        isInitialized,
    ) { works, syncStatus, filters, editor, loaded ->
        val stats = CatalogueStats(
            totalWorks = works.size,
            needsDataCount = works.count { it.needsData },
            completeCount = works.count { !it.needsData },
            enteredLocallyCount = works.count { it.hasLocalEntry },
        )
        val seriesSummaries = works
            .groupBy { it.series.ifBlank { "Uncategorized" } }
            .map { (name, items) ->
                SeriesSummary(
                    name = name,
                    count = items.size,
                    needsDataCount = items.count { it.needsData },
                )
            }
            .sortedByDescending { it.count }

        val q = filters.query.trim().lowercase()
        val filtered = works.filter { work ->
            val matchesSeries = filters.series == null || work.series == filters.series
            val matchesStatus = when (filters.filter) {
                CatalogueFilter.ALL -> true
                CatalogueFilter.NEEDS_DATA -> work.needsData
                CatalogueFilter.COMPLETE -> !work.needsData
                CatalogueFilter.EDITED -> work.hasLocalEntry
            }
            val matchesQuery = if (q.isEmpty()) {
                true
            } else {
                work.referenceCode.lowercase().contains(q) ||
                    work.title.lowercase().contains(q) ||
                    work.series.lowercase().contains(q) ||
                    work.medium.lowercase().contains(q) ||
                    (work.catalogNumber?.toString()?.contains(q) == true) ||
                    (work.year?.toString()?.contains(q) == true)
            }
            matchesSeries && matchesStatus && matchesQuery
        }

        val worksheetSource = when (filters.worksheetScope) {
            WorksheetScope.ALL -> works
            WorksheetScope.NEEDS_DATA -> works.filter { it.needsData }
            WorksheetScope.FILTERED -> filtered
        }
        val worksheetSorted = WorksheetSort.sortForWorksheet(worksheetSource)

        CatalogueUiState(
            isLoading = !loaded && works.isEmpty(),
            allWorks = works,
            filteredWorks = filtered,
            worksheetWorks = worksheetSorted,
            seriesSummaries = seriesSummaries,
            stats = stats,
            syncStatus = syncStatus,
            searchQuery = filters.query,
            selectedSeries = filters.series,
            selectedFilter = filters.filter,
            worksheetScope = filters.worksheetScope,
            selectedWorkRef = editor.selectedRef,
            draft = editor.draft,
            saveMessage = editor.saveMessage,
            snackbarMessage = editor.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogueUiState(),
    )

    init {
        viewModelScope.launch {
            repository.initialize()
            isInitialized.value = true
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSeriesSelected(series: String?) {
        selectedSeries.value = if (selectedSeries.value == series) null else series
    }

    fun onFilterSelected(filter: CatalogueFilter) {
        selectedFilter.value = filter
    }

    fun onWorksheetScopeSelected(scope: WorksheetScope) {
        worksheetScope.value = scope
    }

    fun openWork(referenceCode: String) {
        val work = uiState.value.allWorks.firstOrNull { it.referenceCode == referenceCode } ?: return
        selectedWorkRef.value = referenceCode
        draftState.value = WorkDraft.fromWork(work)
        saveMessage.value = null
    }

    fun closeWorkDetail() {
        selectedWorkRef.value = null
        draftState.value = null
        saveMessage.value = null
    }

    fun updateDraft(transform: (WorkDraft) -> WorkDraft) {
        val current = draftState.value ?: return
        draftState.value = transform(current).copy(isDirty = true)
        saveMessage.value = null
    }

    fun saveCurrentDraft() {
        val current = draftState.value ?: return
        viewModelScope.launch {
            val committedCount = repository.saveDraft(current)
            if (committedCount > 0) {
                draftState.value = current.copy(isDirty = false)
                saveMessage.value = "Saved ($committedCount fields)"
                snackbarMessage.value = "${current.referenceCode} saved to device"
            } else {
                saveMessage.value = "Nothing to save"
            }
        }
    }

    fun exportSyncFileToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val json = repository.buildExportSyncJson()
            if (json == null) {
                snackbarMessage.value = "Nothing to export yet — save a work first."
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                        writer.write(json)
                    } ?: error("Unable to open destination file")
                }
            }
            if (result.isSuccess) {
                repository.markExported()
                snackbarMessage.value = "Sync file exported cleanly."
            } else {
                snackbarMessage.value = "Could not export sync file."
            }
        }
    }

    fun importSyncFileFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open selected file")
                }
            }
            if (rawResult.isFailure) {
                snackbarMessage.value = "Could not read that file."
                return@launch
            }
            val importAttempt = runCatching {
                repository.importSyncJson(rawResult.getOrThrow())
            }
            if (importAttempt.isSuccess) {
                val res = importAttempt.getOrThrow()
                // Refresh open draft if user had a work open
                val openRef = selectedWorkRef.value
                if (openRef != null) {
                    val refreshed = uiState.value.allWorks.firstOrNull { it.referenceCode == openRef }
                    if (refreshed != null) {
                        draftState.value = WorkDraft.fromWork(refreshed)
                    }
                }
                snackbarMessage.value = if (res.mergedWorksCount > 0) {
                    "Imported & merged ${res.mergedWorksCount} work(s) without overwriting existing data."
                } else {
                    "No valid catalogue entries found in that file."
                }
            } else {
                snackbarMessage.value = "Could not parse that JSON sync file."
            }
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!uiState.value.syncStatus.isDarkTheme)
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    class Factory(private val repository: CatalogueRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CatalogueViewModel(repository) as T
    }
}
