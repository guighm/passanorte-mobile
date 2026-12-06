package br.edu.uea.passanorte

import android.app.Application
import br.edu.uea.passanorte.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class PassaNorteApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AppLanguage.initialize(this)
        container = AppContainer(this)
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            container.tokenStore.sessionIds.distinctUntilChanged().drop(1).collect {
                container.push.clearNotifications()
            }
        }
    }
}
