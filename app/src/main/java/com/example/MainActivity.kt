package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PlaceholderCuratorAiRepository
import com.example.data.local.AssetWorksLoader
import com.example.data.local.CatalogueDatabase
import com.example.data.local.SyncPrefsStore
import com.example.data.model.CatalogueWork
import com.example.data.repository.CatalogueRepository
import com.example.ui.CatalogueViewModel
import com.example.ui.CuratorViewModel
import com.example.ui.components.FullScreenArtworkLightbox
import com.example.ui.screens.CatalogueScreen
import com.example.ui.screens.CuratorScreen
import com.example.ui.screens.SyncKitScreen
import com.example.ui.screens.WorksheetScreen
import com.example.ui.theme.WeissCatalogueTheme
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CATALOGUE("catalogue", R.string.nav_catalogue, Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    WORKSHEET("worksheet", R.string.nav_worksheet, Icons.Rounded.Description, Icons.Outlined.Description),
    SYNC("sync", R.string.nav_sync, Icons.Rounded.SyncAlt, Icons.Outlined.SyncAlt),
    CURATOR("curator", R.string.nav_assistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
}

private data class LightboxRequest(
    val works: List<CatalogueWork>,
    val initialReferenceCode: String,
)

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        val db = CatalogueDatabase.getInstance(applicationContext)
        CatalogueRepository(
            assetWorksLoader = AssetWorksLoader(applicationContext),
            workEntryDao = db.workEntryDao(),
            syncPrefsStore = SyncPrefsStore(applicationContext),
        )
    }

    private val aiRepository by lazy { PlaceholderCuratorAiRepository() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            val catalogueViewModel: CatalogueViewModel = viewModel(
                factory = CatalogueViewModel.Factory(repository),
            )
            val curatorViewModel: CuratorViewModel = viewModel(
                factory = CuratorViewModel.Factory(aiRepository),
            )
            WeissCatalogueApp(
                catalogueViewModel = catalogueViewModel,
                curatorViewModel = curatorViewModel,
                onThemeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}

@Composable
fun WeissCatalogueApp(
    catalogueViewModel: CatalogueViewModel,
    curatorViewModel: CuratorViewModel,
    onThemeChanged: (Boolean) -> Unit = {},
) {
    val state by catalogueViewModel.uiState.collectAsStateWithLifecycle()
    val curatorState by curatorViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val destinations = AppDestination.entries
    val tabPagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val currentDestination = destinations[tabPagerState.currentPage]
    var lightboxRequest by remember { mutableStateOf<LightboxRequest?>(null) }

    LaunchedEffect(state.syncStatus.isDarkTheme) {
        onThemeChanged(state.syncStatus.isDarkTheme)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        catalogueViewModel.consumeSnackbar()
    }

    // Back from secondary top-level tabs returns to Catalogue
    if (currentDestination != AppDestination.CATALOGUE && lightboxRequest == null) {
        BackHandler {
            scope.launch { tabPagerState.animateScrollToPage(AppDestination.CATALOGUE.ordinal) }
        }
    }

    fun navigateToTab(destination: AppDestination) {
        scope.launch { tabPagerState.animateScrollToPage(destination.ordinal) }
    }

    WeissCatalogueTheme(darkTheme = state.syncStatus.isDarkTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 840.dp
                // When compact detail view is open, horizontal swipes belong exclusively to painting browsing
                val isCompactDetailOpen = !useNavigationRail &&
                    currentDestination == AppDestination.CATALOGUE &&
                    state.selectedWork != null

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                        modifier = Modifier.testTag("rail_${dest.route}"),
                                    )
                                }
                            }
                        }

                        HorizontalPager(
                            state = tabPagerState,
                            userScrollEnabled = !isCompactDetailOpen,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("main_tabs_pager"),
                        ) { page ->
                            when (destinations[page]) {
                                AppDestination.CATALOGUE -> {
                                    CatalogueScreen(
                                        state = state,
                                        onSearchQueryChange = catalogueViewModel::onSearchQueryChanged,
                                        onFilterSelected = catalogueViewModel::onFilterSelected,
                                        onSeriesSelected = catalogueViewModel::onSeriesSelected,
                                        onSelectWork = catalogueViewModel::openWork,
                                        onCloseWork = catalogueViewModel::closeWorkDetail,
                                        onDraftChange = catalogueViewModel::updateDraft,
                                        onSaveDraft = catalogueViewModel::saveCurrentDraft,
                                        onOpenLightbox = { work ->
                                            val list = state.filteredWorks.ifEmpty { state.allWorks }
                                            lightboxRequest = LightboxRequest(
                                                works = list,
                                                initialReferenceCode = work.referenceCode,
                                            )
                                        },
                                        onAskCurator = { work ->
                                            curatorViewModel.setFocusedWork(work.referenceCode)
                                            navigateToTab(AppDestination.CURATOR)
                                        },
                                        onToggleTheme = catalogueViewModel::toggleDarkTheme,
                                    )
                                }
                                AppDestination.WORKSHEET -> {
                                    WorksheetScreen(
                                        state = state,
                                        onScopeSelected = catalogueViewModel::onWorksheetScopeSelected,
                                        onOpenWork = { ref ->
                                            catalogueViewModel.openWork(ref)
                                            navigateToTab(AppDestination.CATALOGUE)
                                        },
                                        onInspectPhoto = { work ->
                                            val list = state.worksheetWorks.ifEmpty { state.allWorks }
                                            lightboxRequest = LightboxRequest(
                                                works = list,
                                                initialReferenceCode = work.referenceCode,
                                            )
                                        },
                                    )
                                }
                                AppDestination.SYNC -> {
                                    SyncKitScreen(
                                        state = state,
                                        onExportToUri = { uri ->
                                            catalogueViewModel.exportSyncFileToUri(context.contentResolver, uri)
                                        },
                                        onImportFromUri = { uri ->
                                            catalogueViewModel.importSyncFileFromUri(context.contentResolver, uri)
                                        },
                                        onOpenWork = { ref ->
                                            catalogueViewModel.openWork(ref)
                                            navigateToTab(AppDestination.CATALOGUE)
                                        },
                                    )
                                }
                                AppDestination.CURATOR -> {
                                    CuratorScreen(
                                        curatorState = curatorState,
                                        allWorks = state.allWorks,
                                        onSelectMode = curatorViewModel::setMode,
                                        onSendMessage = { prompt ->
                                            curatorViewModel.sendMessage(prompt, state.allWorks)
                                        },
                                        onClearChat = curatorViewModel::clearConversation,
                                        onClearFocusedWork = { curatorViewModel.setFocusedWork(null) },
                                        onOpenWorkFromChat = { ref ->
                                            catalogueViewModel.openWork(ref)
                                            navigateToTab(AppDestination.CATALOGUE)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            lightboxRequest?.let { req ->
                FullScreenArtworkLightbox(
                    works = req.works,
                    initialReferenceCode = req.initialReferenceCode,
                    onPageChanged = { current ->
                        // Keep detail selection in sync if user launched lightbox from detail view
                        if (state.selectedWorkRef != null && state.selectedWorkRef != current.referenceCode) {
                            catalogueViewModel.openWork(current.referenceCode)
                        }
                    },
                    onEditWork = { work ->
                        lightboxRequest = null
                        catalogueViewModel.openWork(work.referenceCode)
                        navigateToTab(AppDestination.CATALOGUE)
                    },
                    onDismiss = { lightboxRequest = null },
                )
            }
        }
    }
}
