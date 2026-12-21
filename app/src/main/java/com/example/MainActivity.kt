package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.example.export.HisabExporter
import com.example.ui.AppEntryStage
import com.example.ui.HisabViewModel
import com.example.ui.MainTab
import com.example.ui.SubScreen
import com.example.ui.screens.AnnualHijriScreen
import com.example.ui.screens.ArSkyFinderScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.EclipseScreen
import com.example.ui.screens.EducationScreen
import com.example.ui.screens.HisabScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationPickerDialog
import com.example.ui.screens.ObservationScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SkyScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VisibilityMapScreen
import com.example.ui.screens.WorshipScreen
import com.example.ui.theme.HisabMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HisabMobileApp()
        }
    }
}

@Composable
fun HisabMobileApp(viewModel: HisabViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val locations by viewModel.savedLocations.collectAsStateWithLifecycle()
    val history by viewModel.calculationHistory.collectAsStateWithLifecycle()
    val journals by viewModel.observationJournals.collectAsStateWithLifecycle()

    var showLocationDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    HisabMobileTheme(darkTheme = prefs.darkModeEnabled || prefs.redLightModeEnabled) {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = state.entryStage,
                animationSpec = tween(durationMillis = 320),
                label = "entryStageCrossfade",
            ) { stage ->
                when (stage) {
                AppEntryStage.SPLASH -> {
                    SplashScreen(onFinished = viewModel::onSplashFinished)
                }

                AppEntryStage.ONBOARDING -> {
                    OnboardingScreen(onComplete = viewModel::completeOnboarding)
                }

                AppEntryStage.AUTH -> {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { innerPadding ->
                        AuthScreen(
                            isLoading = state.authLoading,
                            errorMessage = state.authError,
                            onClearError = viewModel::clearAuthError,
                            onLogin = viewModel::loginWithEmail,
                            onRegister = viewModel::registerWithEmail,
                            onResetPassword = viewModel::resetLocalPassword,
                            onContinueOffline = viewModel::continueOfflineGuest,
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }

                AppEntryStage.MAIN -> {
                    val showBottomBar = state.activeSubScreen == SubScreen.NONE

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (showBottomBar) {
                                HisabBottomBar(
                                    selectedTab = state.selectedTab,
                                    onSelectTab = viewModel::selectTab,
                                )
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            when (state.activeSubScreen) {
                                SubScreen.WORSHIP -> WorshipScreen(
                                    state = state,
                                    prayerMethod = prefs.prayerMethod,
                                    isHanafiAsr = prefs.isHanafiAsr,
                                    onBack = viewModel::closeSubScreen,
                                    onSelectMethod = viewModel::setPrayerMethod,
                                    onToggleHanafi = viewModel::setHanafiAsr,
                                )

                                SubScreen.OBSERVATION -> ObservationScreen(
                                    state = state,
                                    defaultObserverName = prefs.observerDisplayName,
                                    journals = journals,
                                    onBack = viewModel::closeSubScreen,
                                    onSave = viewModel::saveObservation,
                                    onDelete = viewModel::deleteObservation,
                                )

                                SubScreen.EDUCATION -> EducationScreen(
                                    onBack = viewModel::closeSubScreen,
                                )

                                SubScreen.HISTORY -> HistoryScreen(
                                    history = history,
                                    onBack = viewModel::closeSubScreen,
                                    onLoad = viewModel::loadHistoryItem,
                                    onDelete = viewModel::deleteHistoryItem,
                                )

                                SubScreen.VISIBILITY_MAP -> VisibilityMapScreen(
                                    state = state,
                                    onBack = viewModel::closeSubScreen,
                                    onSelectDate = viewModel::setTargetDate,
                                    onRefreshMap = viewModel::computeVisibilityMap,
                                    onUseCoordinateForHisab = { lat, lon ->
                                        val offset = when {
                                            lon < 115.0 -> 7.0
                                            lon < 126.0 -> 8.0
                                            else -> 9.0
                                        }
                                        val tzLabel = when (offset) {
                                            7.0 -> "WIB (UTC+7)"
                                            8.0 -> "WITA (UTC+8)"
                                            else -> "WIT (UTC+9)"
                                        }
                                        val latTag = String.format(java.util.Locale.US, "%.2f°%s", kotlin.math.abs(lat), if (lat >= 0) "LU" else "LS")
                                        val lonTag = String.format(java.util.Locale.US, "%.2f°%s", kotlin.math.abs(lon), if (lon >= 0) "BT" else "BB")
                                        viewModel.selectLocation(
                                            com.example.domain.astronomy.ObserverLocation(
                                                id = 0L,
                                                name = "Titik Peta ($latTag, $lonTag)",
                                                latitudeDeg = lat,
                                                longitudeDeg = lon,
                                                elevationMeters = 10.0,
                                                utcOffsetHours = offset,
                                                timezoneLabel = tzLabel,
                                            ),
                                        )
                                        viewModel.selectTab(MainTab.HISAB)
                                    },
                                )

                                SubScreen.AR_SKY_FINDER -> ArSkyFinderScreen(
                                    state = state,
                                    onBack = viewModel::closeSubScreen,
                                )

                                SubScreen.ANNUAL_HIJRI -> AnnualHijriScreen(
                                    state = state,
                                    onBack = viewModel::closeSubScreen,
                                    onChangeYear = viewModel::loadAnnualHijri,
                                    onOpenMonthHisab = { y, m, d ->
                                        viewModel.setTargetDate(y, m, d)
                                        viewModel.selectTab(MainTab.HISAB)
                                    },
                                    onExportCsv = {
                                        if (state.annualHijriPredictions.isNotEmpty()) {
                                            val uri = HisabExporter.exportAnnualHijriCsv(
                                                context = context,
                                                predictions = state.annualHijriPredictions,
                                                hijriYear = state.selectedHijriYear,
                                                locationName = state.activeLocation.name,
                                            )
                                            HisabExporter.shareFileUri(
                                                context, uri, "text/csv",
                                                "Hisab 12 Bulan ${state.selectedHijriYear} H (CSV)",
                                            )
                                        }
                                    },
                                )

                                SubScreen.ECLIPSE -> EclipseScreen(
                                    state = state,
                                    onBack = viewModel::closeSubScreen,
                                    onChangeYear = viewModel::loadEclipses,
                                )

                                SubScreen.NONE -> when (state.selectedTab) {
                                    MainTab.HOME -> HomeScreen(
                                        state = state,
                                        history = history,
                                        onSelectTab = viewModel::selectTab,
                                        onOpenSubScreen = viewModel::openSubScreen,
                                        onJumpToIjtimak = viewModel::jumpToNextIjtimakSunset,
                                        onOpenLocationPicker = { showLocationDialog = true },
                                        onOpenHistoryItem = viewModel::loadHistoryItem,
                                    )

                                    MainTab.HISAB -> HisabScreen(
                                        state = state,
                                        onSelectDate = viewModel::setTargetDate,
                                        onShiftDate = viewModel::shiftTargetDate,
                                        onOpenLocationPicker = { showLocationDialog = true },
                                        onUpdateConfig = viewModel::updateCalculationConfig,
                                        onAddCustomRule = viewModel::addCustomRule,
                                        onRemoveCustomRule = viewModel::removeCustomRule,
                                        onSaveReport = viewModel::saveCurrentReportToHistory,
                                        onShareReport = {
                                            val text = viewModel.buildShareReportText()
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Hisab Hilal — HISAB Mobile")
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Bagikan Laporan Hisab"))
                                        },
                                        onExportPdf = {
                                            val r = state.hisabReport ?: return@HisabScreen
                                            val uri = HisabExporter.exportHisabPdf(context, r, state.targetDate)
                                            HisabExporter.shareFileUri(context, uri, "application/pdf", "Laporan Hisab Hilal (PDF)")
                                        },
                                        onExportCsv = {
                                            val r = state.hisabReport ?: return@HisabScreen
                                            val uri = HisabExporter.exportEphemerisCsv(context, r, state.targetDate)
                                            HisabExporter.shareFileUri(context, uri, "text/csv", "Data Efemeris 24 Jam (CSV)")
                                        },
                                        onRecalculate = viewModel::recalculateHisab,
                                    )

                                    MainTab.SKY -> SkyScreen(
                                        state = state,
                                        onApplyAtmosphere = viewModel::setAtmosphericParams,
                                    )

                                    MainTab.CALENDAR -> CalendarScreen(
                                        state = state,
                                        hijriOffsetDays = prefs.hijriOffsetDays,
                                        onOffsetChange = viewModel::setHijriOffsetDays,
                                        onJumpToDateHisab = { y, m, d ->
                                            viewModel.setTargetDate(y, m, d)
                                            viewModel.selectTab(MainTab.HISAB)
                                        },
                                    )

                                    MainTab.PROFILE -> ProfileScreen(
                                        state = state,
                                        preferences = prefs,
                                        historyCount = history.size,
                                        journalCount = journals.size,
                                        onToggleDarkMode = viewModel::setDarkMode,
                                        onToggleRedLightMode = viewModel::setRedLightMode,
                                        onUpdateReminders = viewModel::setReminders,
                                        onNotifyMessage = viewModel::showToast,
                                        onOpenLocationPicker = { showLocationDialog = true },
                                        onOpenSubScreen = viewModel::openSubScreen,
                                        onReplaySplash = viewModel::replaySplash,
                                        onReplayOnboarding = viewModel::replayOnboarding,
                                        onLogoutOrOpenAuth = viewModel::signOutToAuth,
                                    )
                                }
                            }
                        }
                    }

                    if (showLocationDialog) {
                        LocationPickerDialog(
                            locations = locations,
                            activeLocationId = state.activeLocation.id,
                            onDismiss = { showLocationDialog = false },
                            onSelect = viewModel::selectLocation,
                            onAddCustom = viewModel::addCustomLocation,
                            onDeleteCustom = viewModel::deleteCustomLocation,
                        )
                    }
                }
            }
            }

            // Non-blocking Red-Light Observatory Mode overlay to preserve scotopic (night) vision
            if (prefs.redLightModeEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55AA0000)),
                )
            }
        }
    }
}

@Composable
private fun HisabBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                MainTab.HISAB -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
                MainTab.SKY -> if (selected) Icons.Filled.Public else Icons.Outlined.Public
                MainTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                MainTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
