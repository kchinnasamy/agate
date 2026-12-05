package com.lazydevs.gravel.ios

import com.lazydevs.gravel.logging.FileLogWriter
import com.lazydevs.gravel.logging.writeLogReport
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.io.files.Path
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.Foundation.iOSAppOnMac
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

/** Writes the shared log report with iOS device info and offers it through the share sheet. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLogs(private val writer: FileLogWriter, private val directory: Path) {

    suspend fun share() {
        val report = writeLogReport(writer, directory, deviceInfo())
        presentOnTop(UIActivityViewController(listOf(NSURL.fileURLWithPath(report.toString())), null))
    }

    private fun deviceInfo(): String {
        val bundle = NSBundle.mainBundle
        val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
        val build = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String
        val device = UIDevice.currentDevice
        val mac = if (NSProcessInfo.processInfo.iOSAppOnMac) " (on Mac)" else ""
        return """
            App: $version ($build)
            Device: ${machine()}$mac
            ${device.systemName}: ${device.systemVersion}
        """.trimIndent() + "\n"
    }

    /** The hardware identifier, e.g. iPhone12,8; UIDevice only says "iPhone". */
    private fun machine(): String = memScoped {
        val info = alloc<utsname>()
        uname(info.ptr)
        info.machine.toKString()
    }
}
