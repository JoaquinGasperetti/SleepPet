package com.sleeppet.app.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sleeppet.app.data.HealthAppEntry
import com.sleeppet.app.data.HealthConnectManager
import com.sleeppet.app.data.HealthConnectState
import com.sleeppet.app.data.HealthSyncDiagnostics
import com.sleeppet.app.data.SleepEvaluation
import com.sleeppet.app.data.SleepRecordUi
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences
import com.sleeppet.app.data.UserProfile
import com.sleeppet.app.data.UserSleepGoal
import com.sleeppet.app.notifications.BedtimeNotificationReceiver
import com.sleeppet.app.notifications.SleepAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SleepPetUiState(
    val profile: UserProfile = UserProfile(),
    val goal: UserSleepGoal = UserSleepGoal(),
    val healthConnectState: HealthConnectState = HealthConnectState.AVAILABLE,
    val hasHealthReadPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isLoading: Boolean = false,
    val sessions: List<SleepRecordUi> = emptyList(),
    val supportedApps: List<HealthAppEntry> = emptyList(),
    val diagnostics: HealthSyncDiagnostics = HealthSyncDiagnostics(),
    val evaluation: SleepEvaluation = SleepScoreCalculator.evaluate(null, emptyList(), UserSleepGoal()),
    val statusMessage: String? = null,
    val petTapCount: Int = 0
)

class SleepPetViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = UserPreferences(appContext)
    val healthConnectManager = HealthConnectManager(appContext)

    private val _uiState = MutableStateFlow(SleepPetUiState())
    val uiState: StateFlow<SleepPetUiState> = _uiState.asStateFlow()

    init {
        SleepAlarmScheduler.ensureChannels(appContext)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()
        val eval = SleepScoreCalculator.evaluate(null, emptyList(), goal, profile.name)
        _uiState.update {
            it.copy(
                profile = profile,
                goal = goal,
                evaluation = eval,
                supportedApps = healthConnectManager.getSupportedHealthApps(),
                diagnostics = HealthSyncDiagnostics(sdkStatusLabel = healthConnectManager.sdkStatusDescription())
            )
        }
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        val hcState = healthConnectManager.checkAvailability()
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
        val exactAlarmOk = SleepAlarmScheduler.canScheduleExactAlarms(appContext)

        _uiState.update {
            it.copy(
                healthConnectState = hcState,
                hasNotificationPermission = notifOk,
                canScheduleExactAlarms = exactAlarmOk,
                supportedApps = healthConnectManager.getSupportedHealthApps(),
                diagnostics = it.diagnostics.copy(sdkStatusLabel = healthConnectManager.sdkStatusDescription())
            )
        }

        if (hcState == HealthConnectState.AVAILABLE && !_uiState.value.isLoading) {
            viewModelScope.launch {
                val readOk = runCatching { healthConnectManager.hasReadPermission() }.getOrDefault(false)
                _uiState.update { it.copy(hasHealthReadPermission = readOk) }
                if (readOk) {
                    syncRealSleepData()
                }
            }
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        val readOk = granted.contains(healthConnectManager.readSleepPermission)
        _uiState.update {
            it.copy(
                hasHealthReadPermission = readOk,
                statusMessage = if (readOk) {
                    "Permiso concedido. Leyendo tus registros de sueño..."
                } else {
                    "No se otorgó permiso de lectura en Health Connect."
                }
            )
        }
        if (readOk) {
            syncRealSleepData()
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasNotificationPermission = granted,
                statusMessage = if (granted) {
                    "Notificaciones habilitadas."
                } else {
                    "Notificaciones desactivadas por el sistema."
                }
            )
        }
    }

    fun completeOnboarding(
        name: String,
        age: Int,
        wakeHour: Int,
        wakeMinute: Int,
        enableBedtimeReminder: Boolean,
        enableWakeAlarm: Boolean
    ) {
        val cleanName = name.trim()
        val safeAge = age.coerceIn(5, 110)
        val recommendedHours = UserSleepGoal.recommendedHoursForAge(safeAge)
        val tempGoal = UserSleepGoal(
            targetHours = recommendedHours,
            targetWakeHour = wakeHour,
            targetWakeMinute = wakeMinute,
            bedtimeReminderEnabled = enableBedtimeReminder,
            wakeAlarmEnabled = enableWakeAlarm
        )
        val recBed = SleepScoreCalculator.computeRecommendedBedtime(tempGoal, 0L)
        val finalGoal = tempGoal.copy(
            targetBedtimeHour = recBed.hour,
            targetBedtimeMinute = recBed.minute
        )
        val profile = UserProfile(
            name = cleanName,
            age = safeAge,
            onboardingCompleted = true
        )

        prefs.saveProfile(profile)
        prefs.saveGoal(finalGoal)

        val primary = pickPrimarySleepSession(_uiState.value.sessions)
        val eval = SleepScoreCalculator.evaluate(
            primary,
            _uiState.value.sessions,
            finalGoal,
            profile.name
        )

        _uiState.update {
            it.copy(profile = profile, goal = finalGoal, evaluation = eval)
        }
        applySchedules(finalGoal, eval, profile.name)
        refreshSystemStatus()
    }

    /**
     * Para el estado de ánimo de Lumi priorizamos la sesión principal más reciente (>= 3 h)
     * para evitar que una siesta corta pise el sueño de toda la noche.
     */
    private fun pickPrimarySleepSession(sessions: List<SleepRecordUi>): SleepRecordUi? {
        return sessions.firstOrNull { it.totalMinutes >= 180L } ?: sessions.firstOrNull()
    }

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
                        diagnostics = it.diagnostics.copy(
                            sdkStatusLabel = healthConnectManager.sdkStatusDescription(),
                            errorDetail = "Health Connect no disponible o requiere actualización."
                        ),
                        statusMessage = "Health Connect no está disponible o requiere actualización."
                    )
                }
                return@launch
            }

            val readOk = runCatching { healthConnectManager.hasReadPermission() }.getOrDefault(false)
            if (!readOk) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasHealthReadPermission = false,
                        diagnostics = it.diagnostics.copy(
                            sdkStatusLabel = healthConnectManager.sdkStatusDescription(),
                            errorDetail = "Falta permiso de lectura de sueño en Health Connect."
                        ),
                        statusMessage = "Concedé el permiso de lectura de sueño en Health Connect."
                    )
                }
                return@launch
            }

            runCatching {
                healthConnectManager.readSleepSessionsWithDiagnostics(daysBack = 30)
            }.onSuccess { (realSessions, diag) ->
                val goal = _uiState.value.goal
                val profile = _uiState.value.profile
                val primary = pickPrimarySleepSession(realSessions)
                val eval = SleepScoreCalculator.evaluate(
                    primary,
                    realSessions,
                    goal,
                    profile.name
                )
                val msg = when {
                    realSessions.isNotEmpty() -> {
                        val src = diag.detectedSources.joinToString(", ").ifBlank { "Health Connect" }
                        "Actualizado: ${realSessions.size} sesiones ($src)."
                    }
                    else ->
                        "Health Connect no tiene sesiones de los últimos 30 días. Revisá en Ajustes → Diagnóstico."
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasHealthReadPermission = true,
                        sessions = realSessions,
                        diagnostics = diag,
                        evaluation = eval,
                        statusMessage = msg
                    )
                }
                if (goal.bedtimeReminderEnabled) {
                    SleepAlarmScheduler.scheduleBedtimeReminder(
                        appContext, goal, eval.recommendedBedtime, profile.name
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        diagnostics = it.diagnostics.copy(
                            sdkStatusLabel = healthConnectManager.sdkStatusDescription(),
                            errorDetail = err.localizedMessage ?: err.javaClass.simpleName
                        ),
                        statusMessage = "Error al leer Health Connect: ${err.localizedMessage ?: "desconocido"}"
                    )
                }
            }
        }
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
        val eval = SleepScoreCalculator.evaluate(
            primary,
            _uiState.value.sessions,
            goal,
            profile.name
        )
        _uiState.update { it.copy(profile = profile, goal = goal, evaluation = eval) }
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
        _uiState.update { it.copy(statusMessage = "Notificación de prueba enviada.") }
    }

    fun sendTestWakeAlarm() {
        SleepAlarmScheduler.scheduleTestAlarmInSeconds(
            appContext, seconds = 5, userName = _uiState.value.profile.name
        )
        _uiState.update { it.copy(statusMessage = "Alarma de prueba programada en 5 segundos.") }
    }

    fun onPetTapped() {
        _uiState.update { it.copy(petTapCount = it.petTapCount + 1) }
    }
}
