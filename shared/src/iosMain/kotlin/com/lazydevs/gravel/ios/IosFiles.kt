package com.lazydevs.gravel.ios

import com.lazydevs.gravel.core.Screenshot
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.kCGBitmapByteOrder32Little
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UniformTypeIdentifiers.UTType
import platform.darwin.NSObject

/**
 * Document pickers and the share sheet behind the iOS file features. Pickers work on copies
 * (asCopy), which land in the app's sandbox and need no security-scoped access.
 */
internal object IosFiles {

    /** Lets the user choose a file; [onPicked] gets the sandbox copy, or is not called on cancel. */
    fun pick(types: List<UTType>, onPicked: (Path) -> Unit) {
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
        present(picker) { url -> url?.path?.let { onPicked(Path(it)) } }
    }

    /** Writes [text] to a temporary [fileName] and lets the user save it; null result on cancel. */
    fun export(fileName: String, text: String, onDone: (Boolean?) -> Unit) {
        val file = runCatching {
            Path(NSTemporaryDirectory(), fileName).also { path -> SystemFileSystem.sink(path).buffered().use { it.writeString(text) } }
        }.getOrNull() ?: return onDone(false)
        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(file.toString())), asCopy = true)
        if (!present(picker) { url -> onDone(url?.let { true }) }) onDone(false)
    }

    fun readText(path: Path): String? = runCatching { SystemFileSystem.source(path).buffered().use { it.readString() } }.getOrNull()

    /**
     * Writes [shot] as a PNG and offers it through the share sheet (Save Image, Files, ...); false
     * when it could not. Save Image relies on NSPhotoLibraryAddUsageDescription in Info.plist.
     */
    @OptIn(ExperimentalForeignApi::class)
    fun shareScreenshot(shot: Screenshot): Boolean {
        val png = png(shot) ?: return false
        val stamp = NSDateFormatter().apply { dateFormat = "yyyyMMdd-HHmmss"; locale = NSLocale("en_US_POSIX") }.stringFromDate(NSDate())
        val path = Path(NSTemporaryDirectory(), "pebble-$stamp.png").toString()
        if (!png.writeToFile(path, atomically = true)) return false
        val sheet = UIActivityViewController(listOf(NSURL.fileURLWithPath(path)), null)
        return presentOnTop(sheet)
    }

    /** The pixels are ARGB ints, which little-endian memory holds as BGRA; encoded while pinned. */
    @OptIn(ExperimentalForeignApi::class)
    private fun png(shot: Screenshot): NSData? = shot.pixels.usePinned { pixels ->
        val space = CGColorSpaceCreateDeviceRGB()
        val context = CGBitmapContextCreate(
            pixels.addressOf(0), shot.width.toULong(), shot.height.toULong(), 8u, (shot.width * 4).toULong(), space,
            CGImageAlphaInfo.kCGImageAlphaNoneSkipFirst.value or kCGBitmapByteOrder32Little,
        )
        CGColorSpaceRelease(space)
        val cgImage = CGBitmapContextCreateImage(context)
        CGContextRelease(context)
        cgImage?.let { UIImagePNGRepresentation(UIImage.imageWithCGImage(it)).also { _ -> CGImageRelease(it) } }
    }

    /** Presents [picker]; [onResult] gets the first chosen URL, or null on cancel. */
    private fun present(picker: UIDocumentPickerViewController, onResult: (NSURL?) -> Unit): Boolean {
        val delegate = PickerDelegate(onResult)
        picker.delegate = delegate
        if (!presentOnTop(picker)) return false
        open += delegate
        return true
    }

    /** UIKit holds picker delegates weakly; these keep them alive until the picker closes. */
    private val open = mutableSetOf<PickerDelegate>()

    private class PickerDelegate(private val onResult: (NSURL?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) =
            finish(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = finish(null)

        private fun finish(url: NSURL?) {
            open -= this
            onResult(url)
        }
    }
}
