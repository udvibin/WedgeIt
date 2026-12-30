package com.udvibin.wedgeit

import android.app.Application
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory

class WedgeItApp : Application() {
    lateinit var container: WedgeItContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = WedgeItContainer(this)
        container.diagnostics.installCrashHandler()
        container.diagnostics.record(DiagnosticCategory.LIFECYCLE, "app_start")
        container.ensurePeriodicSync()
    }
}
