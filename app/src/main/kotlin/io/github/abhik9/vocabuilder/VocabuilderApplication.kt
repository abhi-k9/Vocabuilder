package io.github.abhik9.vocabuilder

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Starts process-wide services once, including when Android launches the process to deliver a reminder. */
@HiltAndroidApp
class VocabuilderApplication : Application() {
    @Inject lateinit var appStartup: AppStartup

    override fun onCreate() {
        super.onCreate()
        appStartup.start()
    }
}
