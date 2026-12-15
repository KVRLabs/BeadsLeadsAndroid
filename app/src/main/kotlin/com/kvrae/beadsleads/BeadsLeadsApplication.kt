package com.kvrae.beadsleads

import android.app.Application
import com.kvrae.beadsleads.di.AppContainer

class BeadsLeadsApplication : Application() {
    val container by lazy { AppContainer(this) }
}
