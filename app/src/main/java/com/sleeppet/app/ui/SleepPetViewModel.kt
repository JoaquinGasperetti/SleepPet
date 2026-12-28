package com.sleeppet.app.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sleeppet.app.data.DailyMission
import com.sleeppet.app.data.DailyWellnessSnapshot
import com.sleeppet.app.data.GamificationPreferences
import com.sleeppet.app.data.GamificationState
import com.sleeppet.app.data.HealthAppEntry
import com.sleeppet.app.data.HealthConnectManager
import com.sleeppet.app.data.HealthConnectState
import com.sleeppet.app.data.HealthSyncDiagnostics
import com.sleeppet.app.data.MorningFeeling
import com.sleeppet.app.data.PetAccessory
import com.sleeppet.app.data.PetMood
import com.sleeppet.app.data.SleepEvaluation
import com.sleeppet.app.data.SleepRecordUi
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences
import com.sleeppet.app.data.UserProfile
import com.sleeppet.app.data.UserSleepGoal
import com.sleeppet.app.notifications.BedtimeNotificationReceiver
import com.sleeppet.app.notifications.SleepAlarmScheduler
import com.sleeppet.app.widget.SleepPetWidgetProvider
import com.sleeppet.app.worker.HealthSyncWorker
import com.sleeppet.app.data.ProgressBackupManager
import com.sleeppet.app.data.LumiScene
import com.sleeppet.app.watch.WearDataSyncManager
import com.sleeppet.app.watch.WatchWallpaperFormat
import com.sleeppet.app.watch.WatchNotificationHelper
import com.sleeppet.app.watch.LumiWallpaperExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class SleepPetUiState(
    val profile: UserProfile = UserProfile(),
    val goal: UserSleepGoal = UserSleepGoal(),
    val healthConnectState: HealthConnectState = HealthConnectState.AVAILABLE,
    val hasHealthReadPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isLoading: Boolean = false,
    val sessions: List<SleepRecordUi> = emptyList(),
    val wellness: DailyWellnessSnapshot = DailyWellnessSnapshot(),
    val supportedApps: List<HealthAppEntry> = emptyList(),
    val diagnostics: HealthSyncDiagnostics = HealthSyncDiagnostics(),
    val evaluation: SleepEvaluation = SleepScoreCalculator.evaluate(null, emptyList(), UserSleepGoal()),
    val gamification: GamificationState = GamificationState(),
    val missions: List<DailyMission> = emptyList(),
    val statusMessage: String? = null,
    val tapReaction: String? = null,
    val petTapCount: Int = 0,
    val backgroundSyncEnabled: Boolean = true
)

class SleepPetViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = UserPreferences(appContext)
    private val gamificationPrefs = GamificationPreferences(appContext)
    val healthConnectManager = HealthConnectManager(appContext)

    private val _uiState = MutableStateFlow(SleepPetUiState())
    val uiState: StateFlow<SleepPetUiState> = _uiState.asStateFlow()

    init {
        SleepAlarmScheduler.ensureChannels(appContext)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()
        val gState = gamificationPrefs.load()
        val eval = SleepScoreCalculator.evaluate(null, emptyList(), goal, profile.name)
        _uiState.update {
            it.copy(
                profile = profile,
                goal = goal,
                gamification = gState,
                missions = buildMissions(null, DailyWellnessSnapshot(), goal, gState),
                evaluation = eval,
                supportedApps = healthConnectManager.getSupportedHealthApps(),
                diagnostics = HealthSyncDiagnostics(sdkStatusLabel = healthConnectManager.sdkStatusDescription())
            )
        }
        val bgEnabled = HealthSyncWorker.isEnabled(appContext)
        if (bgEnabled) HealthSyncWorker.schedulePeriodicSync(appContext)
        _uiState.update { it.copy(backgroundSyncEnabled = bgEnabled) }
        refreshSystemStatus()
    }

    private fun buildMissions(
        primarySleep: SleepRecordUi?,
        wellness: DailyWellnessSnapshot,
        goal: UserSleepGoal,
        g: GamificationState
    ): List<DailyMission> {
        val targetMin = (goal.targetHours * 60f).roundToInt()
        val sleepDone = (primarySleep?.totalMinutes ?: 0L) >= (targetMin * 0.9f)
        val activityDone = (wellness.stepsToday ?: 0L) >= 6000L || wellness.exerciseMinutesToday >= 25L
        val calmDone = g.breathingDoneToday || g.tuckedInToday
        return listOf(
            DailyMission("sleep", "Dormir cerca de ${"%.1f".format(goal.targetHours)} h", 20, sleepDone),
            DailyMission("steps", "Sumar 6.000 pasos o 25m de ejercicio", 15, activityDone),
            DailyMission("calm", "Respirar con Lumi o arroparla hoy", 15, calmDone)
        )
    }

    private fun pushWidgetUpdate(eval: SleepEvaluation, latest: SleepRecordUi?, wellness: DailyWellnessSnapshot) {
        val sleepStr = latest?.formattedDuration() ?: "—"
        val stepsStr = wellness.stepsToday?.let {
            if (it >= 1000L) "${"%.1f".format(it / 1000f)}k" else "$it"
        } ?: "—"
        val streakDays = _uiState.value.gamification.streakDays
        SleepPetWidgetProvider.saveAndRefresh(
            appContext, eval.mood.displayName, sleepStr, stepsStr, wellness.stressLevel.label
        )
        WatchNotificationHelper.cacheLatestState(
            appContext, eval.mood, eval.score, sleepStr, streakDays
        )
        viewModelScope.launch {
            WearDataSyncManager.pushLumiState(
                appContext, eval.mood, eval.score, sleepStr, streakDays
            )
        }
    }

    fun refreshSystemStatus() {
        val hcState = healthConnectManager.checkAvailability()
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val exactAlarmOk = SleepAlarmScheduler.canScheduleExactAlarms(appContext)
        val gState = gamificationPrefs.load()

        _uiState.update {
            it.copy(
                healthConnectState = hcState,
                hasNotificationPermission = notifOk,
                canScheduleExactAlarms = exactAlarmOk,
                gamification = gState,
                supportedApps = healthConnectManager.getSupportedHealthApps(),
                diagnostics = it.diagnostics.copy(sdkStatusLabel = healthConnectManager.sdkStatusDescription())
            )
        }

        if (hcState == HealthConnectState.AVAILABLE && !_uiState.value.isLoading) {
            viewModelScope.launch {
                val readOk = runCatching { healthConnectManager.hasReadPermission() }.getOrDefault(false)
                _uiState.update { it.copy(hasHealthReadPermission = readOk) }
                if (readOk) syncRealSleepData()
            }
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        val readOk = granted.contains(healthConnectManager.readSleepPermission)
        _uiState.update {
            it.copy(
                hasHealthReadPermission = readOk,
                statusMessage = if (readOk) {
                    "Permisos concedidos (${granted.size}). Sincronizando..."
                } else {
                    "No se otorgó permiso de lectura de sueño en Health Connect."
                }
            )
        }
        if (granted.isNotEmpty()) syncRealSleepData()
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasNotificationPermission = granted,
                statusMessage = if (granted) "Notificaciones habilitadas." else "Notificaciones desactivadas."
            )
        }
    }

    fun completeOnboarding(
        name: String, age: Int, wakeHour: Int, wakeMinute: Int,
        enableBedtimeReminder: Boolean, enableWakeAlarm: Boolean
    ) {
        val cleanName = name.trim()
        val safeAge = age.coerceIn(5, 110)
        val recHours = UserSleepGoal.recommendedHoursForAge(safeAge)
        val tempGoal = UserSleepGoal(
            targetHours = recHours, targetWakeHour = wakeHour, targetWakeMinute = wakeMinute,
            bedtimeReminderEnabled = enableBedtimeReminder, wakeAlarmEnabled = enableWakeAlarm
        )
        val recBed = SleepScoreCalculator.computeRecommendedBedtime(tempGoal, 0L)
        val finalGoal = tempGoal.copy(targetBedtimeHour = recBed.hour, targetBedtimeMinute = recBed.minute)
        val profile = UserProfile(cleanName, safeAge, onboardingCompleted = true)
        prefs.saveProfile(profile)
        prefs.saveGoal(finalGoal)

        val primary = pickPrimarySleepSession(_uiState.value.sessions)
        val eval = SleepScoreCalculator.evaluate(primary, _uiState.value.sessions, finalGoal, profile.name, _uiState.value.wellness)
        _uiState.update { it.copy(profile = profile, goal = finalGoal, evaluation = eval) }
        applySchedules(finalGoal, eval, profile.name)
        val bgEnabled = HealthSyncWorker.isEnabled(appContext)
        if (bgEnabled) HealthSyncWorker.schedulePeriodicSync(appContext)
        _uiState.update { it.copy(backgroundSyncEnabled = bgEnabled) }
        refreshSystemStatus()
    }

    private fun pickPrimarySleepSession(sessions: List<SleepRecordUi>): SleepRecordUi? =
        sessions.firstOrNull { it.totalMinutes >= 180L } ?: sessions.firstOrNull()

    fun syncRealSleepData() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            val hcState = healthConnectManager.checkAvailability()
            if (hcState != HealthConnectState.AVAILABLE) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        healthConnectState = hcState,
                        statusMessage = "Health Connect no disponible o requiere actualización."
                    )
                }
                return@launch
            }

            runCatching {
                healthConnectManager.readAllWithDiagnostics(daysBack = 30)
            }.onSuccess { (realSessions, wellness, diag) ->
                val goal = _uiState.value.goal
                val profile = _uiState.value.profile
                val primary = pickPrimarySleepSession(realSessions)
                val eval = SleepScoreCalculator.evaluate(primary, realSessions, goal, profile.name, wellness)

                val targetMin = (goal.targetHours * 60f).roundToInt()
                val streak = realSessions.filter { it.totalMinutes >= 180L }
                    .takeWhile { it.totalMinutes >= (targetMin * 0.85f) }.size
                gamificationPrefs.updateStreak(streak)
                val gState = gamificationPrefs.load()
                val missions = buildMissions(primary, wellness, goal, gState)

                val hasSleep = diag.grantedMetricLabels.contains("Sueño")
                val msg = when {
                    realSessions.isNotEmpty() -> {
                        val src = diag.detectedSources.joinToString(", ").ifBlank { "Health Connect" }
                        "Actualizado: ${realSessions.size} sesiones ($src)."
                    }
                    !hasSleep -> "Concedé al menos el permiso de Sueño en Health Connect."
                    else -> "Sin sesiones de sueño en los últimos 30 días. Revisá Ajustes → Diagnóstico."
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasHealthReadPermission = hasSleep,
                        sessions = realSessions,
                        wellness = wellness,
                        diagnostics = diag,
                        evaluation = eval,
                        gamification = gState,
                        missions = missions,
                        statusMessage = msg
                    )
                }
                pushWidgetUpdate(eval, primary, wellness)
                if (goal.bedtimeReminderEnabled) {
                    SleepAlarmScheduler.scheduleBedtimeReminder(appContext, goal, eval.recommendedBedtime, profile.name)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Error al leer Health Connect: ${err.localizedMessage ?: "desconocido"}"
                    )
                }
            }
        }
    }

    fun onPetTapped() {
        val mood = _uiState.value.evaluation.mood
        val reaction = if (_uiState.value.gamification.isTuckedInVisual) {
            "Shhh... Lumi está calientita y lista para descansar."
        } else {
            when (mood) {
                PetMood.RADIANT, PetMood.ENERGETIC -> "¡Choca esos cinco! Hoy brillamos."
                PetMood.ATHLETIC -> "¡Vamos con todo! Qué gran energía."
                PetMood.ZEN, PetMood.PEACEFUL -> "*suspiro tranquilo* Qué lindo momento."
                PetMood.DREAMY -> "Todavía floto en sueños lindos..."
                PetMood.STRESSED -> "¿Respiramos un minuto juntos?"
                PetMood.OVERTRAINED -> "Mmm, necesito estirar y descansar un poco."
                PetMood.SLEEPY, PetMood.EXHAUSTED -> "*bostezo gigante* Me hacés mimos para aguantar..."
                else -> "¡Gracias por saludar, ${_uiState.value.profile.name.ifBlank { "amigo" }}!"
            }
        }
        _uiState.update { it.copy(petTapCount = it.petTapCount + 1, tapReaction = reaction) }
    }

    fun onBreathingCompleted() {
        val g = gamificationPrefs.markBreathingDone()
        val primary = pickPrimarySleepSession(_uiState.value.sessions)
        _uiState.update {
            it.copy(
                gamification = g,
                missions = buildMissions(primary, it.wellness, it.goal, g),
                tapReaction = "¡Qué alivio! Me siento mucho más calma (+15★).",
                statusMessage = "Sesión de respiración completada."
            )
        }
    }

    fun onToggleTuckIn() {
        val g = gamificationPrefs.toggleTuckedIn()
        val primary = pickPrimarySleepSession(_uiState.value.sessions)
        _uiState.update {
            it.copy(
                gamification = g,
                missions = buildMissions(primary, it.wellness, it.goal, g),
                tapReaction = if (g.isTuckedInVisual) "Buenas noches... gracias por arropame." else "¡Arriba! A empezar el día."
            )
        }
    }

    fun onSaveCheckIn(feeling: MorningFeeling, tags: Set<String>) {
        val g = gamificationPrefs.saveCheckIn(feeling, tags)
        _uiState.update {
            it.copy(
                gamification = g,
                statusMessage = "Check-in guardado (${feeling.label}) +10★."
            )
        }
    }

    fun onAccessoryClicked(accessory: PetAccessory) {
        val (g, msg) = gamificationPrefs.unlockOrEquip(accessory)
        _uiState.update { it.copy(gamification = g, statusMessage = msg) }
    }

    fun updateProfile(name: String, age: Int) {
        val updated = _uiState.value.profile.copy(name = name.trim(), age = age.coerceIn(5, 110))
        prefs.saveProfile(updated)
        recompute(updated, _uiState.value.goal)
    }

    fun updateGoal(transform: (UserSleepGoal) -> UserSleepGoal) {
        val updatedGoal = transform(_uiState.value.goal)
        prefs.saveGoal(updatedGoal)
        val eval = recompute(_uiState.value.profile, updatedGoal)
        applySchedules(updatedGoal, eval, _uiState.value.profile.name)
    }

    private fun recompute(profile: UserProfile, goal: UserSleepGoal): SleepEvaluation {
        val primary = pickPrimarySleepSession(_uiState.value.sessions)
        val eval = SleepScoreCalculator.evaluate(primary, _uiState.value.sessions, goal, profile.name, _uiState.value.wellness)
        _uiState.update {
            it.copy(
                profile = profile,
                goal = goal,
                evaluation = eval,
                missions = buildMissions(primary, it.wellness, goal, it.gamification)
            )
        }
        return eval
    }

    private fun applySchedules(goal: UserSleepGoal, eval: SleepEvaluation, name: String) {
        SleepAlarmScheduler.scheduleBedtimeReminder(appContext, goal, eval.recommendedBedtime, name)
        SleepAlarmScheduler.scheduleWakeAlarm(appContext, goal, name)
    }

    fun sendTestBedtimeNotification() {
        val state = _uiState.value
        val rec = state.evaluation.recommendedBedtime
        val intent = Intent(appContext, BedtimeNotificationReceiver::class.java).apply {
            action = SleepAlarmScheduler.ACTION_BEDTIME_REMINDER
            putExtra("user_name", state.profile.name)
            putExtra("bedtime_label", SleepScoreCalculator.formatTime(rec.hour, rec.minute))
            putExtra("minutes_before", state.goal.reminderMinutesBefore)
            putExtra("is_test", true)
        }
        appContext.sendBroadcast(intent)
        _uiState.update { it.copy(statusMessage = "Notificación interactiva de prueba enviada.") }
    }

    fun sendTestWakeAlarm() {
        SleepAlarmScheduler.scheduleTestAlarmInSeconds(appContext, 5, _uiState.value.profile.name)
        _uiState.update { it.copy(statusMessage = "Alarma de prueba programada en 5 segundos.") }
    }

    fun sendWatchPreviewNotification() {
        val current = _uiState.value
        val sleepStr = current.sessions.firstOrNull()?.formattedDuration() ?: "—"
        val streak = current.gamification.streakDays
        WatchNotificationHelper.cacheLatestState(
            appContext, current.evaluation.mood, current.evaluation.score, sleepStr, streak
        )
        WatchNotificationHelper.sendWatchPreview(
            appContext, current.evaluation.mood, current.evaluation.score, sleepStr, streak
        )
        viewModelScope.launch {
            val synced = WearDataSyncManager.pushLumiState(
                appContext, current.evaluation.mood, current.evaluation.score, sleepStr, streak
            )
            val suffix = if (synced) " y sincronizado con Wear OS" else ""
            _uiState.update { it.copy(statusMessage = "Vista previa enviada a tu reloj/banda$suffix.") }
        }
    }

    fun exportWatchWallpaper(format: WatchWallpaperFormat) {
        val current = _uiState.value
        val sleepStr = current.sessions.firstOrNull()?.formattedDuration() ?: "—"
        val result = LumiWallpaperExporter.exportToGallery(
            context = appContext,
            mood = current.evaluation.mood,
            score = current.evaluation.score,
            sleepLabel = sleepStr,
            streakDays = current.gamification.streakDays,
            format = format
        )
        val msg = result.getOrElse { "No se pudo guardar el fondo: ${it.message}" }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun onSceneClicked(scene: LumiScene) {
        val (next, msg) = gamificationPrefs.selectScene(scene)
        _uiState.update { it.copy(gamification = next, statusMessage = msg) }
    }

    fun setBackgroundSyncEnabled(enabled: Boolean) {
        HealthSyncWorker.setEnabled(appContext, enabled)
        _uiState.update {
            it.copy(
                backgroundSyncEnabled = enabled,
                statusMessage = if (enabled) "Sync en segundo plano activada (cada 6 h)." else "Sync en segundo plano pausada."
            )
        }
    }

    fun shareProgressBackup() {
        ProgressBackupManager.shareBackup(appContext)
        _uiState.update { it.copy(statusMessage = "Abriendo selector para guardar o compartir el respaldo JSON.") }
    }

    fun restoreProgressBackup(rawJson: String) {
        val result = ProgressBackupManager.importJson(appContext, rawJson)
        result.onSuccess { msg ->
            val profile = prefs.loadProfile()
            val goal = prefs.loadGoal()
            val gState = gamificationPrefs.load()
            val latest = _uiState.value.sessions.firstOrNull()
            val eval = SleepScoreCalculator.evaluate(latest, _uiState.value.sessions, goal, profile.name, _uiState.value.wellness)
            _uiState.update {
                it.copy(
                    profile = profile,
                    goal = goal,
                    gamification = gState,
                    evaluation = eval,
                    missions = buildMissions(latest, it.wellness, goal, gState),
                    statusMessage = msg
                )
            }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = "No se pudo restaurar: ${err.message}") }
        }
    }
}
