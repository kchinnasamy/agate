package com.lazydevs.gravel.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

/** The controller on top of the key window, which is where new UIKit screens are presented from. */
internal fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }
    var top = window?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}

/** Presents [controller] over the app; false when there is no window to present from. */
@OptIn(ExperimentalForeignApi::class)
internal fun presentOnTop(controller: UIViewController): Boolean {
    val root = topViewController() ?: return false
    // iPads and Macs show sheets as popovers, which need an anchor or UIKit throws.
    controller.popoverPresentationController?.let { popover ->
        popover.sourceView = root.view
        root.view.bounds.useContents { popover.sourceRect = CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
    }
    root.presentViewController(controller, animated = true, completion = null)
    return true
}
