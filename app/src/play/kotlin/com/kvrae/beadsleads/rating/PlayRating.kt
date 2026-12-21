package com.kvrae.beadsleads.rating

import android.app.Application
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManagerFactory
import com.kvrae.beadsleads.di.CurrentActivity
import com.kvrae.beadsleads.domain.rating.Rating
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Google Play's in-app review: a card over the game, to rate it without leaving. Play decides whether it shows (it
 * has its own limits), and only for an install that came from Play.
 */
internal class PlayRating(app: Application, private val activities: CurrentActivity) : Rating {
    private val manager = ReviewManagerFactory.create(app)

    override suspend fun ask() {
        val info = suspendCancellableCoroutine<ReviewInfo?> { done ->
            manager.requestReviewFlow().addOnCompleteListener { if (done.isActive) done.resume(if (it.isSuccessful) it.result else null) }
        } ?: return
        val activity = activities.now ?: return
        suspendCancellableCoroutine { done ->
            manager.launchReviewFlow(activity, info).addOnCompleteListener { if (done.isActive) done.resume(Unit) }
        }
    }
}
