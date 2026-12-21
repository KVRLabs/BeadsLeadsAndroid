package com.kvrae.beadsleads.rating

import android.content.ActivityNotFoundException
import android.content.Intent
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.domain.rating.Rating

/**
 * AppGallery's in-app comments: its card to rate the game, opened from AppGallery itself. Nothing shows on a phone
 * without AppGallery, or for an install that didn't come from it.
 */
internal class AppGalleryRating(private val activities: CurrentActivity) : Rating {
    override suspend fun ask() {
        val activity = activities.now ?: return
        val intent = Intent("com.huawei.appmarket.intent.action.guidecomment").setPackage("com.huawei.appmarket")
        try {
            // AppGallery answers with a result, which says nothing the game needs
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, REQUEST)
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }

    private companion object {
        const val REQUEST = 1001
    }
}
