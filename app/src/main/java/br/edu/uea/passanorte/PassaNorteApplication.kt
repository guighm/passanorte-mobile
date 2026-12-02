package br.edu.uea.passanorte

import android.app.Application
import br.edu.uea.passanorte.data.AppContainer

class PassaNorteApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
