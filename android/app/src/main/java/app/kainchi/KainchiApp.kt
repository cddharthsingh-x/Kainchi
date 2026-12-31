package app.kainchi

import android.app.Application
import app.kainchi.render.Fonts

class KainchiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Fonts.init(assets)
        app.kainchi.render.Samples.init(assets)
        app.kainchi.ui.Look.init(this)
    }
}
