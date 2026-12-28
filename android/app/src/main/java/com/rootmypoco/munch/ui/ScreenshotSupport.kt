package com.rootmypoco.munch.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Holds the current screen's long-screenshot recording layer so the top bar can capture it. */
class LongShotController {
    var layer: GraphicsLayer? = null
}

val LocalLongShot = staticCompositionLocalOf { LongShotController() }

/** Records the full scroll content of a column into [layer] while drawing it normally. */
fun Modifier.recordLongShot(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

object ScreenshotSaver {
    /** Saves a PNG into Pictures/RootMyPoco via MediaStore (no storage permission needed on API 29+). */
    fun save(context: Context, bitmap: Bitmap, prefix: String): String? = runCatching {
        val name = "RootMyPoco-$prefix-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RootMyPoco")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        name
    }.getOrNull()
}
