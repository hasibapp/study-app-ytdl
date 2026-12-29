package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Google Lens লঞ্চার — pdf-gallery-text-handel অ্যাপের PdfUtils.launchOfficialGoogleLens থেকে
 * নেওয়া: প্রথমে Google Lens-এর সরাসরি activity, না পেলে VIEW_ACTION, তারপর Google অ্যাপের
 * Lens activity-গুলো চেষ্টা করা হয়। সবগুলো ব্যর্থ হলে false রিটার্ন করে।
 */
fun launchGoogleLensWithImagePath(context: Context, imagePath: String?): Boolean {
    if (imagePath.isNullOrEmpty()) return false
    val file = File(imagePath)
    if (!file.exists()) return false

    val contentUri = try {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        return false
    }

    val pm = context.packageManager
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK

    // 1) Google Lens app (com.google.ar.lens) — direct launcher activity
    try {
        val lensDirect = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            component = ComponentName(
                "com.google.ar.lens",
                "com.google.vr.apps.ornament.app.lens.LensLauncherActivity"
            )
            addFlags(flags)
        }
        if (lensDirect.resolveActivity(pm) != null) {
            context.startActivity(lensDirect)
            return true
        }
    } catch (_: Exception) {}

    // 2) Google Lens VIEW_ACTION
    try {
        val lensView = Intent("com.google.ar.lens.VIEW_ACTION").apply {
            setDataAndType(contentUri, "image/*")
            addFlags(flags)
        }
        if (lensView.resolveActivity(pm) != null) {
            context.startActivity(lensView)
            return true
        }
    } catch (_: Exception) {}

    // 3) Google app-এর Lens activity-গুলো
    val lensActivities = arrayOf(
        "com.google.android.apps.search.lens.LensShareActivity",
        "com.google.android.apps.search.lens.LensActivity",
        "com.google.android.apps.gsa.staticplugins.opa.lens.OpaLensActivity"
    )
    for (act in lensActivities) {
        try {
            val gIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                component = ComponentName("com.google.android.googlequicksearchbox", act)
                addFlags(flags)
            }
            if (gIntent.resolveActivity(pm) != null) {
                context.startActivity(gIntent)
                return true
            }
        } catch (_: Exception) {}
    }
    return false
}

/** Bitmap কে cache-এ সেভ করে Google Lens-এ পাঠায় (pdf-gallery-র saveBitmapToCache + launch-এর মতো)। */
fun launchGoogleLensWithBitmap(context: Context, bitmap: Bitmap): Boolean {
    val dir = File(context.cacheDir, "lens").apply { if (!exists()) mkdirs() }
    val file = File(dir, "lens_${System.currentTimeMillis()}.jpg")
    try {
        FileOutputStream(file).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos)
        }
    } catch (_: Exception) {
        return false
    }
    return launchGoogleLensWithImagePath(context, file.absolutePath)
}
