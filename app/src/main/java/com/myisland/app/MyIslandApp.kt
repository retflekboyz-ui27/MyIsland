package com.myisland.app

import android.app.Application
import com.myisland.app.core.Hub
import com.myisland.app.data.Store
import com.myisland.app.service.Watchdog

class MyIslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Hub.init(this)
        Watchdog.schedule(this)
    }
}
