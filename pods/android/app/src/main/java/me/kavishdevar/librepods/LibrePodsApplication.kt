package me.kavishdevar.librepods

import android.app.Application
import me.kavishdevar.librepods.billing.BillingManager
import me.kavishdevar.librepods.billing.FOSSBillingProvider

/** Lovi Pods runs exclusively as an ordinary Android application. */
class LibrePodsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BillingManager.provider = FOSSBillingProvider(this)
    }
}
