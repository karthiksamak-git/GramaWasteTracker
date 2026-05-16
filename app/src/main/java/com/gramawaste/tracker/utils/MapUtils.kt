package com.gramawaste.tracker.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory

object MapUtils {

    fun bitmapDescriptorFromVector(context: Context, vectorResId: Int, sizePx: Int = 128): BitmapDescriptor? {
        val drawable = ContextCompat.getDrawable(context, vectorResId)
            ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return runCatching {
            BitmapDescriptorFactory.fromBitmap(bitmap)
        }.getOrNull()
    }
}

@Composable
fun rememberTractorDescriptor(vectorResId: Int): BitmapDescriptor? {
    val context = LocalContext.current
    return remember(vectorResId) {
        MapUtils.bitmapDescriptorFromVector(context, vectorResId)
    }
}
