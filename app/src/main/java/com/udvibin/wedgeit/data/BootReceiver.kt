package com.udvibin.wedgeit.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                (context.applicationContext as? WedgeItApp)?.container?.ensurePeriodicSync()
                WidgetUpdater.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
