package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CatalogueFilter
import com.example.data.model.CatalogueWork
import com.example.data.model.WorkDraft
import com.example.ui.CatalogueUiState
import com.example.ui.components.LocalSavedBadge
import com.example.ui.components.OfflineVaultChip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalArchivalColors

@Composable
fun CatalogueScreen(
    state: CatalogueUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (CatalogueFilter) -> Unit,
    onSeriesSelected: (String?) -> Unit,
    onSelectWork: (String) -> Unit,
    onCloseWork: () -> Unit,
    onDraftChange: ((WorkDraft) -> WorkDraft) -> Unit,
    onSaveDraft: () -> Unit,
    onOpenLightbox: (CatalogueWork) -> Unit,
    onAskCurator: (CatalogueWork) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 840.dp
        val selectedWork = state.selectedWork
        val draft = state.draft

        if (!isTwoPane && selectedWork != null && draft != null) {
            SwipeableWorkDetailPane(
                works = state.filteredWorks,
                allWorks = state.allWorks,
                selectedWork = selectedWork,
                draft = draft,
                saveMessage = state.saveMessage,
                showBackButton = true,
                onSelectWork = onSelectWork,
                onBack = onCloseWork,
                onDraftChange = onDraftChange,
                onSave = onSaveDraft,
                onOpenLightbox = onOpenLightbox,
                onAskCurator = onAskCurator,
            )
        } else if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                CatalogueListPane(
                    state = state,
                    selectedRef = state.selectedWorkRef,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterSelected = onFilterSelected,
                    onSeriesSelected = onSeriesSelected,
                    onSelectWork = onSelectWork,
                    onInspectPhoto = onOpenLightbox,
                    onToggleTheme = onToggleTheme,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                ) {
                    if (selectedWork != null && draft != null) {
                        SwipeableWorkDetailPane(
                            works = state.filteredWorks,
                            allWorks = state.allWorks,
                            selectedWork = selectedWork,
                            draft = draft,
                            saveMessage = state.saveMessage,
                            showBackButton = false,
                            onSelectWork = onSelectWork,
                            onBack = onCloseWork,
                            onDraftChange = onDraftChange,
                            onSave = onSaveDraft,
                            onOpenLightbox = onOpenLightbox,
                            onAskCurator = onAskCurator,
                        )
                    } else {
                        EmptyDetailPlaceholder()
                    }
                }
            }
        } else {
            CatalogueListPane(
                state = state,
                selectedRef = state.selectedWorkRef,
                onSearchQueryChange = onSearchQueryChange,
                onFilterSelected = onFilterSelected,
                onSeriesSelected = onSeriesSelected,
                onSelectWork = onSelectWork,
                onInspectPhoto = onOpenLightbox,
                onToggleTheme = onToggleTheme,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CatalogueListPane(
    state: CatalogueUiState,
    selectedRef: String?,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (CatalogueFilter) -> Unit,
    onSeriesSelected: (String?) -> Unit,
    onSelectWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val surfaceBase = MaterialTheme.colorScheme.background

    Column(modifier = modifier.background(surfaceBase)) {
        // Archival Monograph Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryGlow, surfaceBase),
                            center = Offset(size.width * 0.85f, 0f),
                            radius = size.width * 0.9f,
                        ),
                    )
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ejay Weiss",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.catalogue_header_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (state.syncStatus.isDarkTheme) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Completion progress & Offline badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OfflineVaultChip()
                    Text(
                        text = "${state.stats.totalWorks} WORKS · ${state.stats.needsDataCount} NEED DATA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val progress = if (state.stats.totalWorks > 0) {
                    state.stats.completeCount.toFloat() / state.stats.totalWorks.toFloat()
                } else {
                    0f
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${state.stats.completeCount} of ${state.stats.totalWorks} complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${state.stats.enteredLocallyCount} saved on device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalogue_search_input"),
                )
            }
        }

        // Status Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            val filters = listOf(
                CatalogueFilter.ALL to "All (${state.stats.totalWorks})",
                CatalogueFilter.NEEDS_DATA to "Needs Data (${state.stats.needsDataCount})",
                CatalogueFilter.COMPLETE to "Complete (${state.stats.completeCount})",
                CatalogueFilter.EDITED to "Edited (${state.stats.enteredLocallyCount})",
            )
            items(filters) { (filter, label) ->
                val selected = state.selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterSelected(filter) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                )
            }
        }

        // Series Filter Row
        if (state.seriesSummaries.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                item {
                    val allSelected = state.selectedSeries == null
                    SeriesPill(
                        label = "All Series",
                        selected = allSelected,
                        onClick = { onSeriesSelected(null) },
                    )
                }
                items(state.seriesSummaries, key = { it.name }) { summary ->
                    SeriesPill(
                        label = "${summary.name} · ${summary.count}",
                        selected = state.selectedSeries == summary.name,
                        onClick = { onSeriesSelected(summary.name) },
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Works List
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.filteredWorks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CollectionsBookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = stringResource(R.string.empty_search),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("catalogue_works_list"),
                ) {
                    items(
                        items = state.filteredWorks,
                        key = { it.referenceCode },
                    ) { work ->
                        ArtworkListCard(
                            work = work,
                            isSelected = work.referenceCode == selectedRef,
                            onClick = { onSelectWork(work.referenceCode) },
                            onInspectPhoto = { onInspectPhoto(work) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            0.75.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("series_pill_${label.lowercase().replace(' ', '_')}"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ArtworkListCard(
    work: CatalogueWork,
    isSelected: Boolean,
    onClick: () -> Unit,
    onInspectPhoto: () -> Unit,
) {
    val archival = LocalArchivalColors.current
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        work.needsData -> archival.needsDataText.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("work_card_${work.referenceCode}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = work.photoUri,
                contentDescription = stringResource(R.string.cd_artwork_photo, work.title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onInspectPhoto)
                    .testTag("work_thumb_${work.referenceCode}"),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = work.referenceCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    StatusBadge(needsData = work.needsData)
                }

                Text(
                    text = work.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val metaLine = buildString {
                    append(work.series)
                    work.year?.let { append(" · $it") }
                    work.catalogNumber?.let { append(" · #$it") }
                    work.formattedPrice()?.let { append(" · $it") }
                }
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (work.hasLocalEntry) {
                    LocalSavedBadge(modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyDetailPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CollectionsBookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = "Select an artwork",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Inspect full-resolution offline photography and update estate inventory metadata.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
