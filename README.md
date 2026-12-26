# SleepPet — Prototipo funcional para Android Studio

Prototipo en **Kotlin + Jetpack Compose + Material 3 + Android Health Connect** diseñado para medir tus hábitos de sueño (compatible con **Samsung Galaxy Fit2 → Samsung Health → Health Connect**) y reflejarlos en el estado de ánimo, expresiones, postura y consejos de tu mascota virtual **Lumi**.

## Cómo funciona la integración con Samsung Galaxy Fit2

```
Galaxy Fit2  ──(Bluetooth)──▶  Samsung Health  ──(Health Connect)──▶  SleepPet
```

Samsung Health sincroniza las sesiones de sueño y sus fases (`Awake`, `Light`, `Deep`, `REM`) hacia **Health Connect**, y **SleepPet** las lee mediante `androidx.health.connect:connect-client:1.1.0`.

## Qué incluye este prototipo

- **Mascota animada interactiva (`SleepMascot.kt`)** dibujada en Compose Canvas con 5 estados de ánimo: *Radiante*, *Contenta*, *Somnolienta*, *Agotada* y *Esperando datos*.
- **Motor de puntaje real (`SleepScoreCalculator.kt`)**: evalúa duración total (50 pts), calidad de fases profunda/REM (30 pts) y consistencia horaria (20 pts).
- **Integración real con Health Connect (`HealthConnectManager.kt`)**: lectura de sesiones de los últimos 14 días, manejo de permisos, verificación de disponibilidad y escritura de sesiones de prueba.
- **Modo simulador integrado (`MockSleepData.kt`)**: cambiá entre 4 noches distintas (*Óptima*, *Normal*, *Corta*, *Mala*) para ver las reacciones al instante sin esperar a dormir.
- **Historial y gráfico semanal (`HistoryScreen.kt`)**: barra de fases de sueño, desglose de puntaje y gráfico de los últimos 7 días.
- **Ajustes y checklist Fit2 (`SettingsScreen.kt`)**: botones directos para abrir Samsung Health y Health Connect, control de metas de descanso y checklist de configuración.

## Cómo abrirlo y correrlo en Android Studio

1. Descomprimí `SleepPet_AndroidStudio.zip`.
2. Abrí **Android Studio** (Ladybug o superior recomendado) → **Open** → seleccioná la carpeta `SleepPet`.
3. Esperá a que Gradle sincronice dependencias (requiere JDK 17 y Android SDK 35).
4. Conectá tu teléfono Samsung por USB (o depuración inalámbrica) y presioná **Run**.
   - Si Android Studio te pregunta por Gradle Wrapper, elegí usar el wrapper del proyecto o ejecutá Sync Project with Gradle Files.

## Configuración en tu teléfono Samsung + Galaxy Fit2

1. Asegurate de tener instalados y actualizados **Galaxy Wearable**, **Samsung Health** y **Health Connect** (en Android 14+ ya viene integrado en el sistema).
2. Abrí **Samsung Health** → **Menú / Ajustes** → **Health Connect** → activá el permiso para compartir/escribir **Sueño**.
3. Después de dormir con el **Galaxy Fit2**, abrí **Samsung Health** y deslizá hacia abajo en la pantalla principal para forzar la sincronización con el reloj.
4. En **SleepPet**, andá a la pestaña **Fit2 & Ajustes**:
   - Tocá **Conceder permisos de sueño**.
   - Desactivá **Modo simulador**.
   - Tocá **Sincronizar ahora desde Health Connect**.

## Prueba rápida antes de dormir

Si querés validar la lectura real desde Health Connect sin esperar a mañana:
1. En **Fit2 & Ajustes**, concedé permisos de lectura y escritura.
2. Tocá **Escribir sesión de prueba en Health Connect**.
3. Vas a ver cómo **SleepPet** la inserta en Health Connect y la vuelve a leer como una sesión real.

## Requisitos técnicos

- `minSdk = 28` (Android 9.0, mínimo requerido por Health Connect)
- `targetSdk = 35`
- `compileSdk = 35`
- Kotlin `2.0.21` / Jetpack Compose BOM `2024.12.01`
- `androidx.health.connect:connect-client:1.1.0`
