package io.github.dasavarambharadwaj.healthplusplus

import android.app.Activity
import android.app.Application
import android.os.Bundle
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
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) {
                    container.onActivityStarted()
                }
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) {
                    container.onActivityStopped()
                }
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
        appScope.launch {
            container.ensureDatabasesInitialized()
            container.healthConnectGuard.ensureLoaded()
            container.workManagerSyncTrigger.schedulePeriodicSync()
        }
    }
}
