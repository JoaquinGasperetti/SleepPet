package com.sleeppet.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Encapsula toda la comunicación con Android Health Connect.
 * Flujo Samsung: Galaxy Fit2 -> Samsung Health -> Health Connect -> SleepPet.
 */
class HealthConnectManager(private val context: Context) {

    val providerPackageName = "com.google.android.apps.healthdata"

    val readSleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val writeSleepPermission = HealthPermission.getWritePermission(SleepSessionRecord::class)

    val permissions: Set<String> = setOf(
        readSleepPermission,
        writeSleepPermission
    )

    private val client: HealthConnectClient? by lazy {
        if (checkAvailability() == HealthConnectState.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    fun checkAvailability(): HealthConnectState {
        return when (HealthConnectClient.getSdkStatus(context, providerPackageName)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectState.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectState.NEEDS_UPDATE
            else -> HealthConnectState.UNAVAILABLE
        }
    }

    suspend fun hasReadPermission(): Boolean {
        val hc = client ?: return false
        val granted = hc.permissionController.getGrantedPermissions()
        return granted.contains(readSleepPermission)
    }

    suspend fun hasAllPermissions(): Boolean {
        val hc = client ?: return false
        val granted = hc.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    /**
     * Lee las sesiones de sueño de los últimos [daysBack] días.
     * Arranca un día antes a las 12:00 para no recortar sesiones que empiezan antes de medianoche.
     */
    suspend fun readSleepSessions(daysBack: Long = 14): List<SleepRecordUi> {
        val hc = client ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val start = LocalDate.now(zone)
            .minusDays(daysBack + 1)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()

        val response = hc.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, now)
            )
        )

        return response.records
            .sortedByDescending { it.endTime }
            .map { record ->
                SleepRecordUi(
                    id = record.metadata.id,
                    title = record.title ?: "Sesión de sueño",
                    startTime = record.startTime,
                    endTime = record.endTime,
                    sourcePackage = record.metadata.dataOrigin.packageName,
                    stages = record.stages.map { stage ->
                        SleepStageBlock(
                            startTime = stage.startTime,
                            endTime = stage.endTime,
                            kind = mapStageType(stage.stage)
                        )
                    },
                    isSimulated = false
                )
            }
    }

    /**
     * Permite insertar una sesión de prueba real en Health Connect (útil para testear
     * el flujo completo de lectura si aún no dormiste con el reloj puesto).
     */
    suspend fun insertSampleSessionIntoHealthConnect(preset: SimulationPreset): Boolean {
        val hc = client ?: return false
        val sample = MockSleepData.buildSession(preset, daysAgo = 0)
        val startOffset: ZoneOffset = ZoneId.systemDefault().rules.getOffset(sample.startTime)
        val endOffset: ZoneOffset = ZoneId.systemDefault().rules.getOffset(sample.endTime)

        val record = SleepSessionRecord(
            startTime = sample.startTime,
            startZoneOffset = startOffset,
            endTime = sample.endTime,
            endZoneOffset = endOffset,
            title = "SleepPet Test (${preset.label})",
            notes = "Sesión de prueba generada para validar lectura de Health Connect",
            stages = sample.stages.map { block ->
                SleepSessionRecord.Stage(
                    startTime = block.startTime,
                    endTime = block.endTime,
                    stage = mapKindToRecordStage(block.kind)
                )
            },
            metadata = Metadata(
                device = Device(type = Device.TYPE_WATCH),
                recordingMethod = Metadata.RECORDING_METHOD_MANUAL_ENTRY
            )
        )

        val result = hc.insertRecords(listOf(record))
        return result.recordIdsList.isNotEmpty()
    }

    fun openHealthConnectSettings() {
        val intent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { openHealthConnectPlayStore() }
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

    fun openSamsungHealth() {
        val intent = context.packageManager.getLaunchIntentForPackage("com.sec.android.app.shealth")
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } else {
            val storeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=com.sec.android.app.shealth")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(storeIntent) }
        }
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

    private fun mapKindToRecordStage(kind: SleepStageKind): Int = when (kind) {
        SleepStageKind.AWAKE -> SleepSessionRecord.STAGE_TYPE_AWAKE
        SleepStageKind.LIGHT -> SleepSessionRecord.STAGE_TYPE_LIGHT
        SleepStageKind.DEEP -> SleepSessionRecord.STAGE_TYPE_DEEP
        SleepStageKind.REM -> SleepSessionRecord.STAGE_TYPE_REM
        SleepStageKind.SLEEPING -> SleepSessionRecord.STAGE_TYPE_SLEEPING
        SleepStageKind.UNKNOWN -> SleepSessionRecord.STAGE_TYPE_UNKNOWN
    }
}
