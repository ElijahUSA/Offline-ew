package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CatalogueWork
import com.example.data.model.FieldSuggestion
import com.example.data.model.FieldSuggestionsEngine
import com.example.data.model.WorkDraft
import com.example.ui.components.LocalSavedBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalArchivalColors
import kotlinx.coroutines.launch

/**
 * Swipeable artwork detail pager: users can swipe left/right through the entire
 * active work list without navigating back to the main list, with droppable
 * auto-fill suggestions on every form field.
 */
@Composable
fun SwipeableWorkDetailPane(
    works: List<CatalogueWork>,
    allWorks: List<CatalogueWork>,
    selectedWork: CatalogueWork,
    draft: WorkDraft,
    saveMessage: String?,
    showBackButton: Boolean,
    onSelectWork: (String) -> Unit,
    onBack: () -> Unit,
    onDraftChange: ((WorkDraft) -> WorkDraft) -> Unit,
    onSave: () -> Unit,
    onOpenLightbox: (CatalogueWork) -> Unit,
    onAskCurator: (CatalogueWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val pagerWorks = remember(works, selectedWork.referenceCode) {
        if (works.any { it.referenceCode == selectedWork.referenceCode }) {
            works
        } else {
            listOf(selectedWork) + works
        }
    }
    val targetIndex = pagerWorks.indexOfFirst { it.referenceCode == selectedWork.referenceCode }.coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = targetIndex,
        pageCount = { pagerWorks.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(targetIndex) {
        if (pagerState.currentPage != targetIndex) {
            pagerState.scrollToPage(targetIndex)
        }
    }

    LaunchedEffect(pagerState.settledPage, pagerWorks) {
        val settledWork = pagerWorks.getOrNull(pagerState.settledPage)
        if (settledWork != null && settledWork.referenceCode != selectedWork.referenceCode) {
            onSelectWork(settledWork.referenceCode)
        }
    }

    val displayedWork = pagerWorks.getOrNull(pagerState.currentPage) ?: selectedWork

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = displayedWork.referenceCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "· ${displayedWork.series}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = displayedWork.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    StatusBadge(needsData = displayedWork.needsData)
                    Spacer(modifier = Modifier.width(6.dp))
                }

                // Swipe navigation strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("detail_prev_work_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous artwork",
                            tint = if (pagerState.currentPage > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                        )
                    }

                    Text(
                        text = "${pagerState.currentPage + 1} / ${pagerWorks.size}  ·  SWIPE ◀ ▶ TO BROWSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < pagerWorks.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        enabled = pagerState.currentPage < pagerWorks.lastIndex,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("detail_next_work_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next artwork",
                            tint = if (pagerState.currentPage < pagerWorks.lastIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { index -> pagerWorks[index].referenceCode },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("work_detail_pager"),
        ) { page ->
            val pageWork = pagerWorks[page]
            val pageDraft = if (draft.referenceCode == pageWork.referenceCode) {
                draft
            } else {
                remember(pageWork) { WorkDraft.fromWork(pageWork) }
            }
            WorkDetailFormContent(
                work = pageWork,
                allWorks = allWorks,
                draft = pageDraft,
                saveMessage = if (draft.referenceCode == pageWork.referenceCode) saveMessage else null,
                onDraftChange = { transform ->
                    if (draft.referenceCode == pageWork.referenceCode) {
                        onDraftChange(transform)
                    }
                },
                onSave = onSave,
                onOpenLightbox = onOpenLightbox,
                onAskCurator = onAskCurator,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkDetailFormContent(
    work: CatalogueWork,
    allWorks: List<CatalogueWork>,
    draft: WorkDraft,
    saveMessage: String?,
    onDraftChange: ((WorkDraft) -> WorkDraft) -> Unit,
    onSave: () -> Unit,
    onOpenLightbox: (CatalogueWork) -> Unit,
    onAskCurator: (CatalogueWork) -> Unit,
) {
    val archival = LocalArchivalColors.current
    val scrollState = rememberScrollState()
    val suggestions = remember(work.referenceCode, allWorks) {
        FieldSuggestionsEngine.buildFor(work, allWorks)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Artwork Frame with Tap-to-Zoom Lightbox
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenLightbox(work) }
                .testTag("artwork_photo_card_${work.referenceCode}"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 330.dp)
                    .background(Color(0xFF070706)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = work.photoUri,
                    contentDescription = stringResource(R.string.cd_artwork_photo, work.title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 330.dp)
                        .clip(RoundedCornerShape(11.dp)),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.cd_zoom_artwork),
                            tint = Color(0xFFF5F2EB),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Full Screen",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF5F2EB),
                        )
                    }
                }
            }
        }

        // Clean Non-Wrapping Metadata + Ask Curator FlowRow
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (work.hasLocalEntry) {
                    LocalSavedBadge()
                }
                if (work.catalogNumber != null) {
                    Text(
                        text = "CAT #${work.catalogNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                onClick = { onAskCurator(work) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("ask_curator_work_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ask Curator",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }

        // Editable Catalogue Entry Form with Droppable Suggestions
        ArchivalSuggestField(
            label = stringResource(R.string.field_title),
            value = draft.title,
            placeholder = "Title of the work",
            suggestions = suggestions.titles,
            onValueChange = { v -> onDraftChange { it.copy(title = v) } },
            testTag = "field_title_input",
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoColumns = maxWidth >= 420.dp
            if (twoColumns) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArchivalSuggestField(
                            label = stringResource(R.string.field_year),
                            value = draft.year,
                            placeholder = "e.g. 1998",
                            suggestions = suggestions.years,
                            keyboardType = KeyboardType.Number,
                            onValueChange = { v -> onDraftChange { it.copy(year = v) } },
                            testTag = "field_year_input",
                            modifier = Modifier.weight(1f),
                        )
                        ArchivalSuggestField(
                            label = stringResource(R.string.field_catalog_number),
                            value = draft.catalogNumber,
                            placeholder = "number on verso",
                            suggestions = suggestions.catalogNumbers,
                            keyboardType = KeyboardType.Number,
                            onValueChange = { v -> onDraftChange { it.copy(catalogNumber = v) } },
                            testTag = "field_catalog_number_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArchivalSuggestField(
                            label = stringResource(R.string.field_dimensions),
                            value = draft.dimensions,
                            placeholder = "e.g. 30 × 22 in",
                            suggestions = suggestions.dimensions,
                            onValueChange = { v -> onDraftChange { it.copy(dimensions = v) } },
                            testTag = "field_dimensions_input",
                            modifier = Modifier.weight(1f),
                        )
                        ArchivalSuggestField(
                            label = stringResource(R.string.field_price),
                            value = draft.price,
                            placeholder = "e.g. 4500",
                            suggestions = suggestions.prices,
                            keyboardType = KeyboardType.Decimal,
                            onValueChange = { v -> onDraftChange { it.copy(price = v) } },
                            testTag = "field_price_input",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ArchivalSuggestField(
                        label = stringResource(R.string.field_year),
                        value = draft.year,
                        placeholder = "e.g. 1998",
                        suggestions = suggestions.years,
                        keyboardType = KeyboardType.Number,
                        onValueChange = { v -> onDraftChange { it.copy(year = v) } },
                        testTag = "field_year_input",
                    )
                    ArchivalSuggestField(
                        label = stringResource(R.string.field_catalog_number),
                        value = draft.catalogNumber,
                        placeholder = "number written on the back",
                        suggestions = suggestions.catalogNumbers,
                        keyboardType = KeyboardType.Number,
                        onValueChange = { v -> onDraftChange { it.copy(catalogNumber = v) } },
                        testTag = "field_catalog_number_input",
                    )
                    ArchivalSuggestField(
                        label = stringResource(R.string.field_dimensions),
                        value = draft.dimensions,
                        placeholder = "e.g. 30 × 22 in",
                        suggestions = suggestions.dimensions,
                        onValueChange = { v -> onDraftChange { it.copy(dimensions = v) } },
                        testTag = "field_dimensions_input",
                    )
                    ArchivalSuggestField(
                        label = stringResource(R.string.field_price),
                        value = draft.price,
                        placeholder = "e.g. 4500",
                        suggestions = suggestions.prices,
                        keyboardType = KeyboardType.Decimal,
                        onValueChange = { v -> onDraftChange { it.copy(price = v) } },
                        testTag = "field_price_input",
                    )
                }
            }
        }

        ArchivalSuggestField(
            label = stringResource(R.string.field_medium),
            value = draft.medium,
            placeholder = "e.g. Oil on canvas",
            suggestions = suggestions.mediums,
            onValueChange = { v -> onDraftChange { it.copy(medium = v) } },
            testTag = "field_medium_input",
        )

        ArchivalSuggestField(
            label = stringResource(R.string.field_description),
            value = draft.description,
            placeholder = "Verso inscriptions, studio stamps, provenance notes...",
            suggestions = suggestions.descriptions,
            onValueChange = { v -> onDraftChange { it.copy(description = v) } },
            singleLine = false,
            minLines = 3,
            testTag = "field_description_input",
        )

        Text(
            text = "Tap the dropdown arrow on any box for suggestions from previously entered or similar works. Blank fields never erase stored data.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Save Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Button(
                onClick = onSave,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_entry_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            when {
                draft.isDirty -> {
                    Text(
                        text = stringResource(R.string.unsaved_changes).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = archival.needsDataText,
                    )
                }
                saveMessage != null -> {
                    Text(
                        text = saveMessage.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = archival.completeText,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivalSuggestField(
    label: String,
    value: String,
    placeholder: String,
    suggestions: List<FieldSuggestion>,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    var expanded by remember(testTag) { mutableStateOf(false) }
    val filteredSuggestions = remember(suggestions, value) {
        FieldSuggestionsEngine.filter(suggestions, value, limit = 8)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (filteredSuggestions.isNotEmpty()) {
                Text(
                    text = "${filteredSuggestions.size} suggestions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clickable { expanded = !expanded }
                        .testTag("suggest_hint_$testTag"),
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = { next ->
                    onValueChange(next)
                },
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                },
                trailingIcon = if (filteredSuggestions.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.testTag("dropdown_$testTag"),
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                                contentDescription = "Show suggested values for $label",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = singleLine,
                minLines = minLines,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )

            DropdownMenu(
                expanded = expanded && filteredSuggestions.isNotEmpty(),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = false),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .heightIn(max = 280.dp)
                    .testTag("dropdown_menu_$testTag"),
            ) {
                filteredSuggestions.forEachIndexed { idx, suggestion ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    DropdownMenuItem(
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = suggestion.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = suggestion.sourceLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        onClick = {
                            onValueChange(suggestion.value)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
