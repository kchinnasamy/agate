import SwiftUI
import GravelShared

/// Gravel for iOS: the shared Compose Multiplatform UI in a SwiftUI window.
@main
struct GravelIOSApp: App {
    init() {
        // Also runs when iOS relaunches Gravel in the background for the watch, with no window.
        MainViewControllerKt.startGravel()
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
