package com.tanahlaut.origin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

class AssetLoader(private val context: Context) {

    private val cache = mutableMapOf<String, Bitmap>()

    fun loadTexture(fileName: String, targetW: Int, targetH: Int = targetW): Bitmap {
        return loadFromFolder("textures", fileName, targetW, targetH)
    }

    fun loadUi(fileName: String, targetW: Int, targetH: Int = targetW): Bitmap {
        return loadFromFolder("ui", fileName, targetW, targetH)
    }

    private fun loadFromFolder(folder: String, fileName: String, targetW: Int, targetH: Int): Bitmap {
        val key = "$folder/$fileName:${targetW}x$targetH"
        cache[key]?.let { return it }

        val original = context.assets.open("$folder/$fileName").use { stream ->
            BitmapFactory.decodeStream(stream)
        }
        val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
        if (scaled != original) {
            original.recycle()
        }
        cache[key] = scaled
        return scaled
    }

    fun release() {
        cache.values.forEach { if (!it.isRecycled) it.recycle() }
        cache.clear()
    }
}
