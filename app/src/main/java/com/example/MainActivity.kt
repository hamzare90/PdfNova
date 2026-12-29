package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.appcheck.configureAppCheck
import com.example.core.datastore.ThemeMode
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalNovaStrings
import com.example.core.i18n.stringsFor
import com.example.core.ui.NovaAmbientBackground
import com.example.core.ui.NovaBottomBar
import com.example.core.ui.NovaTab
import com.example.feature.home.HomeScreen
import com.example.feature.library.LibraryScreen
import com.example.feature.reader.PdfReaderScreen
import com.example.feature.reader.ReaderViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.tools.ToolsScreen
import com.example.feature.tools.ToolsViewModel
import com.example.ui.theme.PDFNovaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable modern edge-to-edge display.
        enableEdgeToEdge()

        val container = (application as PdfNovaApp).container
        val incomingPdfUri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data

        setContent {
            val mainVm: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
            val prefs by mainVm.preferences.collectAsStateWithLifecycle()
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val lang = prefs.appLanguage
            val strings = remember(lang) { stringsFor(lang) }

            LaunchedEffect(incomingPdfUri) {
                if (incomingPdfUri != null) {
                    mainVm.importPdfUri(incomingPdfUri, openImmediately = true)
                }
            }

            CompositionLocalProvider(
                LocalAppLanguage provides lang,
                LocalNovaStrings provides strings,
                LocalLayoutDirection provides lang.layoutDirection
            ) {
                PDFNovaTheme(darkTheme = isDark, isArabic = lang.isRtl) {
                    PdfNovaRoot(mainVm = mainVm)
                }
            }
        }
    }
}

