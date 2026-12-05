package com.lazydevs.gravel.ios

import com.lazydevs.gravel.logging.FileLogWriter
import com.lazydevs.gravel.logging.writeLogReport
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.useContents
import kotlinx.io.files.Path
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.Foundation.iOSAppOnMac
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.posix.uname
import platform.posix.utsname
import platform.CoreGraphics.CGRectMake

/** Writes the shared log report with iOS device info and offers it through the share sheet. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLogs(private val writer: FileLogWriter, private val directory: Path) {

    suspend fun share() {
        val report = writeLogReport(writer, directory, deviceInfo())
        val root = topController() ?: return
        val sheet = UIActivityViewController(listOf(NSURL.fileURLWithPath(report.toString())), null)
        // iPads and Macs show the sheet as a popover, which needs an anchor or UIKit throws.
        sheet.popoverPresentationController?.let { popover ->
            popover.sourceView = root.view
            root.view.bounds.useContents { popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
        }
        root.presentViewController(sheet, animated = true, completion = null)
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

    private fun topController(): UIViewController? {
        val window = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows.filterIsInstance<UIWindow>() }
            .firstOrNull { it.isKeyWindow() }
        var top = window?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}
