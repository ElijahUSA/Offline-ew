package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CatalogueWork
import com.example.ui.theme.LocalArchivalColors
import kotlinx.coroutines.launch

@Composable
fun StatusBadge(
    needsData: Boolean,
    modifier: Modifier = Modifier,
) {
    val archival = LocalArchivalColors.current
    val fg = if (needsData) archival.needsDataText else archival.completeText
    val bg = if (needsData) archival.needsDataContainer else archival.completeContainer
    val label = stringResource(if (needsData) R.string.badge_needs_data else R.string.badge_complete)
    val icon = if (needsData) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = bg,
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LocalSavedBadge(modifier: Modifier = Modifier) {
    val archival = LocalArchivalColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = archival.editedContainer,
        border = BorderStroke(0.75.dp, archival.editedText.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                tint = archival.editedText,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.badge_edited),
                style = MaterialTheme.typography.labelSmall,
                color = archival.editedText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun OfflineVaultChip(modifier: Modifier = Modifier) {
    val archival = LocalArchivalColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = archival.completeContainer.copy(alpha = 0.75f),
        border = BorderStroke(0.75.dp, archival.completeText.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                tint = archival.completeText,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.offline_indicator),
                style = MaterialTheme.typography.labelSmall,
                color = archival.completeText,
            )
        }
    }
}

/**
 * Full-screen swipeable artwork gallery lightbox.
 * Swipes left/right at full speed through all works in [works] without returning to the menu.
 * Double-tap or pinch to zoom into brushwork; swiping resumes automatically when at 1x zoom.
 */
@Composable
fun FullScreenArtworkLightbox(
    works: List<CatalogueWork>,
    initialReferenceCode: String,
    onPageChanged: (CatalogueWork) -> Unit,
    onEditWork: (CatalogueWork) -> Unit,
    onDismiss: () -> Unit,
) {
    if (works.isEmpty()) {
        onDismiss()
        return
    }
    BackHandler(onBack = onDismiss)

    val initialIndex = remember(works, initialReferenceCode) {
        works.indexOfFirst { it.referenceCode == initialReferenceCode }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { works.size },
    )
    val scope = rememberCoroutineScope()
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    val currentWork = works[pagerState.currentPage.coerceIn(0, works.lastIndex)]

    LaunchedEffect(pagerState.currentPage, works) {
        isCurrentPageZoomed = false
        works.getOrNull(pagerState.currentPage)?.let(onPageChanged)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("artwork_lightbox_pager_container"),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isCurrentPageZoomed,
            beyondViewportPageCount = 2,
            key = { index -> works[index].referenceCode },
            modifier = Modifier
                .fillMaxSize()
                .testTag("artwork_lightbox_pager"),
        ) { page ->
            val work = works[page]
            ZoomableArtworkPage(
                work = work,
                isActivePage = page == pagerState.currentPage,
                onZoomStateChanged = { zoomed ->
                    if (page == pagerState.currentPage) {
                        isCurrentPageZoomed = zoomed
                    }
                },
            )
        }

        // Top archival caption gradient overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent),
                    ),
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${works.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD4A853),
                        )
                        Text(
                            text = "· ${currentWork.referenceCode} · ${currentWork.series}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFA8A29E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = currentWork.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF5F2EB),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1F1D1A).copy(alpha = 0.9f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_lightbox_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_zoom),
                            tint = Color(0xFFF5F2EB),
                        )
                    }
                }
            }
        }

        // Bottom caption, quick prev/next arrows, and Edit shortcut safely above system navigation bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f)),
                    ),
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickMeta = listOfNotNull(
                    currentWork.year?.toString(),
                    currentWork.medium.takeIf { it.isNotBlank() },
                    currentWork.dimensions.takeIf { it.isNotBlank() },
                    currentWork.catalogNumber?.let { "Cat #$it" },
                    currentWork.formattedPrice(),
                ).joinToString(" · ")

                if (quickMeta.isNotBlank()) {
                    Text(
                        text = quickMeta,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6D3D1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1F1D1A),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                        ) {
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.testTag("lightbox_prev_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous artwork",
                                    tint = if (pagerState.currentPage > 0) Color(0xFFF5F2EB) else Color(0xFF57534E),
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1F1D1A),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                        ) {
                            IconButton(
                                onClick = {
                                    if (pagerState.currentPage < works.lastIndex) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                enabled = pagerState.currentPage < works.lastIndex,
                                modifier = Modifier.testTag("lightbox_next_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next artwork",
                                    tint = if (pagerState.currentPage < works.lastIndex) Color(0xFFF5F2EB) else Color(0xFF57534E),
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isCurrentPageZoomed) "Double-tap to reset" else "Swipe ◀ ▶ · Pinch to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA8A29E),
                    )

                    Surface(
                        onClick = { onEditWork(currentWork) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFD4A853),
                        modifier = Modifier.testTag("lightbox_edit_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = Color(0xFF1A1408),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1A1408),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableArtworkPage(
    work: CatalogueWork,
    isActivePage: Boolean,
    onZoomStateChanged: (Boolean) -> Unit,
) {
    var scale by remember(work.referenceCode) { mutableFloatStateOf(1f) }
    var offset by remember(work.referenceCode) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(work.referenceCode) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                            onZoomStateChanged(false)
                        } else {
                            scale = 2.5f
                            onZoomStateChanged(true)
                        }
                    },
                )
            }
            .pointerInput(work.referenceCode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()

                        if (pointerCount > 1 || scale > 1.02f) {
                            val nextScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            scale = nextScale
                            if (nextScale > 1.02f) {
                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY),
                                )
                                onZoomStateChanged(true)
                                event.changes.forEach { it.consume() }
                            } else {
                                scale = 1f
                                offset = Offset.Zero
                                onZoomStateChanged(false)
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = work.photoUri,
            contentDescription = stringResource(R.string.cd_artwork_photo, work.title),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
        )
    }
}
