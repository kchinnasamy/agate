package com.lazydevs.gravel.weather

/** Location permission, which is all the watch's weather needs from the phone. */
interface WeatherAccess {
    /** Runtime permissions the UI must request. Either one being granted is enough. */
    val permissions: List<String>
    val isGranted: Boolean

    /**
     * "Allow all the time". Without it Android hands a backgrounded app no location at all, so
     * watchfaces asking through PebbleKit JS and the hourly weather refresh only work while a
     * Gravel screen is open. Null where the OS has no such grant.
     */
    val backgroundPermission: String?
    val isBackgroundGranted: Boolean
}
