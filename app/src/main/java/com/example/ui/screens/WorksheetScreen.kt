package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CatalogueWork
import com.example.print.launchOfflineWorksheetPrint
import com.example.ui.CatalogueUiState
import com.example.ui.WorksheetScope
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private enum class WorksheetViewMode(val label: String) {
    LEDGER_SHEET("Ledger Sheets"),
    RECORD_CARD("Single-Work Form"),
}

// Authentic printable archival paper palette (always crisp black ink on museum ledger paper)
private val SheetPaper = Color(0xFFFCFBF7)
private val SheetHeaderFill = Color(0xFFECEAE2)
private val SheetInk = Color(0xFF141311)
private val SheetMutedInk = Color(0xFF524E47)
private val SheetRule = Color(0xFF23211E)
private val SheetWriteLine = Color(0xFF7A746B)

@Composable
fun WorksheetScreen(
    state: CatalogueUiState,
    onScopeSelected: (WorksheetScope) -> Unit,
    onOpenWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var viewMode by rememberSaveable { mutableStateOf(WorksheetViewMode.LEDGER_SHEET) }
    val dateLabel = remember { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date()) }
    val rowsPerSheet = 5
    val sheets = remember(state.worksheetWorks) {
        state.worksheetWorks.chunked(rowsPerSheet)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Control Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Printable Worksheet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Swipe ◀ ▶ through printable paper sheets · Offline PDF ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = {
                        val subtitle = "${state.worksheetScope.label} (${state.worksheetWorks.size} works)"
                        launchOfflineWorksheetPrint(
                            context = context,
                            works = state.worksheetWorks,
                            subtitleNote = subtitle,
                        )
                    },
                    enabled = state.worksheetWorks.isNotEmpty(),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("print_worksheet_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Print PDF",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Format mode toggle + Scope filters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WorksheetViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewMode = mode }
                            .testTag("worksheet_mode_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (mode == WorksheetViewMode.LEDGER_SHEET) {
                                    Icons.Rounded.TableRows
                                } else {
                                    Icons.Rounded.ViewCarousel
                                },
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WorksheetScope.entries) { scope ->
                    FilterChip(
                        selected = state.worksheetScope == scope,
                        onClick = { onScopeSelected(scope) },
                        label = {
                            Text(
                                text = scope.label,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("worksheet_scope_${scope.name.lowercase()}"),
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (state.worksheetWorks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No artworks in this worksheet scope.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            when (viewMode) {
                WorksheetViewMode.LEDGER_SHEET -> {
                    SwipeableLedgerSheetsPager(
                        sheets = sheets,
                        totalWorks = state.worksheetWorks.size,
                        scopeLabel = state.worksheetScope.label,
                        dateLabel = dateLabel,
                        onOpenWork = onOpenWork,
                        onInspectPhoto = onInspectPhoto,
                        modifier = Modifier.weight(1f),
                    )
                }
                WorksheetViewMode.RECORD_CARD -> {
                    SwipeableRecordFormsPager(
                        works = state.worksheetWorks,
                        dateLabel = dateLabel,
                        onOpenWork = onOpenWork,
                        onInspectPhoto = onInspectPhoto,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableLedgerSheetsPager(
    sheets: List<List<CatalogueWork>>,
    totalWorks: Int,
    scopeLabel: String,
    dateLabel: String,
    onOpenWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { sheets.size })
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        // Sheet pagination bar
        PagerStepperBar(
            currentIndex = pagerState.currentPage,
            totalCount = sheets.size,
            label = "SHEET ${pagerState.currentPage + 1} OF ${sheets.size} · $totalWorks WORKS",
            onPrev = {
                if (pagerState.currentPage > 0) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                }
            },
            onNext = {
                if (pagerState.currentPage < sheets.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
        )

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("worksheet_ledger_pager"),
        ) { pageIndex ->
            PrintableLedgerPaperSheet(
                works = sheets[pageIndex],
                pageNumber = pageIndex + 1,
                totalPages = sheets.size,
                scopeLabel = scopeLabel,
                dateLabel = dateLabel,
                onOpenWork = onOpenWork,
                onInspectPhoto = onInspectPhoto,
            )
        }
    }
}

@Composable
private fun PrintableLedgerPaperSheet(
    works: List<CatalogueWork>,
    pageNumber: Int,
    totalPages: Int,
    scopeLabel: String,
    dateLabel: String,
    onOpenWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SheetPaper,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, SheetRule.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Archival Sheet Masthead
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EJAY WEISS — CATALOGUE WORKSHEET",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.1.sp,
                        color = SheetInk,
                    )
                    Text(
                        text = "$scopeLabel · Ordered by artist's catalogue # · $dateLabel",
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 10.sp,
                        color = SheetMutedInk,
                    )
                }
                Text(
                    text = "PAGE $pageNumber/$totalPages",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = SheetInk,
                )
            }

            // Formatted Printable Table
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SheetRule),
            ) {
                // Table Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SheetHeaderFill)
                        .height(IntrinsicSize.Min),
                ) {
                    SheetHeaderCell("PHOTO", Modifier.weight(0.22f))
                    SheetHeaderCell("WORK / CAT #", Modifier.weight(0.32f))
                    SheetHeaderCell("MEDIUM & DIMS", Modifier.weight(0.28f))
                    SheetHeaderCell("YEAR / PRICE", Modifier.weight(0.18f), showEndBorder = false)
                }

                works.forEach { work ->
                    HorizontalDivider(thickness = 1.dp, color = SheetRule)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clickable { onOpenWork(work.referenceCode) }
                            .testTag("worksheet_sheet_row_${work.referenceCode}"),
                    ) {
                        // Col 1: Photo (tap to launch full-screen swipeable lightbox!)
                        Box(
                            modifier = Modifier
                                .weight(0.22f)
                                .fillMaxHeight()
                                .border(0.5.dp, SheetRule)
                                .clickable { onInspectPhoto(work) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = work.photoUri,
                                contentDescription = stringResource(R.string.cd_artwork_photo, work.title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                        }

                        // Col 2: Name, Ref, Series, Cat # + hand-write line
                        Column(
                            modifier = Modifier
                                .weight(0.32f)
                                .fillMaxHeight()
                                .border(0.5.dp, SheetRule)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = work.title.ifBlank { "Untitled" },
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    color = SheetInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${work.referenceCode} · ${work.series}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    color = SheetMutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = work.catalogNumber?.let { "Cat #$it" } ?: "Cat #: ________",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    color = if (work.catalogNumber != null) SheetInk else SheetMutedInk,
                                )
                            }
                            HandWriteLine(label = "Verified title / #")
                        }

                        // Col 3: Medium & Dimensions + hand-write line
                        Column(
                            modifier = Modifier
                                .weight(0.28f)
                                .fillMaxHeight()
                                .border(0.5.dp, SheetRule)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = work.medium.ifBlank { "Medium: ________" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    color = if (work.medium.isNotBlank()) SheetInk else SheetMutedInk,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = work.dimensions.ifBlank { "Dims: ________" },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    color = if (work.dimensions.isNotBlank()) SheetInk else SheetMutedInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HandWriteLine(label = "Corrections")
                        }

                        // Col 4: Year & Price + hand-write line
                        Column(
                            modifier = Modifier
                                .weight(0.18f)
                                .fillMaxHeight()
                                .border(0.5.dp, SheetRule)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = work.year?.toString() ?: "Yr: ____",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    color = if (work.year != null) SheetInk else SheetMutedInk,
                                )
                                Text(
                                    text = work.formattedPrice() ?: "\$______",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    color = if (work.price != null) SheetInk else SheetMutedInk,
                                )
                            }
                            HandWriteLine(label = "Notes")
                        }
                    }
                }
            }

            Text(
                text = "Tap any artwork thumbnail to swipe full-screen photos · Tap any row to edit metadata locally.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.5.sp,
                color = SheetMutedInk,
            )
        }
    }
}

