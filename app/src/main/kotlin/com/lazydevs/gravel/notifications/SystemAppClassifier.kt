package com.lazydevs.gravel.notifications

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.util.concurrent.ConcurrentHashMap

/**
 * "System app" for the notification list means: shipped with the OS and has no launcher icon.
 * Phone, Messages or Clock are system apps too, but they have icons and do notify, so they stay.
 */
class SystemAppClassifier(private val context: Context) : (String) -> Boolean {
    private val cache = ConcurrentHashMap<String, Boolean>()

    override fun invoke(packageName: String): Boolean = cache.getOrPut(packageName) {
        val pm = context.packageManager
        val info = try {
            pm.getApplicationInfo(packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return@getOrPut false
        }
        val shipped = info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        shipped && pm.getLaunchIntentForPackage(packageName) == null
    }
}
