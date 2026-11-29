package tj.suluki.irfoni

import android.app.Application
import tj.suluki.irfoni.di.AppContainer

class SulukApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