@Composable
private fun SwipeableRecordFormsPager(
    works: List<CatalogueWork>,
    dateLabel: String,
    onOpenWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { works.size })
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        PagerStepperBar(
            currentIndex = pagerState.currentPage,
            totalCount = works.size,
            label = "RECORD ${pagerState.currentPage + 1} OF ${works.size} · ${works[pagerState.currentPage].referenceCode}",
            onPrev = {
                if (pagerState.currentPage > 0) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                }
            },
            onNext = {
                if (pagerState.currentPage < works.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
        )

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            key = { index -> works[index].referenceCode },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("worksheet_record_pager"),
        ) { page ->
            SingleWorkPrintableRecordCard(
                work = works[page],
                dateLabel = dateLabel,
                onOpenWork = onOpenWork,
                onInspectPhoto = onInspectPhoto,
            )
        }
    }
}

@Composable
private fun SingleWorkPrintableRecordCard(
    work: CatalogueWork,
    dateLabel: String,
    onOpenWork: (String) -> Unit,
    onInspectPhoto: (CatalogueWork) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SheetPaper,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, SheetRule.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Archival Record Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EJAY WEISS ESTATE · INVENTORY RECORD",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = SheetInk,
                    )
                    Text(
                        text = "Ref ${work.referenceCode} · ${work.series} · $dateLabel",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = SheetMutedInk,
                    )
                }
                Surface(
                    onClick = { onOpenWork(work.referenceCode) },
                    shape = RoundedCornerShape(4.dp),
                    color = SheetInk,
                    modifier = Modifier.testTag("record_card_edit_${work.referenceCode}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = SheetPaper,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "EDIT",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = SheetPaper,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.25.dp, color = SheetRule)

            // Artwork Plate Photo (tappable to swipe full-screen)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 170.dp, max = 230.dp)
                    .border(1.dp, SheetRule)
                    .background(Color(0xFF141311))
                    .clickable { onInspectPhoto(work) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = work.photoUri,
                    contentDescription = stringResource(R.string.cd_artwork_photo, work.title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 170.dp, max = 230.dp),
                )
            }

            // Structured Ruled Ledger Table
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SheetRule),
            ) {
                RecordFieldRow("TITLE", work.title)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    RecordHalfField("YEAR", work.year?.toString().orEmpty(), Modifier.weight(1f))
                    RecordHalfField("ARTIST'S CAT #", work.catalogNumber?.let { "#$it" }.orEmpty(), Modifier.weight(1f))
                }
                RecordFieldRow("MEDIUM", work.medium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    RecordHalfField("DIMENSIONS", work.dimensions, Modifier.weight(1f))
                    RecordHalfField("ESTATE PRICE", work.formattedPrice().orEmpty(), Modifier.weight(1f))
                }
                RecordFieldRow(
                    label = "VERSO INSCRIPTIONS & PROVENANCE",
                    value = work.description,
                    extraWriteLines = 2,
                )
            }

            // Physical Audit Checkbox Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, SheetRule)
                    .background(SheetHeaderFill)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "[  ] Photo Verified",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    color = SheetInk,
                )
                Text(
                    text = "[  ] Verso Checked",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    color = SheetInk,
                )
                Text(
                    text = if (work.needsData) "STATUS: NEEDS DATA" else "STATUS: COMPLETE",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    color = SheetInk,
                )
            }
        }
    }
}

