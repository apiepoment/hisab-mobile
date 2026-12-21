package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthResult
import com.example.data.HisabRepository
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.HisabDatabase
import com.example.data.local.ObservationJournalEntity
import com.example.data.local.SavedLocationEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesStore
import com.example.domain.astronomy.ComparisonOp
import com.example.domain.astronomy.CustomCriteriaRule
import com.example.domain.astronomy.CustomMetric
import com.example.domain.astronomy.EclipseEvent
import com.example.domain.astronomy.EphemerisEngine
import com.example.domain.astronomy.ExtendedAstronomyEngine
import com.example.domain.astronomy.HisabCalculationConfig
import com.example.domain.astronomy.HisabCalculator
import com.example.domain.astronomy.HisabReport
import com.example.domain.astronomy.HijriDate
import com.example.domain.astronomy.IjtimakInfo
import com.example.domain.astronomy.MonthlyHijriPrediction
import com.example.domain.astronomy.ObserverLocation
import com.example.domain.astronomy.PrayerMethod
import com.example.domain.astronomy.PrayerTimesResult
import com.example.domain.astronomy.QiblaResult
import com.example.domain.astronomy.SunMoonMetrics
import com.example.domain.astronomy.TimeScale
import com.example.domain.astronomy.TwilightTimings
import com.example.domain.astronomy.VisibilityMapData
import com.example.domain.astronomy.WorshipAndCalendarEngine
import com.example.notifications.HisabReminderScheduler
import com.example.widget.HisabSummaryWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

enum class AppEntryStage {
    SPLASH,
    ONBOARDING,
    AUTH,
    MAIN,
}

enum class MainTab(val label: String) {
    HOME("Beranda"),
    HISAB("Hisab"),
    SKY("Langit"),
    CALENDAR("Kalender"),
    PROFILE("Profil"),
}

enum class SubScreen {
    NONE,
    WORSHIP,
    OBSERVATION,
    EDUCATION,
    HISTORY,
    VISIBILITY_MAP,
    AR_SKY_FINDER,
    ANNUAL_HIJRI,
    ECLIPSE,
}

data class DateYmd(val year: Int, val month: Int, val day: Int)

data class HisabUiState(
    val entryStage: AppEntryStage = AppEntryStage.SPLASH,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val selectedTab: MainTab = MainTab.HOME,
    val activeSubScreen: SubScreen = SubScreen.NONE,
    val today: DateYmd = currentLocalDate(),
    val targetDate: DateYmd = currentLocalDate(),
    val activeLocation: ObserverLocation = ObserverLocation.DEFAULT_JAKARTA,
    val config: HisabCalculationConfig = HisabCalculationConfig(),
    val customRules: List<CustomCriteriaRule> = HisabCalculator.defaultCustomRules(),
    val isCalculating: Boolean = false,
    val isCalculatingExtended: Boolean = false,
    val todayMetrics: SunMoonMetrics? = null,
    val nextIjtimak: IjtimakInfo? = null,
    val todayHijri: HijriDate = WorshipAndCalendarEngine.gregorianToHijri(
        currentLocalDate().year, currentLocalDate().month, currentLocalDate().day,
    ),
    val todayPrayers: PrayerTimesResult? = null,
    val qibla: QiblaResult? = null,
    val hisabReport: HisabReport? = null,
    val twilight: TwilightTimings? = null,
    val brightLimbAngleDeg: Double = 270.0,
    val visibilityMap: VisibilityMapData? = null,
    val selectedHijriYear: Int = WorshipAndCalendarEngine.gregorianToHijri(
        currentLocalDate().year, currentLocalDate().month, currentLocalDate().day,
    ).year,
    val annualHijriPredictions: List<MonthlyHijriPrediction> = emptyList(),
    val selectedEclipseYear: Int = currentLocalDate().year,
    val eclipses: List<EclipseEvent> = emptyList(),
    val toastMessage: String? = null,
)

private fun currentLocalDate(): DateYmd {
    val c = Calendar.getInstance()
    return DateYmd(
        year = c.get(Calendar.YEAR),
        month = c.get(Calendar.MONTH) + 1,
        day = c.get(Calendar.DAY_OF_MONTH),
    )
}

class HisabViewModel(application: Application) : AndroidViewModel(application) {

