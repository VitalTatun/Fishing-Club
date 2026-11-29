package com.example.fishing.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.example.fishing.model.FishingMethod
import com.example.fishing.ui.components.MarkerDrawableUtils
import com.example.fishing.ui.components.MarkerShape

/**
 * Turns [MarkerDrawableUtils] output into style images.
 *
 * MapLibre scales an image by `bitmap.density / 160`, so every bitmap is
 * stamped with the screen density. A 30 dp circle then occupies 30 style
 * pixels and keeps the same visual size as before the MapLibre migration.
 */
internal object MarkerIcons {

    fun imageName(
        shape: MarkerShape,
        isHaul: Boolean,
        method: FishingMethod
    ): String = "marker_${shape.name.lowercase()}_${if (isHaul) "haul" else "regular"}_${method.name.lowercase()}"

    /**
     * All images needed by the layers: [MarkerShape.CIRCLE] for a regular
     * marker, [MarkerShape.DROP] / [MarkerShape.DOT] for the selected one.
     */
    fun bitmaps(
        context: Context,
        trophyColor: Int,
        regularColor: Int,
        trophyIconColor: Int
    ): Map<String, Bitmap> {
        val images = LinkedHashMap<String, Bitmap>()
        MarkerShape.entries.forEach { shape ->
            FishingMethod.entries.forEach { method ->
                images[imageName(shape, isHaul = false, method)] = drawableToBitmap(
                    context,
                    MarkerDrawableUtils.getMarkerDrawable(
                        context = context,
                        shape = shape,
                        color = regularColor,
                        method = method,
                        iconColor = Color.WHITE
                    )
                )
                images[imageName(shape, isHaul = true, method)] = drawableToBitmap(
                    context,
                    MarkerDrawableUtils.getMarkerDrawable(
                        context = context,
                        shape = shape,
                        color = trophyColor,
                        method = method,
                        iconColor = trophyIconColor
                    )
                )
            }
        }
        return images
    }

    private fun drawableToBitmap(context: Context, drawable: Drawable): Bitmap {
        val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            drawable.bitmap
        } else {
            val width = drawable.intrinsicWidth.takeIf { it > 0 }
                ?: (24 * context.resources.displayMetrics.density).toInt()
            val height = drawable.intrinsicHeight.takeIf { it > 0 }
                ?: (24 * context.resources.displayMetrics.density).toInt()
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { target ->
                val canvas = Canvas(target)
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
            }
        }
        bitmap.density = context.resources.displayMetrics.densityDpi
        return bitmap
    }
}