@Composable
private fun PdfNovaRoot(mainVm: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NovaTab.HOME.route

    val prefs by mainVm.preferences.collectAsStateWithLifecycle()
    val allDocs by mainVm.allDocuments.collectAsStateWithLifecycle()
    val recentDocs by mainVm.recentDocuments.collectAsStateWithLifecycle()
    val favDocs by mainVm.favoriteDocuments.collectAsStateWithLifecycle()
    val importedDocs by mainVm.recentlyImported.collectAsStateWithLifecycle()
    val folders by mainVm.allFolders.collectAsStateWithLifecycle()
    val totalPagesRead by mainVm.totalPagesRead.collectAsStateWithLifecycle()
    val totalReadTimeSeconds by mainVm.totalReadTimeSeconds.collectAsStateWithLifecycle()
    val pendingOpenDocId by mainVm.pendingOpenDocId.collectAsStateWithLifecycle()

    var inspectDocId by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) mainVm.importPdfUri(uri, openImmediately = false)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) mainVm.exportBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) mainVm.restoreBackup(uri)
    }

    LaunchedEffect(Unit) {
        mainVm.toastMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(pendingOpenDocId) {
        val docId = pendingOpenDocId ?: return@LaunchedEffect
        mainVm.consumePendingOpenDoc()
        navController.navigate("reader/$docId?ai=false")
    }

    val navigateToReader: (Long, Boolean) -> Unit = { docId, openAi ->
        navController.navigate("reader/$docId?ai=$openAi")
    }

    val navigateToTab: (NovaTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(NovaTab.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showBottomBar = NovaTab.entries.any { it.route == currentRoute }

    NovaAmbientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = NovaTab.HOME.route,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(NovaTab.HOME.route) {
                    HomeScreen(
                        allDocuments = allDocs,
                        recentDocuments = recentDocs,
                        favoriteDocuments = favDocs,
                        recentlyImported = importedDocs,
                        folders = folders,
                        totalPagesRead = totalPagesRead,
                        totalReadTimeSeconds = totalReadTimeSeconds,
                        onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                        onAddSampleGuide = { mainVm.addSampleGuide() },
                        onOpenDocument = { navigateToReader(it, false) },
                        onOpenAiForDoc = { navigateToReader(it, true) },
                        onOpenLibraryTab = { navigateToTab(NovaTab.LIBRARY) },
                        onOpenToolsTab = { navigateToTab(NovaTab.TOOLS) },
                        onToggleFavorite = { mainVm.toggleFavorite(it) },
                        onRenameDocument = { id, title -> mainVm.renameDocument(id, title) },
                        onDeleteDocument = { mainVm.deleteDocument(it) },
                        onMoveToFolder = { docId, fid -> mainVm.moveDocumentsToFolder(setOf(docId), fid) },
                        onInspectDocument = { docId ->
                            inspectDocId = docId
                            navigateToTab(NovaTab.TOOLS)
                        }
                    )
                }

                composable(NovaTab.LIBRARY.route) {
                    LibraryScreen(
                        allDocuments = allDocs,
                        folders = folders,
                        currentSort = prefs.defaultSort,
                        onChangeSort = { mainVm.setDefaultSort(it) },
                        onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                        onAddSampleGuide = { mainVm.addSampleGuide() },
                        onOpenDocument = { navigateToReader(it, false) },
                        onOpenAiForDoc = { navigateToReader(it, true) },
                        onToggleFavorite = { mainVm.toggleFavorite(it) },
                        onRenameDocument = { id, title -> mainVm.renameDocument(id, title) },
                        onDeleteDocuments = { mainVm.deleteDocuments(it) },
                        onCreateFolder = { name, color -> mainVm.createFolder(name, color) },
                        onMoveDocumentsToFolder = { ids, fid -> mainVm.moveDocumentsToFolder(ids, fid) },
                        onInspectDocument = { docId ->
                            inspectDocId = docId
                            navigateToTab(NovaTab.TOOLS)
                        }
                    )
                }

                composable(NovaTab.TOOLS.route) {
                    val toolsVm: ToolsViewModel = viewModel(factory = ToolsViewModel.Factory(mainVm.container))
                    ToolsScreen(
                        allDocuments = allDocs,
                        viewModel = toolsVm,
                        initialInspectDocId = inspectDocId,
                        onConsumeInspectDoc = { inspectDocId = null },
                        onOpenDocument = { navigateToReader(it, false) },
                        onOpenAiForDoc = { navigateToReader(it, true) }
                    )
                }

                composable(NovaTab.SETTINGS.route) {
                    SettingsScreen(
                        preferences = prefs,
                        totalDocs = allDocs.size,
                        totalPagesRead = totalPagesRead,
                        totalReadTimeSeconds = totalReadTimeSeconds,
                        onSetThemeMode = { mainVm.setThemeMode(it) },
                        onSetAppLanguage = { mainVm.setAppLanguage(it) },
                        onSetAiLanguage = { mainVm.setAiLanguage(it) },
                        onSetScrollDirection = { mainVm.setScrollDirection(it) },
                        onSetPageLayoutMode = { mainVm.setPageLayoutMode(it) },
                        onSetDefaultNightMode = { mainVm.setDefaultNightMode(it) },
                        onSetKeepScreenOn = { mainVm.setKeepScreenOn(it) },
                        onExportBackup = { exportBackupLauncher.launch("pdf_nova_backup.json") },
                        onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        onClearCache = { mainVm.clearCache() }
                    )
                }

                composable(
                    route = "reader/{docId}?ai={ai}",
                    arguments = listOf(
                        navArgument("docId") { type = NavType.LongType },
                        navArgument("ai") { type = NavType.BoolType; defaultValue = false }
                    )
                ) { entry ->
                    val docId = entry.arguments?.getLong("docId") ?: 0L
                    val openAi = entry.arguments?.getBoolean("ai") ?: false
                    val readerVm: ReaderViewModel = viewModel(
                        key = "reader_$docId",
                        factory = ReaderViewModel.Factory(mainVm.container, docId)
                    )
                    PdfReaderScreen(
                        viewModel = readerVm,
                        preferences = prefs,
                        openAiInitially = openAi,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            if (showBottomBar) {
                NovaBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
            )
        }
    }
}