    private val db = HisabDatabase.getInstance(application)
    private val repository = HisabRepository(
        locationDao = db.savedLocationDao(),
        historyDao = db.calculationHistoryDao(),
        journalDao = db.observationJournalDao(),
        userDao = db.localUserDao(),
    )
    private val prefsStore = UserPreferencesStore(application)

    val preferences: StateFlow<UserPreferences> = prefsStore.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences(),
    )

    val savedLocations: StateFlow<List<SavedLocationEntity>> = repository.savedLocations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val calculationHistory: StateFlow<List<CalculationHistoryEntity>> = repository.calculationHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val observationJournals: StateFlow<List<ObservationJournalEntity>> = repository.observationJournals.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _uiState = MutableStateFlow(HisabUiState())
    val uiState: StateFlow<HisabUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.ensurePresetLocationsSeeded() }
        }
        viewModelScope.launch {
            combine(savedLocations, preferences) { locs, prefs ->
                val resolvedLoc = locs.firstOrNull { it.id == prefs.activeLocationId }?.toDomain()
                    ?: locs.firstOrNull()?.toDomain()
                    ?: ObserverLocation.DEFAULT_JAKARTA
                Pair(resolvedLoc, prefs)
            }.collect { (loc, prefs) ->
                val newConfig = _uiState.value.config.copy(
                    useRefraction = prefs.useRefraction,
                    useTopocentricForMabims = prefs.useTopocentricForMabims,
                    pressureMbar = prefs.pressureMbar,
                    temperatureC = prefs.temperatureC,
                )
                val today = currentLocalDate()
                _uiState.update {
                    it.copy(
                        today = today,
                        activeLocation = loc,
                        config = newConfig,
                        todayHijri = WorshipAndCalendarEngine.gregorianToHijri(
                            today.year, today.month, today.day, prefs.hijriOffsetDays,
                        ),
                    )
                }
                refreshDashboardAndCalculation(
                    loc = loc,
                    config = newConfig,
                    prayerMethod = prefs.prayerMethod,
                    isHanafiAsr = prefs.isHanafiAsr,
                )
                syncWidgetAndReminders(loc, prefs)
            }
        }
    }

    fun onSplashFinished() {
        viewModelScope.launch {
            val prefs = prefsStore.preferences.first()
            val next = when {
                !prefs.onboardingCompleted -> AppEntryStage.ONBOARDING
                !prefs.authResolved -> AppEntryStage.AUTH
                else -> AppEntryStage.MAIN
            }
            _uiState.update { it.copy(entryStage = next, authError = null) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsStore.setOnboardingCompleted(true)
            val prefs = prefsStore.preferences.first()
            val next = if (prefs.authResolved) AppEntryStage.MAIN else AppEntryStage.AUTH
            _uiState.update { it.copy(entryStage = next, authError = null) }
        }
    }

    fun replaySplash() {
        _uiState.update { it.copy(entryStage = AppEntryStage.SPLASH, activeSubScreen = SubScreen.NONE) }
    }

    fun replayOnboarding() {
        _uiState.update { it.copy(entryStage = AppEntryStage.ONBOARDING, activeSubScreen = SubScreen.NONE) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun loginWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            val result = withContext(Dispatchers.IO) {
                repository.loginLocalUser(email, password)
            }
            when (result) {
                is AuthResult.Success -> {
                    prefsStore.setLoggedInSession(result.email, result.fullName)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            entryStage = AppEntryStage.MAIN,
                            selectedTab = MainTab.HOME,
                            toastMessage = "Selamat datang, ${result.fullName}.",
                        )
                    }
                }

                is AuthResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun registerWithEmail(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            val result = withContext(Dispatchers.IO) {
                repository.registerLocalUser(fullName, email, password)
            }
            when (result) {
                is AuthResult.Success -> {
                    prefsStore.setLoggedInSession(result.email, result.fullName)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            entryStage = AppEntryStage.MAIN,
                            selectedTab = MainTab.HOME,
                            toastMessage = "Akun lokal berhasil dibuat untuk ${result.fullName}.",
                        )
                    }
                }

                is AuthResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun resetLocalPassword(email: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            val result = withContext(Dispatchers.IO) {
                repository.resetLocalPassword(email, newPassword)
            }
            when (result) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            toastMessage = "Kata sandi lokal berhasil diperbarui. Silakan masuk.",
                        )
                    }
                }

                is AuthResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authError = result.message) }
                }
            }
        }
    }

    fun continueOfflineGuest() {
        viewModelScope.launch {
            prefsStore.setGuestOfflineSession()
            _uiState.update {
                it.copy(
                    authError = null,
                    entryStage = AppEntryStage.MAIN,
                    selectedTab = MainTab.HOME,
                    toastMessage = "Masuk dalam Mode Offline (tanpa akun).",
                )
            }
        }
    }

    fun signOutToAuth() {
        viewModelScope.launch {
            prefsStore.clearAuthSession()
            _uiState.update {
                it.copy(
                    authError = null,
                    activeSubScreen = SubScreen.NONE,
                    entryStage = AppEntryStage.AUTH,
                )
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, activeSubScreen = SubScreen.NONE) }
    }

    fun openSubScreen(sub: SubScreen) {
        _uiState.update { it.copy(activeSubScreen = sub) }
    }

    fun closeSubScreen() {
        _uiState.update { it.copy(activeSubScreen = SubScreen.NONE) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setTargetDate(year: Int, month: Int, day: Int) {
        val clamped = DateYmd(year.coerceIn(1900, 2150), month.coerceIn(1, 12), day.coerceIn(1, 31))
        _uiState.update { it.copy(targetDate = clamped, visibilityMap = null) }
        recalculateHisab()
        if (_uiState.value.activeSubScreen == SubScreen.VISIBILITY_MAP) {
            computeVisibilityMap()
        }
    }

    fun shiftTargetDate(days: Int) {
        val d = _uiState.value.targetDate
        val c = Calendar.getInstance().apply {
            set(d.year, d.month - 1, d.day, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, days)
        }
        setTargetDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun selectLocation(location: ObserverLocation) {
        viewModelScope.launch {
            if (location.id > 0L) {
                prefsStore.setActiveLocationId(location.id)
            } else {
                _uiState.update { it.copy(activeLocation = location) }
                refreshDashboardAndCalculation(
                    loc = location,
                    config = _uiState.value.config,
                    prayerMethod = preferences.value.prayerMethod,
                    isHanafiAsr = preferences.value.isHanafiAsr,
                )
            }
        }
    }

    fun addCustomLocation(
        name: String,
        lat: Double,
        lon: Double,
        elevM: Double,
        utcOffset: Double,
    ) {
        val tzLabel = when {
            utcOffset == 7.0 -> "WIB (UTC+7)"
            utcOffset == 8.0 -> "WITA (UTC+8)"
            utcOffset == 9.0 -> "WIT (UTC+9)"
            utcOffset >= 0 -> "UTC+${String.format(Locale.US, "%.0f", utcOffset)}"
            else -> "UTC${String.format(Locale.US, "%.0f", utcOffset)}"
        }
        viewModelScope.launch {
            val newId = withContext(Dispatchers.IO) {
                repository.saveCustomLocation(
                    ObserverLocation(
                        name = name.trim(),
                        latitudeDeg = lat.coerceIn(-89.9, 89.9),
                        longitudeDeg = lon.coerceIn(-180.0, 180.0),
                        elevationMeters = elevM.coerceIn(0.0, 9000.0),
                        utcOffsetHours = utcOffset.coerceIn(-12.0, 14.0),
                        timezoneLabel = tzLabel,
                    ),
                )
            }
            prefsStore.setActiveLocationId(newId)
            _uiState.update { it.copy(toastMessage = "Lokasi \"$name\" tersimpan.") }
        }
    }

    fun deleteCustomLocation(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteCustomLocation(id) }
            if (preferences.value.activeLocationId == id) {
                prefsStore.setActiveLocationId(1L)
            }
        }
    }

    fun updateCalculationConfig(newConfig: HisabCalculationConfig) {
        _uiState.update { it.copy(config = newConfig) }
        viewModelScope.launch {
            prefsStore.setUseRefraction(newConfig.useRefraction)
            prefsStore.setUseTopocentric(newConfig.useTopocentricForMabims)
        }
        recalculateHisab()
    }

    fun addCustomRule(metric: CustomMetric, op: ComparisonOp, threshold: Double) {
        _uiState.update { it.copy(customRules = it.customRules + CustomCriteriaRule(metric, op, threshold)) }
        recalculateHisab()
    }

    fun removeCustomRule(index: Int) {
        _uiState.update { state ->
            state.copy(customRules = state.customRules.filterIndexed { i, _ -> i != index })
        }
        recalculateHisab()
    }

    fun jumpToNextIjtimakSunset() {
        val next = _uiState.value.nextIjtimak ?: return
        val localJd = next.jdUt + _uiState.value.activeLocation.utcOffsetHours / 24.0
        val dt = TimeScale.fromJulianDate(localJd)
        setTargetDate(dt.year, dt.month, dt.day)
        selectTab(MainTab.HISAB)
    }

    fun recalculateHisab() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isCalculating = true) }
            val (report, brightLimb) = withContext(Dispatchers.Default) {
                val r = HisabCalculator.calculate(
                    localYear = s.targetDate.year,
                    localMonth = s.targetDate.month,
                    localDay = s.targetDate.day,
                    observer = s.activeLocation,
                    config = s.config,
                    customRules = s.customRules,
                )
                r to ExtendedAstronomyEngine.brightLimbPositionAngleDeg(r.metrics)
            }
            _uiState.update {
                it.copy(
                    hisabReport = report,
                    brightLimbAngleDeg = brightLimb,
                    isCalculating = false,
                )
            }
        }
    }

    fun computeVisibilityMap() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingExtended = true) }
            val grid = withContext(Dispatchers.Default) {
                ExtendedAstronomyEngine.computeVisibilityGridIndonesia(
                    year = s.targetDate.year,
                    month = s.targetDate.month,
                    day = s.targetDate.day,
                    config = s.config,
                )
            }
            _uiState.update { it.copy(visibilityMap = grid, isCalculatingExtended = false) }
        }
    }

    fun loadAnnualHijri(hijriYear: Int) {
        val s = _uiState.value
        val clamped = hijriYear.coerceIn(1350, 1550)
        viewModelScope.launch {
            _uiState.update { it.copy(selectedHijriYear = clamped, isCalculatingExtended = true, annualHijriPredictions = emptyList()) }
            val preds = withContext(Dispatchers.Default) {
                ExtendedAstronomyEngine.computeAnnualHijriPredictions(clamped, s.activeLocation, s.config)
            }
            _uiState.update { it.copy(annualHijriPredictions = preds, isCalculatingExtended = false) }
        }
    }

    fun loadEclipses(gregorianYear: Int) {
        val s = _uiState.value
        val clamped = gregorianYear.coerceIn(1950, 2100)
        viewModelScope.launch {
            _uiState.update { it.copy(selectedEclipseYear = clamped, isCalculatingExtended = true, eclipses = emptyList()) }
            val list = withContext(Dispatchers.Default) {
                ExtendedAstronomyEngine.scanEclipsesForYear(clamped, s.activeLocation)
            }
            _uiState.update { it.copy(eclipses = list, isCalculatingExtended = false) }
        }
    }

    private fun refreshDashboardAndCalculation(
        loc: ObserverLocation,
        config: HisabCalculationConfig,
        prayerMethod: PrayerMethod,
        isHanafiAsr: Boolean,
    ) {
        val today = _uiState.value.today
        val target = _uiState.value.targetDate
        val rules = _uiState.value.customRules
        viewModelScope.launch {
            _uiState.update { it.copy(isCalculating = true) }
            val computed = withContext(Dispatchers.Default) {
                val nowJd = TimeScale.fromEpochMillisToJd(System.currentTimeMillis())
                val sunsetToday = EphemerisEngine.findSunsetJdUt(today.year, today.month, today.day, loc)
                val todayMetrics = EphemerisEngine.computeMetricsAt(nowJd, sunsetToday, loc, config)
                val nextIj = EphemerisEngine.findNextIjtimak(nowJd)
                val prayers = WorshipAndCalendarEngine.calculatePrayerTimes(
                    today.year, today.month, today.day, loc, prayerMethod, isHanafiAsr,
                )
                val qiblaBase = WorshipAndCalendarEngine.calculateQibla(loc)
                val rashdul = WorshipAndCalendarEngine.findRashdulQiblatLocalHour(
                    today.year, today.month, today.day, loc,
                )
                val twilight = ExtendedAstronomyEngine.computeTwilightTimings(
                    today.year, today.month, today.day, loc,
                )
                val report = HisabCalculator.calculate(
                    localYear = target.year,
                    localMonth = target.month,
                    localDay = target.day,
                    observer = loc,
                    config = config,
                    customRules = rules,
                )
                val brightLimb = ExtendedAstronomyEngine.brightLimbPositionAngleDeg(report.metrics)
                DashboardBundle(
                    todayMetrics = todayMetrics,
                    nextIjtimak = nextIj,
                    prayers = prayers,
                    qibla = qiblaBase.copy(rashdulQiblatLocalHour = rashdul),
                    twilight = twilight,
                    report = report,
                    brightLimbDeg = brightLimb,
                )
            }
            _uiState.update {
                it.copy(
                    todayMetrics = computed.todayMetrics,
                    nextIjtimak = computed.nextIjtimak,
                    todayPrayers = computed.prayers,
                    qibla = computed.qibla,
                    twilight = computed.twilight,
                    hisabReport = computed.report,
                    brightLimbAngleDeg = computed.brightLimbDeg,
                    isCalculating = false,
                )
            }
        }
    }

    private data class DashboardBundle(
        val todayMetrics: SunMoonMetrics,
        val nextIjtimak: IjtimakInfo,
        val prayers: PrayerTimesResult,
        val qibla: QiblaResult,
        val twilight: TwilightTimings,
        val report: HisabReport,
        val brightLimbDeg: Double,
    )

    private fun syncWidgetAndReminders(loc: ObserverLocation, prefs: UserPreferences) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                HisabSummaryWidget.refreshAll(getApplication())
                HisabReminderScheduler.syncAllReminders(
                    context = getApplication(),
                    location = loc,
                    prayerMethod = prefs.prayerMethod,
                    isHanafiAsr = prefs.isHanafiAsr,
                    remindPrayers = prefs.remindPrayers,
                    remindIjtimak = prefs.remindIjtimak,
                    remindRashdul = prefs.remindRashdulQiblat,
                )
            }
        }
    }

    fun saveCurrentReportToHistory() {
        val report = _uiState.value.hisabReport ?: return
        val d = _uiState.value.targetDate
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveCalculation(d.year, d.month, d.day, report)
            }
            _uiState.update { it.copy(toastMessage = "Hasil hisab disimpan ke riwayat lokal.") }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteHistory(id) }
        }
    }

    fun loadHistoryItem(item: CalculationHistoryEntity) {
        val loc = ObserverLocation(
            name = item.locationName,
            latitudeDeg = item.latitudeDeg,
            longitudeDeg = item.longitudeDeg,
            elevationMeters = item.elevationMeters,
            utcOffsetHours = _uiState.value.activeLocation.utcOffsetHours,
            timezoneLabel = _uiState.value.activeLocation.timezoneLabel,
        )
        _uiState.update {
            it.copy(
                activeLocation = loc,
                targetDate = DateYmd(item.targetYear, item.targetMonth, item.targetDay),
                selectedTab = MainTab.HISAB,
                activeSubScreen = SubScreen.NONE,
            )
        }
        recalculateHisab()
    }

    fun saveObservation(
        title: String,
        observerName: String,
        skyCondition: String,
        instrument: String,
        visibilityStatus: String,
        notes: String,
        photoUri: String?,
    ) {
        val loc = _uiState.value.activeLocation
        val d = _uiState.value.today
        val dateStr = WorshipAndCalendarEngine.formatGregorianDate(d.year, d.month, d.day)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveObservation(
                    ObservationJournalEntity(
                        title = title.trim().ifEmpty { "Observasi Hilal" },
                        observerName = observerName.trim().ifEmpty { preferences.value.observerDisplayName },
                        locationName = loc.name,
                        latitudeDeg = loc.latitudeDeg,
                        longitudeDeg = loc.longitudeDeg,
                        observedDateLabel = dateStr,
                        skyCondition = skyCondition,
                        instrument = instrument,
                        visibilityStatus = visibilityStatus,
                        notes = notes.trim(),
                        photoUri = photoUri,
                    ),
                )
            }
            _uiState.update { it.copy(toastMessage = "Catatan observasi tersimpan.") }
        }
    }

    fun deleteObservation(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteObservation(id) }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkMode(enabled) }
    }

    fun setRedLightMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setRedLightMode(enabled)
            _uiState.update {
                it.copy(
                    toastMessage = if (enabled) "Mode Malam Merah aktif untuk adaptasi gelap mata." else "Mode Malam Merah dinonaktifkan.",
                )
            }
        }
    }

    fun setAtmosphericParams(pressureMbar: Double, temperatureC: Double) {
        viewModelScope.launch {
            prefsStore.setAtmosphericParams(pressureMbar, temperatureC)
            _uiState.update {
                it.copy(
                    config = it.config.copy(pressureMbar = pressureMbar, temperatureC = temperatureC),
                    toastMessage = String.format(Locale.US, "Refraksi diperbarui: %.0f mbar, %.1f°C", pressureMbar, temperatureC),
                )
            }
        }
    }

    fun setReminders(prayers: Boolean? = null, ijtimak: Boolean? = null, rashdul: Boolean? = null) {
        viewModelScope.launch {
            prefsStore.setReminders(prayers = prayers, ijtimak = ijtimak, rashdul = rashdul)
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun setPrayerMethod(method: PrayerMethod) {
        viewModelScope.launch { prefsStore.setPrayerMethod(method) }
    }

    fun setHanafiAsr(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setHanafiAsr(enabled) }
    }

    fun setHijriOffsetDays(offset: Int) {
        viewModelScope.launch { prefsStore.setHijriOffsetDays(offset) }
    }

    fun setObserverDisplayName(name: String) {
        viewModelScope.launch { prefsStore.setObserverName(name) }
    }

    fun buildShareReportText(): String {
        val s = _uiState.value
        val report = s.hisabReport ?: return "Belum ada hasil perhitungan."
        val m = report.metrics
        val loc = report.location
        val dStr = WorshipAndCalendarEngine.formatGregorianDate(s.targetDate.year, s.targetDate.month, s.targetDate.day)
        val sunsetStr = WorshipAndCalendarEngine.formatJdToLocalTime(m.sunsetJdUt, loc.utcOffsetHours)
        val ijtimakStr = WorshipAndCalendarEngine.formatJdToLocalTime(m.ijtimak.jdUt, loc.utcOffsetHours, includeDate = true)
        return buildString {
            appendLine("LAPORAN HISAB MOBILE")
            appendLine("Calculate the Sky. Understand the Hilal.")
            appendLine("----------------------------------------")
            appendLine("Tanggal: $dStr")
            appendLine("Lokasi : ${loc.name} (${String.format(Locale.US, "%.4f", loc.latitudeDeg)}°, ${String.format(Locale.US, "%.4f", loc.longitudeDeg)}°, ${loc.elevationMeters.toInt()} m)")
            appendLine("Ghurub : $sunsetStr ${loc.timezoneLabel}")
            appendLine("Ijtimak: $ijtimakStr ${loc.timezoneLabel}")
            appendLine()
            appendLine("PARAMETER UTAMA:")
            appendLine("- Tinggi Bulan (topo apparent): ${String.format(Locale.US, "%.3f", m.moon.topocentricApparentAltDeg)}°")
            appendLine("- Tinggi Bulan (geosentrik)   : ${String.format(Locale.US, "%.3f", m.moon.geocentricAltDeg)}°")
            appendLine("- Elongasi (topo / geo)       : ${String.format(Locale.US, "%.3f", m.topocentricElongationDeg)}° / ${String.format(Locale.US, "%.3f", m.geocentricElongationDeg)}°")
            appendLine("- ARCV (geometris)            : ${String.format(Locale.US, "%.3f", m.arcvGeometricDeg)}°")
            appendLine("- Beda Azimut (DAZ)           : ${String.format(Locale.US, "%.2f", m.dazDeg)}°")
            appendLine("- Umur Bulan                  : ${String.format(Locale.US, "%.2f", m.moonAgeHours)} jam")
            appendLine("- Iluminasi                   : ${String.format(Locale.US, "%.2f", m.illuminationPercent)}%")
            appendLine("- Lama Hilal (Lag)            : ${m.moonsetLagMinutes?.let { String.format(Locale.US, "%.1f menit", it) } ?: "0 menit"}")
            appendLine()
            appendLine("EVALUASI KRITERIA (INDEPENDEN):")
            report.criteriaResults.forEach { c ->
                appendLine("- ${c.name} [${c.version}]: ${c.status.labelId} (${c.zoneLabel ?: "-"}) — ${c.primaryValueLabel}")
            }
            appendLine()
            appendLine("Sumber Engine: ${m.metadata.engineVersion}")
            appendLine("Efemeris     : ${m.metadata.providerName}")
            appendLine("Catatan      : Prediksi astronomi tidak menggantikan keputusan otoritas resmi atau hasil rukyat aktual.")
        }
    }
}
