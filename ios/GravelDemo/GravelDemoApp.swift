import SwiftUI
import GravelCore

@main
struct GravelDemoApp: App {
    @StateObject private var model = WatchModel()

    var body: some Scene {
        WindowGroup { ContentView().environmentObject(model) }
    }
}

/** Mirrors GravelIos's callbacks into SwiftUI state. */
@MainActor
final class WatchModel: ObservableObject {
    @Published var watches: [WatchSummary] = []
    @Published var scanning = false
    @Published var bluetoothOn = false

    let gravel = GravelIos()
    private var subscriptions: [Subscription] = []

    init() {
        gravel.start()
        subscriptions = [
            gravel.observeWatches { [weak self] list in self?.watches = list },
            gravel.observeScanning { [weak self] on in self?.scanning = on.boolValue },
            gravel.observeBluetooth { [weak self] on in self?.bluetoothOn = on.boolValue },
        ]
    }

    var paired: [WatchSummary] { watches.filter { $0.paired } }
    var nearby: [WatchSummary] { watches.filter { !$0.paired } }
}