@Composable
private fun PagerStepperBar(
    currentIndex: Int,
    totalCount: Int,
    label: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrev,
            enabled = currentIndex > 0,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous worksheet page",
                tint = if (currentIndex > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
            )
        }

        Text(
            text = "$label  ·  SWIPE ◀ ▶",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        IconButton(
            onClick = onNext,
            enabled = currentIndex < totalCount - 1,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next worksheet page",
                tint = if (currentIndex < totalCount - 1) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
            )
        }
    }
}

@Composable
private fun SheetHeaderCell(
    text: String,
    modifier: Modifier = Modifier,
    showEndBorder: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(if (showEndBorder) Modifier.border(0.5.dp, SheetRule) else Modifier)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            letterSpacing = 0.8.sp,
            color = SheetInk,
            maxLines = 1,
        )
    }
}

@Composable
private fun HandWriteLine(label: String) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        HorizontalDivider(thickness = 0.75.dp, color = SheetWriteLine)
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 7.sp,
            color = SheetMutedInk.copy(alpha = 0.75f),
            maxLines = 1,
        )
    }
}

@Composable
private fun RecordFieldRow(
    label: String,
    value: String,
    extraWriteLines: Int = 1,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, SheetRule)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            letterSpacing = 0.9.sp,
            color = SheetMutedInk,
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                fontFamily = PlayfairDisplayFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = SheetInk,
            )
        }
        repeat(extraWriteLines) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.7.dp, color = SheetWriteLine)
        }
    }
}

@Composable
private fun RecordHalfField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .border(0.5.dp, SheetRule)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                letterSpacing = 0.9.sp,
                color = SheetMutedInk,
            )
            if (value.isNotBlank()) {
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = SheetInk,
                )
            }
        }
        Column(modifier = Modifier.padding(top = 10.dp)) {
            HorizontalDivider(thickness = 0.7.dp, color = SheetWriteLine)
        }
    }
}
