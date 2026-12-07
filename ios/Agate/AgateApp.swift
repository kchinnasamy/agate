import SwiftUI
import AgateShared

/// Agate for iOS: the shared Compose Multiplatform UI in a SwiftUI window.
@main
struct AgateIOSApp: App {
    init() {
        // Also runs when iOS relaunches Agate in the background for the watch, with no window.
        MainViewControllerKt.startAgate()
    }

    var body: some Scene {
        WindowGroup {
            SharedUI().ignoresSafeArea()
        }
    }
}

private struct SharedUI: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
