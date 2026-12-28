# SleepPet — App Android Universal de Sueño con Mascota

Versión actualizada sobre tu repositorio `joaquingasperetti/sleeppet`, conservando todas tus correcciones de compilación (`healthConnect = "1.1.0-alpha10"`, escapes en `settings.gradle.kts`, y `coerceAtLeast(1L).toFloat()`).

## Novedades de esta versión

1. **Soporte universal multi-marca (vía Health Connect, solo lectura)**:
   - Compatible con **Samsung Health, Google Fit, Fitbit, Garmin Connect, Xiaomi Mi Fitness, Amazfit Zepp, Oura, Polar Flow, Withings, WHOOP, Sleep as Android y Health Sync**.
   - Detecta automáticamente cuáles apps están instaladas en el teléfono y ofrece botones directos para abrirlas desde **Ajustes**.
2. **Onboarding en el primer inicio (`OnboardingScreen.kt` + `UserPreferences.kt`)**:
   - Pide **nombre y edad**, calcula la meta recomendada según la edad y solicita en el mismo flujo los permisos de **Health Connect**, **Notificaciones** y **Alarmas exactas**.
   - Incluye toggles explícitos de aceptación (apagados por defecto) para recordatorios de dormir y alarma sonora de despertar.
3. **Sin datos simulados**:
   - Se eliminó por completo `MockSleepData.kt`, el modo simulador y el permiso `WRITE_SLEEP`.
4. **12 estados distintos de la mascota Lumi (`PetMood`)**:
   - *Radiante*, *Energética*, *Serena*, *Soñadora* (REM alto), *Recuperándose* (Profundo alto), *Contenta*, *Trasnochada*, *Aturdida* (sueño fragmentado), *Inquieta* (pocas fases reparadoras), *Somnolienta*, *Agotada* y *Esperando datos*.
   - Evalúa duración (40 pts), fases profundo/REM (25 pts), eficiencia y despertares (15 pts), consistencia horaria (20 pts) y deuda de sueño semanal.
5. **Notificaciones recomendadas y alarma de despertar**:
   - Calcula la hora ideal de dormir según la alarma elegida, la meta por edad y la deuda acumulada.
   - Usa `AlarmManager` (`setAlarmClock` / `setExactAndAllowWhileIdle`) y tono real de alarma con botón **Apagar alarma**.
   - Se reprograma automáticamente tras reiniciar el teléfono (`BootReceiver`).
   - Incluye botones **Probar aviso** y **Probar alarma (5s)** en **Ajustes**.

## Novedades en v7 (Multi-reloj y Bandas cerradas)
- **Módulo `:wear` (Wear OS):** app, **Tile** y **Complication** (`SHORT_TEXT` / `LONG_TEXT`) sincronizados en vivo desde el teléfono vía **Wearable Data Layer API** (`/sleeppet/lumi_state`).
- **Notificaciones espejadas optimizadas:** `BedtimeNotificationReceiver` y `WatchNotificationHelper` ahora adjuntan imagen dinámica de Lumi (`NotificationCompat.BigPictureStyle` + `largeIcon`) con texto compacto legible en bandas angostas.
- **Exportador de fondos a galería (`LumiWallpaperExporter`):** guarda PNG de Lumi en `Pictures/SleepPet` en formato **Banda (vertical 480×1100)** o **Reloj (cuadrado 480×480)** para esferas tipo *Foto* (Galaxy Fit2/Fit3, Xiaomi, Amazfit, Huawei, etc.).
- **Plantillas en `watch_companions/`:** esqueletos listos para **Amazfit (Zepp OS)** y **Xiaomi Smart Band (Vela OS)**.

## Novedades en v8
- **Sincronización automática (`WorkManager`):** `HealthSyncWorker` actualiza widget, notificaciones y Wear OS cada 6 horas (activable/desactivable en Ajustes).
- **Insights reales y deuda de sueño:** `HabitInsightsAnalyzer` cruza tus etiquetas de check-in con tu sueño y avisa si llevás 3+ noches cortas seguidas.
- **Sonidos ambiente offline + timer:** lluvia suave, ruido marrón y ruido rosa sintetizados en local en la pestaña **Ritual**.
- **Identidad visual y escenarios:** ícono adaptativo propio de Lumi (`:app` y `:wear`) y 4 escenarios desbloqueables por nivel (`LumiScene`).
- **Respaldo JSON y privacidad:** exportación/restauración de progreso (`ProgressBackupManager`), guía rápida de Samsung Health y política de privacidad lista para Play Store en `PermissionsRationaleActivity`.

## Novedades en v9
- **Health Connect en segundo plano:** permiso `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` agregado al manifest y solicitado de forma segura vía `permissionsToRequest()` solo cuando el dispositivo lo soporta.
- **AudioFocus en `AmbientSoundPlayer`:** pausa en llamadas/alarmas (`AUDIOFOCUS_LOSS_TRANSIENT`), atenúa el volumen con ducking (`AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`), retoma al recuperar foco y libera el recurso al detenerse.
