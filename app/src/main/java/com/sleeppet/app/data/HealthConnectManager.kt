package com.sleeppet.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class HealthSyncDiagnostics(
    val sdkStatusLabel: String = "Sin verificar",
    val totalRawRecords: Int = 0,
    val totalDisplayedRecords: Int = 0,
    val detectedSources: List<String> = emptyList(),
    val lastSyncTime: Instant? = null,
    val latestRecordEnd: Instant? = null,
    val errorDetail: String? = null
)

/**
 * Integración universal y robusta con Android Health Connect (solo lectura).
 * Corrige problemas comunes en dispositivos Samsung / One UI y otras marcas:
 * - No cachea un cliente null si Health Connect se instaló o actualizó después.
 * - Pagina con pageToken y ascendingOrder = false para traer siempre lo más reciente.
 * - Tolera desfases de reloj/zona horaria con un margen superior de +12 h.
 * - Deduplica sesiones superpuestas priorizando las que incluyen fases (profundo/REM).
 * - Soporta Health Connect integrado en Android 14+ y la app de Play Store en Android <= 13.
 */
class HealthConnectManager(private val context: Context) {

    val providerPackageName = "com.google.android.apps.healthdata"

    val readSleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)

    val permissions: Set<String> = setOf(readSleepPermission)

    /**
     * Obtiene el cliente dinámicamente para evitar quedar bloqueado en null si el usuario
     * instaló o actualizó Health Connect mientras la app estaba abierta.
     */
    private fun getClientOrNull(): HealthConnectClient? {
        if (checkAvailability() != HealthConnectState.AVAILABLE) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                HealthConnectClient.getOrCreate(context, providerPackageName)
            }
        }.getOrNull()
    }

    fun checkAvailability(): HealthConnectState {
        val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HealthConnectClient.getSdkStatus(context)
        } else {
            HealthConnectClient.getSdkStatus(context, providerPackageName)
        }
        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectState.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectState.NEEDS_UPDATE
            else -> HealthConnectState.UNAVAILABLE
        }
    }

    fun sdkStatusDescription(): String {
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            "Sistema (Android ${Build.VERSION.RELEASE})"
        } else {
            "App Play Store (Android ${Build.VERSION.RELEASE})"
        }
        val state = when (checkAvailability()) {
            HealthConnectState.AVAILABLE -> "Disponible"
            HealthConnectState.NEEDS_UPDATE -> "Requiere actualización"
            HealthConnectState.UNAVAILABLE -> "No disponible"
        }
        return "$state • $mode"
    }

    suspend fun hasReadPermission(): Boolean {
        val hc = getClientOrNull() ?: return false
        val granted = hc.permissionController.getGrantedPermissions()
        return granted.contains(readSleepPermission)
    }

    /**
     * Lee TODAS las sesiones reales de sueño paginando correctamente los últimos [daysBack] días.
     * Devuelve los registros limpios + un objeto de diagnóstico para detectar fácilmente si
     * Samsung Health (u otra app) todavía no escribió los datos en Health Connect.
     */
    suspend fun readSleepSessionsWithDiagnostics(
        daysBack: Long = 30
    ): Pair<List<SleepRecordUi>, HealthSyncDiagnostics> {
        val hc = getClientOrNull() ?: return emptyList<SleepRecordUi>() to HealthSyncDiagnostics(
            sdkStatusLabel = sdkStatusDescription(),
            lastSyncTime = Instant.now(),
            errorDetail = "Health Connect no está disponible o requiere actualización."
        )

        val zone = ZoneId.systemDefault()
        // Margen superior +12h para no omitir sesiones ante pequeños desfases de reloj o huso horario
        val end = Instant.now().plus(12, ChronoUnit.HOURS)
        val start = LocalDate.now(zone)
            .minusDays(daysBack + 1)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()

        val rawRecords = mutableListOf<SleepSessionRecord>()
        var pageToken: String? = null
        var safetyPages = 0

        do {
            val request = ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end),
                ascendingOrder = false,
                pageSize = 200,
                pageToken = pageToken
            )
            val response = hc.readRecords(request)
            rawRecords.addAll(response.records)
            pageToken = response.pageToken
            safetyPages++
        } while (!pageToken.isNullOrEmpty() && safetyPages < 15)

        val mapped = rawRecords
            .sortedWith(
                compareByDescending<SleepSessionRecord> { it.endTime }
                    .thenByDescending { it.stages.size }
            )
            .map { record ->
                SleepRecordUi(
                    id = record.metadata.id,
                    title = record.title ?: "Sesión de sueño",
                    startTime = record.startTime,
                    endTime = record.endTime,
                    sourcePackage = record.metadata.dataOrigin.packageName,
                    stages = record.stages
                        .sortedBy { it.startTime }
                        .map { stage ->
                            SleepStageBlock(
                                startTime = stage.startTime,
                                endTime = stage.endTime,
                                kind = mapStageType(stage.stage)
                            )
                        }
                )
            }

        val deduped = deduplicateOverlapping(mapped)
        val sources = rawRecords
            .map { knownHealthSourceLabel(it.metadata.dataOrigin.packageName) }
            .distinct()
            .sorted()

        val diag = HealthSyncDiagnostics(
            sdkStatusLabel = sdkStatusDescription(),
            totalRawRecords = rawRecords.size,
            totalDisplayedRecords = deduped.size,
            detectedSources = sources,
            lastSyncTime = Instant.now(),
            latestRecordEnd = deduped.firstOrNull()?.endTime,
            errorDetail = null
        )

        return deduped to diag
    }

    /**
     * Evita mostrar sesiones duplicadas (por ejemplo, cuando Samsung Health y Google Fit
     * sincronizan la misma noche) priorizando el registro con fases detalladas y mayor duración.
     */
    private fun deduplicateOverlapping(records: List<SleepRecordUi>): List<SleepRecordUi> {
        val result = mutableListOf<SleepRecordUi>()
        for (candidate in records) {
            val matchIndex = result.indexOfFirst { existing ->
                val overlapStart = maxOf(existing.startTime, candidate.startTime)
                val overlapEnd = minOf(existing.endTime, candidate.endTime)
                val overlapMinutes = ((overlapEnd.epochSecond - overlapStart.epochSecond) / 60L).coerceAtLeast(0L)
                val minLen = minOf(existing.totalInBedMinutes, candidate.totalInBedMinutes).coerceAtLeast(1L)
                overlapMinutes >= (minLen * 0.7f)
            }

            if (matchIndex == -1) {
                result.add(candidate)
            } else {
                val existing = result[matchIndex]
                val candidateIsBetter =
                    (candidate.hasDetailedStages && !existing.hasDetailedStages) ||
                        (candidate.hasDetailedStages == existing.hasDetailedStages &&
                            candidate.totalMinutes > existing.totalMinutes)
                if (candidateIsBetter) {
                    result[matchIndex] = candidate
                }
            }
        }
        return result.sortedByDescending { it.endTime }
    }

    /**
     * Lista apps de salud compatibles y marca cuáles están instaladas en el teléfono.
     */
    fun getSupportedHealthApps(): List<HealthAppEntry> {
        val catalog = listOf(
            HealthAppEntry("Samsung Health", "com.sec.android.app.shealth", "Galaxy Watch, Fit2/Fit3, Ring"),
            HealthAppEntry("Google Fit", "com.google.android.apps.fitness", "Wear OS y apps vinculadas"),
            HealthAppEntry("Fitbit", "com.fitbit.FitbitMobile", "Fitbit Charge, Inspire, Versa, Sense"),
            HealthAppEntry("Garmin Connect", "com.garmin.android.apps.connectmobile", "Venu, Forerunner, Fenix"),
            HealthAppEntry("Mi Fitness (Xiaomi)", "com.xiaomi.wearable", "Smart Band, Redmi Watch, Xiaomi Watch"),
            HealthAppEntry("Zepp (Amazfit)", "com.huami.watch.hmwatchmanager", "Amazfit GTR, GTS, Bip, Band"),
            HealthAppEntry("Oura", "com.ouraring.oura", "Oura Ring"),
            HealthAppEntry("Polar Flow", "fi.polar.polarflow", "Relojes Polar"),
            HealthAppEntry("Withings", "com.withings.wiscale2", "ScanWatch, Sleep Analyzer"),
            HealthAppEntry("WHOOP", "com.whoop.android", "WHOOP Band"),
            HealthAppEntry("Sleep as Android", "com.urbandroid.sleep", "Tracking desde teléfono y relojes"),
            HealthAppEntry("Health Sync", "nl.appyhapps.healthsync", "Puente para Huawei, Garmin y otras")
        )
        return catalog.map { entry ->
            entry.copy(isInstalled = isPackageInstalled(entry.packageName))
        }.sortedByDescending { it.isInstalled }
    }

    fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun openApp(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            val storeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(storeIntent) }
        }
    }

    fun openHealthConnectSettings() {
        val actions = listOf(
            HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS,
            "android.health.connect.action.HEALTH_CONNECT_SETTINGS",
            "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
        )
        for (action in actions) {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return
            }
        }
        openHealthConnectPlayStore()
    }

    fun openHealthConnectPlayStore() {
        val uriString =
            "market://details?id=$providerPackageName&url=healthconnect%3A%2F%2Fonboarding"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun mapStageType(stage: Int): SleepStageKind = when (stage) {
        SleepSessionRecord.STAGE_TYPE_AWAKE,
        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> SleepStageKind.AWAKE
        SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStageKind.LIGHT
        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStageKind.DEEP
        SleepSessionRecord.STAGE_TYPE_REM -> SleepStageKind.REM
        SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStageKind.SLEEPING
        else -> SleepStageKind.UNKNOWN
    }
}
