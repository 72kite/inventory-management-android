package com.example.cs_360assignmen_inv

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.ImageView
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Minimal on-disk bitmap loader with downsampling. A full image-loading
 * library (Glide/Coil) isn't worth pulling in for this app's one use case:
 * showing a locally-stored item photo at thumbnail/preview size. Sampling
 * matters because gallery photos from a modern phone camera can be 40+ MB
 * once decoded at full resolution.
 */
object ImageUtils {

    /**
     * Loads [path] into [imageView], or falls back to a tinted placeholder icon.
     * Tint is managed here (not left to XML) because an ImageView's tint from
     * layout XML would otherwise also recolor a real photo once one is loaded.
     */
    fun loadInto(imageView: ImageView, path: String?, targetSizePx: Int = 512, placeholderTintColorRes: Int = R.color.md_theme_outline) {
        val bitmap = if (path.isNullOrBlank() || !File(path).exists()) null else decodeSampledBitmap(path, targetSizePx)
        if (bitmap != null) {
            imageView.imageTintList = null
            imageView.setImageBitmap(bitmap)
        } else {
            imageView.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(imageView.context, placeholderTintColorRes))
            imageView.setImageResource(R.drawable.ic_box)
        }
    }

    private fun decodeSampledBitmap(path: String, targetSizePx: Int): Bitmap? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOptions)

            var sampleSize = 1
            val halfHeight = boundsOptions.outHeight / 2
            val halfWidth = boundsOptions.outWidth / 2
            while (halfHeight / sampleSize >= targetSizePx && halfWidth / sampleSize >= targetSizePx) {
                sampleSize *= 2
            }

            val loadOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, loadOptions)
        } catch (e: Exception) {
            null
        }
    }
}
