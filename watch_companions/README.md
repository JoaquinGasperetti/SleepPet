# Compañeros de reloj y banda para SleepPet

SleepPet v7 cubre la mayor cantidad posible de relojes y bandas con 4 capas:

1. **Todas las bandas cerradas (Galaxy Fit2/Fit3, Huawei, Garmin, Fitbit, Polar, etc.)**
   - Notificaciones enriquecidas con `NotificationCompat.BigPictureStyle` (imagen de Lumi + resumen corto).
   - Exportador de fondos PNG a la galería (`Pictures/SleepPet`) en formato **Banda (vertical 480×1100)** y **Reloj (cuadrado 480×480)** para la esfera *Foto* de tu app oficial.
   - Botón **Enviar vista previa al reloj/banda** dentro de la pestaña **Ajustes**.

2. **Wear OS (Galaxy Watch 4/5/6/7, Pixel Watch, TicWatch, OnePlus Watch)**
   - Módulo nativo `:wear` incluido dentro de este mismo proyecto de Android Studio.
   - Incluye **App de reloj**, **Tile** deslizable y **Complication** (`SHORT_TEXT` / `LONG_TEXT`).
   - Sincroniza automáticamente vía **Wearable Data Layer API** (`/sleeppet/lumi_state`).

3. **Amazfit / Zepp OS (`watch_companions/zepp_os/`)**
   - Plantilla inicial de Mini Program (`app.json` v3 + `page/index.js`) lista para abrir con **Zeus CLI** y previsualizar escaneando el QR desde el modo desarrollador de la app Zepp.

4. **Xiaomi Smart Band 8 Pro / 9 / 9 Pro / 10 (`watch_companions/xiaomi_vela/`)**
   - Plantilla inicial de **Vela JS Quick App** (`manifest.json` + `src/pages/index/index.ux`) lista para abrir en **AIoT-IDE**.
