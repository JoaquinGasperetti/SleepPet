package com.sleeppet.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sleeppet.app.data.HealthConnectManager
import com.sleeppet.app.data.HealthConnectState
import com.sleeppet.app.data.MockSleepData
import com.sleeppet.app.data.SimulationPreset
import com.sleeppet.app.data.SleepEvaluation
import com.sleeppet.app.data.SleepRecordUi
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserSleepGoal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SleepPetUiState(
    val healthConnectState: HealthConnectState = HealthConnectState.AVAILABLE,
    val hasReadPermission: Boolean = false,
    val hasWritePermission: Boolean = false,
    val isLoading: Boolean = false,
    val useSimulatorMode: Boolean = true,
    val activePreset: SimulationPreset = SimulationPreset.OPTIMAL,
    val goal: UserSleepGoal = UserSleepGoal(),
    val sessions: List<SleepRecordUi> = MockSleepData.buildWeeklyHistory(SimulationPreset.OPTIMAL),
    val evaluation: SleepEvaluation = SleepScoreCalculator.evaluate(
        MockSleepData.buildSession(SimulationPreset.OPTIMAL)
    ),
    val statusMessage: String? = null,
    val petTapCount: Int = 0
)

class SleepPetViewModel(application: Application) : AndroidViewModel(application) {

    val healthConnectManager = HealthConnectManager(application.applicationContext)

    private val _uiState = MutableStateFlow(SleepPetUiState())
    val uiState: StateFlow<SleepPetUiState> = _uiState.asStateFlow()

    init {
        refreshHealthConnectStatus()
    }

    fun refreshHealthConnectStatus() {
        val state = healthConnectManager.checkAvailability()
        _uiState.update { it.copy(healthConnectState = state) }

        if (state == HealthConnectState.AVAILABLE) {
            viewModelScope.launch {
                val readOk = runCatching { healthConnectManager.hasReadPermission() }.getOrDefault(false)
                val allOk = runCatching { healthConnectManager.hasAllPermissions() }.getOrDefault(false)
                _uiState.update {
                    it.copy(
                        hasReadPermission = readOk,
                        hasWritePermission = allOk
                    )
                }
                if (readOk && !_uiState.value.useSimulatorMode) {
                    syncRealSleepData()
                }
            }
        }
    }

    fun onPermissionsResult(granted: Set<String>) {
        val readOk = granted.contains(healthConnectManager.readSleepPermission)
        val allOk = granted.containsAll(healthConnectManager.permissions)
        _uiState.update {
            it.copy(
                hasReadPermission = readOk,
                hasWritePermission = allOk,
                useSimulatorMode = !readOk,
                statusMessage = if (readOk) {
                    "¡Health Connect vinculado! Buscando datos de tu Galaxy Fit2..."
                } else {
                    "Permiso denegado. Podés seguir probando con el simulador."
                }
            )
        }
        if (readOk) {
            syncRealSleepData()
        }
    }

    fun setSimulatorMode(enabled: Boolean) {
        if (enabled) {
            val preset = _uiState.value.activePreset
            val mockSessions = MockSleepData.buildWeeklyHistory(preset)
            val eval = SleepScoreCalculator.evaluate(mockSessions.firstOrNull(), _uiState.value.goal)
            _uiState.update {
                it.copy(
                    useSimulatorMode = true,
                    sessions = mockSessions,
                    evaluation = eval,
                    statusMessage = "Modo simulador activo: probando noches de ejemplo."
                )
            }
        } else {
            _uiState.update { it.copy(useSimulatorMode = false) }
            syncRealSleepData()
        }
    }

    fun selectSimulationPreset(preset: SimulationPreset) {
        val mockSessions = MockSleepData.buildWeeklyHistory(preset)
        val eval = SleepScoreCalculator.evaluate(mockSessions.firstOrNull(), _uiState.value.goal)
        _uiState.update {
            it.copy(
                useSimulatorMode = true,
                activePreset = preset,
                sessions = mockSessions,
                evaluation = eval,
                statusMessage = "Simulando noche: ${preset.label}"
            )
        }
    }

    fun syncRealSleepData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            if (!_uiState.value.hasReadPermission) {
                val readOk = runCatching { healthConnectManager.hasReadPermission() }.getOrDefault(false)
                if (!readOk) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasReadPermission = false,
                            statusMessage = "Primero concedé permiso de lectura en Health Connect."
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(hasReadPermission = true) }
            }

            runCatching {
                healthConnectManager.readSleepSessions(daysBack = 14)
            }.onSuccess { realSessions ->
                val eval = SleepScoreCalculator.evaluate(realSessions.firstOrNull(), _uiState.value.goal)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        useSimulatorMode = false,
                        sessions = realSessions,
                        evaluation = eval,
                        statusMessage = if (realSessions.isNotEmpty()) {
                            "Sincronizadas ${realSessions.size} sesiones desde Health Connect."
                        } else {
                            "No se encontraron sesiones de sueño en los últimos 14 días. Verificá Samsung Health."
                        }
                    )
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

    fun injectTestSessionToHealthConnect() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                healthConnectManager.insertSampleSessionIntoHealthConnect(_uiState.value.activePreset)
            }.onSuccess { ok ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = if (ok) {
                            "Sesión de prueba escrita en Health Connect. ¡Ahora tocá Sincronizar!"
                        } else {
                            "No se pudo escribir la sesión de prueba."
                        }
                    )
                }
                if (ok) {
                    syncRealSleepData()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Falta permiso de escritura en Health Connect: ${err.localizedMessage ?: ""}"
                    )
                }
            }
        }
    }

    fun updateTargetHours(hours: Float) {
        val newGoal = _uiState.value.goal.copy(targetHours = hours)
        val eval = SleepScoreCalculator.evaluate(_uiState.value.sessions.firstOrNull(), newGoal)
        _uiState.update { it.copy(goal = newGoal, evaluation = eval) }
    }

    fun updateTargetBedtimeHour(hour: Int) {
        val newGoal = _uiState.value.goal.copy(targetBedtimeHour = hour)
        val eval = SleepScoreCalculator.evaluate(_uiState.value.sessions.firstOrNull(), newGoal)
        _uiState.update { it.copy(goal = newGoal, evaluation = eval) }
    }

    fun onPetTapped() {
        _uiState.update { it.copy(petTapCount = it.petTapCount + 1) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
