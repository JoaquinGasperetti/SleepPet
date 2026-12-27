package com.sleeppet.app.watch

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.sleeppet.app.data.PetMood
import java.io.File
import java.io.FileOutputStream

enum class WatchWallpaperFormat(
    val width: Int,
    val height: Int,
    val suffix: String,
    val displayLabel: String
) {
    BAND_PORTRAIT(480, 1100, "banda", "vertical (Banda)"),
    WATCH_SQUARE(480, 480, "reloj", "cuadrado (Reloj)")
}

/**
 * Guarda un fondo de Lumi en la galería (Pictures/SleepPet) para usarlo
 * manualmente en la esfera tipo "Foto" de bandas cerradas (Galaxy Fit2/Fit3,
 * Xiaomi, Amazfit, Huawei, etc.).
 */
object LumiWallpaperExporter {

    fun exportToGallery(
        context: Context,
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int,
        format: WatchWallpaperFormat
    ): Result<String> = runCatching {
        val bitmap = LumiBitmapRenderer.renderWallpaper(
            mood = mood,
            score = score,
            sleepLabel = sleepLabel,
            streakDays = streakDays,
            width = format.width,
            height = format.height
        )
        val fileName = "Lumi_${mood.name.lowercase()}_${format.suffix}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SleepPet")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("No se pudo crear el archivo en la galería")
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: error("No se pudo escribir la imagen")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Guardado en Galería → Pictures/SleepPet ($fileName)"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "SleepPet"
            )
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            "Guardado en ${outFile.absolutePath}"
        }
    }
}
