package com.diegogmd.filmfollower

import android.app.Application
import android.content.Context
import com.diegogmd.filmfollower.ui.theme.ThemeManager
import com.diegogmd.filmfollower.util.NotificationHelper
import com.diegogmd.filmfollower.util.NotificationPrefs
import com.diegogmd.filmfollower.util.ReleaseCheckWorker
import com.jakewharton.threetenabp.AndroidThreeTen

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        AndroidThreeTen.init(this)
        ThemeManager.init(this)
        NotificationHelper.createChannel(this)
        if (NotificationPrefs.isEnabled(this)) ReleaseCheckWorker.schedule(this)
        appContext = applicationContext
    }

    companion object {
        lateinit var appContext: Context
            private set
    }
}