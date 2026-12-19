package com.lincyapps.studioledger

import android.app.Application
import com.lincyapps.studioledger.data.Repository
import com.lincyapps.studioledger.notify.Reminders

class App : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this)
        Reminders.createChannel(this)
        Reminders.rescheduleAll(this, repo.data.value)
    }
}
