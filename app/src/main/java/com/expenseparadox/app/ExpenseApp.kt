package com.expenseparadox.app

import android.app.Application
import com.expenseparadox.app.sms.WidgetRefreshWorker

class ExpenseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetRefreshWorker.schedulePeriodic(this)
    }
}
