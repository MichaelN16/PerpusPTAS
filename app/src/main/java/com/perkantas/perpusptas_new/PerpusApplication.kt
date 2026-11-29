package com.perkantas.perpusptas_new

import android.app.Application
import com.perkantas.perpusptas_new.util.ThemeManager

class PerpusApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeManager.applySavedTheme(this)
    }
}
