package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.ManageAllergensDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.LabelGuardTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealContainer
import com.example.viewmodel.LabelGuardViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_SCANNER = "scanner"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_RESULTS_PATTERN = "results/{scanId}"

private fun routeResults(scanId: Long): String = "results/$scanId"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(ROUTE_SCANNER, "Scan", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_scan"),
    NavTab(ROUTE_HISTORY, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    NavTab(ROUTE_ABOUT, "About", Icons.Filled.Info, Icons.Outlined.Info, "nav_about")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LabelGuardTheme {
                LabelGuardApp()
            }
        }
    }
}

@Composable
fun LabelGuardApp(
    viewModel: LabelGuardViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isResultsRoute = currentDestination?.route == ROUTE_RESULTS_PATTERN

    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val selectedImages by viewModel.selectedImages.collectAsStateWithLifecycle()
    val extractionState by viewModel.extractionState.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val isSavingReport by viewModel.isSavingReport.collectAsStateWithLifecycle()
    val showScanGuide by viewModel.showScanGuide.collectAsStateWithLifecycle()
    val showOcrCoachMarks by viewModel.showOcrCoachMarks.collectAsStateWithLifecycle()
    val userAllergens by viewModel.userAllergens.collectAsStateWithLifecycle()
    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val batchQueue by viewModel.batchQueue.collectAsStateWithLifecycle()
    val isBatchProcessing by viewModel.isBatchProcessing.collectAsStateWithLifecycle()
    val batchProgressText by viewModel.batchProgressText.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    var showAllergenManagerDialog by remember { mutableStateOf(false) }

    if (showAllergenManagerDialog) {
        ManageAllergensDialog(
            userAllergens = userAllergens,
            onAddAllergen = viewModel::addAllergen,
            onRemoveAllergen = viewModel::removeAllergen,
            onToggleAllergen = viewModel::toggleAllergen,
            onResetDefaults = viewModel::resetDefaultAllergens,
            onDismiss = { showAllergenManagerDialog = false }
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isResultsRoute) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = NavySurface,
                    contentColor = CrispWhite
                ) {
                    mainTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            modifier = Modifier.testTag(tab.testTag),
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = TealBright,
                                selectedTextColor = TealBright,
                                indicatorColor = TealContainer,
                                unselectedIconColor = SlateMuted,
                                unselectedTextColor = SlateMuted
                            )
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = NavyDeep,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavigationRail && !isResultsRoute) {
                        NavigationBar(
                            containerColor = NavySurface,
                            tonalElevation = 0.dp
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TealBright,
                                        selectedTextColor = TealBright,
                                        indicatorColor = TealContainer,
                                        unselectedIconColor = SlateMuted,
                                        unselectedTextColor = SlateMuted
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedVisibility(visible = isOffline) {
                        OfflineStatusBanner(
                            cachedCount = scanHistory.size,
                            showHistoryAction = currentDestination?.route != ROUTE_HISTORY,
                            onViewHistory = { navigateToTab(ROUTE_HISTORY) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            scanHistory = scanHistory,
                            userAllergens = userAllergens,
                            onOpenAllergenManager = { showAllergenManagerDialog = true },
                            onNavigateToScanner = { navigateToTab(ROUTE_SCANNER) },
                            onTrySampleDemo = {
                                viewModel.loadSampleBiscuitDemo()
                                navigateToTab(ROUTE_SCANNER)
                            },
                            onOpenReport = { scanId ->
                                viewModel.openReportById(scanId)
                                navController.navigate(routeResults(scanId))
                            },
                            onViewAllHistory = { navigateToTab(ROUTE_HISTORY) }
                        )
                    }

                    composable(ROUTE_SCANNER) {
                        LaunchedEffect(Unit) {
                            viewModel.maybeShowScanGuideOnFirstVisit()
                        }
                        ScannerScreen(
                            selectedImages = selectedImages,
                            extractionState = extractionState,
                            isSavingReport = isSavingReport,
                            onImageSelected = viewModel::setPackagingImage,
                            onRemoveImage = viewModel::removePackagingImage,
                            onScanAndAnalyse = viewModel::startAiAnalysis,
                            onLoadSampleDemo = viewModel::loadSampleBiscuitDemo,
                            onUpdateExtractedData = viewModel::updateExtractedData,
                            onBackToPhotos = viewModel::backToPhotoCapture,
                            onRunComplianceCheck = {
                                viewModel.runComplianceAndSave { savedId ->
                                    navController.navigate(routeResults(savedId))
                                }
                            },
                            showScanGuide = showScanGuide,
                            onOpenScanGuide = viewModel::openScanGuide,
                            onDismissScanGuide = viewModel::dismissScanGuide,
                            showOcrCoachMarks = showOcrCoachMarks,
                            onMaybeAutoShowOcrCoachMarks = viewModel::maybeShowOcrCoachMarksOnCameraOpen,
                            onOpenOcrCoachMarks = viewModel::openOcrCoachMarks,
                            onDismissOcrCoachMarks = viewModel::dismissOcrCoachMarks,
                            scanMode = scanMode,
                            onSelectScanMode = viewModel::setScanMode,
                            batchQueue = batchQueue,
                            isBatchProcessing = isBatchProcessing,
                            batchProgressText = batchProgressText,
                            onSequenceImageCaptured = { slot, uri ->
                                viewModel.addSequenceCapturedImage(uriString = uri, slot = slot)
                            },
                            onBulkGallerySelected = viewModel::addBulkGalleryImages,
                            onAddEmptyBatchProduct = viewModel::addEmptyBatchProduct,
                            onRenameBatchProduct = viewModel::renameBatchProduct,
                            onRemoveBatchProduct = viewModel::removeBatchProduct,
                            onSetBatchProductImage = viewModel::setBatchProductImage,
                            onRemoveBatchProductImage = viewModel::removeBatchProductImage,
                            onProcessBatchQueue = viewModel::processBatchQueue,
                            onClearBatchQueue = viewModel::clearBatchQueue,
                            onOpenBatchReport = { reportId ->
                                viewModel.openReportById(reportId)
                                navController.navigate(routeResults(reportId))
                            },
                            userAllergens = userAllergens,
                            onOpenAllergenManager = { showAllergenManagerDialog = true }
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        HistoryScreen(
                            scanHistory = scanHistory,
                            onOpenReport = { scanId ->
                                viewModel.openReportById(scanId)
                                navController.navigate(routeResults(scanId))
                            },
                            onDeleteScan = viewModel::deleteScan,
                            onClearHistory = viewModel::clearHistory,
                            onNavigateToScanner = { navigateToTab(ROUTE_SCANNER) },
                            userAllergens = userAllergens
                        )
                    }

                    composable(ROUTE_ABOUT) {
                        AboutScreen()
                    }

                    composable(
                        route = ROUTE_RESULTS_PATTERN,
                        arguments = listOf(navArgument("scanId") { type = NavType.LongType })
                    ) { entry ->
                        val scanId = entry.arguments?.getLong("scanId") ?: 0L
                        LaunchedEffect(scanId) {
                            if (activeReport?.id != scanId) {
                                viewModel.openReportById(scanId)
                            }
                        }
                        val resolvedReport = activeReport?.takeIf { it.id == scanId }
                            ?: scanHistory.firstOrNull { it.id == scanId }
                        ResultsScreen(
                            report = resolvedReport,
                            onBack = { navController.popBackStack() },
                            onScanAnother = {
                                viewModel.resetScanner()
                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                                navigateToTab(ROUTE_SCANNER)
                            },
                            userAllergens = userAllergens,
                            onOpenAllergenManager = { showAllergenManagerDialog = true }
                        )
                    }
                }
                }
            }
        }
    }
}
