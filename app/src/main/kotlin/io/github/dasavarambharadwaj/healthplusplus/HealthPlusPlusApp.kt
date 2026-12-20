package io.github.dasavarambharadwaj.healthplusplus

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HealthPlusPlusApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope by lazy {
        CoroutineScope(SupervisorJob() + container.dispatchers.io)
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.ensureDatabasesInitialized()
        }
    }
}
