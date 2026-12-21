package com.kvrae.beadsleads.di

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/** The activity on screen, which an ad network needs to show its ad over; never kept once it's gone */
internal class CurrentActivity(application: Application) {
    private var resumed = WeakReference<Activity>(null)
    private val waiting = mutableListOf<(Activity) -> Unit>()

    val now: Activity? get() = resumed.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    init {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                resumed = WeakReference(activity)
                waiting.toList().also { waiting.clear() }.forEach { it(activity) }
            }
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) {
                if (resumed.get() === activity) resumed.clear()
            }
        })
    }

    /** [block] with the activity on screen: now, or as soon as there is one */
    fun whenResumed(block: (Activity) -> Unit) = now?.let(block) ?: run { waiting += block }
}
