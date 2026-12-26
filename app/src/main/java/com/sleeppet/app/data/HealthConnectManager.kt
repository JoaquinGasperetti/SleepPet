package com.sleeppet.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Integración universal con Android Health Connect (solo lectura).
 * Funciona con Samsung Health, Google Fit, Fitbit, Garmin, Xiaomi Mi Fitness,
 * Amazfit Zepp, Oura, Polar, Withings, WHOOP, Sleep as Android, Health Sync, etc.
 */
class HealthConnectManager(private val context: Context) {

    val providerPackageName = "com.google.android.apps.healthdata"

    val readSleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)

    val permissions: Set<String> = setOf(readSleepPermission)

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

    /**
     * Lee las sesiones reales de sueño de los últimos [daysBack] días desde cualquier app conectada.
     * Inicia un día antes al mediodía para no recortar sesiones que empiezan antes de medianoche.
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
                    }
                )
            }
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
