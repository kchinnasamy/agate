package com.lazydevs.agate.core.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.speech.RecognitionService

/** The speech recognizers installed on the phone, and the one set as its default. */
object RecognizerCatalog {

    /** Every installed recognition service but [excludePackage]'s own, by app name. */
    fun installed(context: Context, excludePackage: String = context.packageName): List<Pair<ComponentName, String>> {
        val pm = context.packageManager
        return pm.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), PackageManager.GET_META_DATA)
            .mapNotNull { it.serviceInfo }
            .filter { it.packageName != excludePackage && it.exported }
            .map { ComponentName(it.packageName, it.name) to it.applicationInfo.loadLabel(pm).toString() }
            .sortedBy { it.second.lowercase() }
    }

    /** Null when no default is set; the setting itself is @hide, its key is stable. */
    fun default(context: Context): ComponentName? =
        Settings.Secure.getString(context.contentResolver, "voice_recognition_service")
            ?.takeIf { it.isNotBlank() }?.let(ComponentName::unflattenFromString)

    fun isInstalled(context: Context, component: ComponentName): Boolean = try {
        context.packageManager.getServiceInfo(component, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun label(context: Context, component: ComponentName): String? = try {
        val pm = context.packageManager
        pm.getApplicationInfo(component.packageName, 0).loadLabel(pm).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
