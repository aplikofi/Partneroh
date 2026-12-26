package com.personalvault

import android.app.Application
import com.personalvault.data.di.AppContainer
import com.personalvault.data.di.DefaultAppContainer
import com.personalvault.util.RecurringExpenseProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Application class managing the lifecycle of the manual DI [AppContainer].
 */
class PersonalVaultApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        CoroutineScope(Dispatchers.IO).launch {
            container.moneyRepository.seedDefaultMoneyCategoriesIfEmpty()
            runCatching {
                RecurringExpenseProcessor.processDueAndReschedule(this@PersonalVaultApp)
            }
            runCatching {
                container.habitSessionManager.reconcileAfterBootOrStartup(fromBootReceiver = false)
            }
        }
    }
}


