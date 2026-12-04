package com.lazydevs.gravel.util

import platform.Foundation.NSUserDefaults

/** Keys are prefixed so separate stores can share the app's defaults. */
class DefaultsKeyValueStore(private val prefix: String, private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : KeyValueStore {
    private fun k(key: String) = "$prefix.$key"
    private fun has(key: String) = defaults.objectForKey(k(key)) != null
    override fun getBoolean(key: String, default: Boolean) = if (has(key)) defaults.boolForKey(k(key)) else default
    override fun getInt(key: String, default: Int) = if (has(key)) defaults.integerForKey(k(key)).toInt() else default
    override fun getLong(key: String, default: Long) = if (has(key)) defaults.integerForKey(k(key)) else default
    override fun getString(key: String, default: String?) = defaults.stringForKey(k(key)) ?: default
    override fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, k(key))
    override fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), k(key))
    override fun putLong(key: String, value: Long) = defaults.setInteger(value, k(key))
    override fun putString(key: String, value: String?) =
        if (value == null) defaults.removeObjectForKey(k(key)) else defaults.setObject(value, k(key))
}
