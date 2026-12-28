package com.sleeppet.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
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
    val grantedMetricLabels: List<String> = emptyList(),
    val lastSyncTime: Instant? = null,
    val latestRecordEnd: Instant? = null,
    val errorDetail: String? = null
)

class HealthConnectManager(private val context: Context) {

    val providerPackageName = "com.google.android.apps.healthdata"

    val readSleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val readHeartRatePermission = HealthPermission.getReadPermission(HeartRateRecord::class)
    val readRestingHrPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    val readHrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
    val readStepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
    val readCaloriesPermission = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    val readExercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val readBackgroundPermission = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND

    val permissions: Set<String> = setOf(
        readSleepPermission,
        readHeartRatePermission,
        readRestingHrPermission,
        readHrvPermission,
        readStepsPermission,
        readCaloriesPermission,
        readExercisePermission
    )

    fun isBackgroundReadSupported(): Boolean {
        val hc = getClientOrNull() ?: return false
        return runCatching {
            hc.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) ==
                HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        }.getOrDefault(false)
    }

    fun permissionsToRequest(): Set<String> = if (isBackgroundReadSupported()) {
        permissions + readBackgroundPermission
    } else {
        permissions
    }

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

    suspend fun getGrantedPermissions(): Set<String> {
        val hc = getClientOrNull() ?: return emptySet()
        return runCatching { hc.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
    }

    suspend fun hasReadPermission(): Boolean {
        return getGrantedPermissions().contains(readSleepPermission)
    }

    private fun formatGrantedMetrics(granted: Set<String>): List<String> {
        val list = mutableListOf<String>()
        if (granted.contains(readSleepPermission)) list.add("Sueño")
        if (granted.contains(readHeartRatePermission)) list.add("FC")
        if (granted.contains(readRestingHrPermission)) list.add("FC reposo")
        if (granted.contains(readHrvPermission)) list.add("VFC/Estrés")
        if (granted.contains(readStepsPermission)) list.add("Pasos")
        if (granted.contains(readCaloriesPermission)) list.add("Calorías")
        if (granted.contains(readExercisePermission)) list.add("Ejercicio")
        if (granted.contains(readBackgroundPermission)) list.add("2do plano")
        return list
    }

    /**
     * Lee sueño (30 días, paginado y deduplicado) + bienestar diario (pulsaciones, estrés est., actividad).
     */
    suspend fun readAllWithDiagnostics(
        daysBack: Long = 30
    ): Triple<List<SleepRecordUi>, DailyWellnessSnapshot, HealthSyncDiagnostics> {
        val hc = getClientOrNull() ?: return Triple(
            emptyList(),
            DailyWellnessSnapshot(),
            HealthSyncDiagnostics(
                sdkStatusLabel = sdkStatusDescription(),
                lastSyncTime = Instant.now(),
                errorDetail = "Health Connect no está disponible o requiere actualización."
            )
        )

        val granted = getGrantedPermissions()
        val zone = ZoneId.systemDefault()
        val end = Instant.now().plus(12, ChronoUnit.HOURS)
        val start = LocalDate.now(zone)
            .minusDays(daysBack + 1)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()

        val rawRecords = mutableListOf<SleepSessionRecord>()
        if (granted.contains(readSleepPermission)) {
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
        }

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

        val wellness = readTodayWellness(hc, granted, zone)

        val diag = HealthSyncDiagnostics(
            sdkStatusLabel = sdkStatusDescription(),
            totalRawRecords = rawRecords.size,
            totalDisplayedRecords = deduped.size,
            detectedSources = sources,
            grantedMetricLabels = formatGrantedMetrics(granted),
            lastSyncTime = Instant.now(),
            latestRecordEnd = deduped.firstOrNull()?.endTime,
            errorDetail = null
        )

        return Triple(deduped, wellness, diag)
    }

    private suspend fun readTodayWellness(
        hc: HealthConnectClient,
        granted: Set<String>,
        zone: ZoneId
    ): DailyWellnessSnapshot {
        val now = Instant.now()
        val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val last24h = now.minus(24, ChronoUnit.HOURS)
        val futureEnd = now.plus(2, ChronoUnit.HOURS)

        var latestHr: Long? = null
        var avgHr: Long? = null
        var restingHr: Long? = null
        var hrvMs: Double? = null
        var steps: Long? = null
        var activeKcal: Double? = null
        var exerciseMin = 0L
        var exerciseCount = 0

        if (granted.contains(readHeartRatePermission)) {
            runCatching {
                val res = hc.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(last24h, futureEnd),
                        ascendingOrder = false,
                        pageSize = 200
                    )
                )
                val samples = res.records.flatMap { it.samples }.sortedByDescending { it.time }
                latestHr = samples.firstOrNull()?.beatsPerMinute
                if (samples.isNotEmpty()) {
                    avgHr = samples.map { it.beatsPerMinute }.average().toLong()
                }
            }
        }

        if (granted.contains(readRestingHrPermission)) {
            runCatching {
                val res = hc.readRecords(
                    ReadRecordsRequest(
                        recordType = RestingHeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(7, ChronoUnit.DAYS), futureEnd),
                        ascendingOrder = false,
                        pageSize = 20
                    )
                )
                restingHr = res.records.firstOrNull()?.beatsPerMinute
            }
        }

        if (granted.contains(readHrvPermission)) {
            runCatching {
                val res = hc.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateVariabilityRmssdRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(now.minus(48, ChronoUnit.HOURS), futureEnd),
                        ascendingOrder = false,
                        pageSize = 40
                    )
                )
                hrvMs = res.records.firstOrNull()?.heartRateVariabilityMillis
            }
        }

        if (granted.contains(readStepsPermission)) {
            runCatching {
                val agg = hc.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(todayStart, futureEnd)
                    )
                )
                steps = agg[StepsRecord.COUNT_TOTAL]
            }
        }

        if (granted.contains(readCaloriesPermission)) {
            runCatching {
                val agg = hc.aggregate(
                    AggregateRequest(
                        metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(todayStart, futureEnd)
                    )
                )
                activeKcal = agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories
            }
        }

        if (granted.contains(readExercisePermission)) {
            runCatching {
                val res = hc.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(todayStart, futureEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                exerciseCount = res.records.size
                exerciseMin = res.records.sumOf {
                    ((it.endTime.epochSecond - it.startTime.epochSecond) / 60L).coerceAtLeast(0L)
                }
            }
        }

        return DailyWellnessSnapshot(
            latestHeartRateBpm = latestHr,
            avgHeartRateBpm = avgHr,
            restingHeartRateBpm = restingHr,
            hrvRmssdMs = hrvMs,
            stepsToday = steps,
            activeCaloriesToday = activeKcal,
            exerciseMinutesToday = exerciseMin,
            exerciseSessionsCount = exerciseCount
        )
    }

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
