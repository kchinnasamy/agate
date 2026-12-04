import SwiftUI
import GravelCore

struct ContentView: View {
    @EnvironmentObject var model: WatchModel
    @State private var emulator = "localhost:12344"

    var body: some View {
        NavigationStack {
            List {
                if !model.bluetoothOn {
                    Section { Label("Bluetooth is off or unavailable", systemImage: "exclamationmark.triangle") }
                }
                Section("Paired") {
                    if model.paired.isEmpty { Text("No paired watch yet").foregroundStyle(.secondary) }
                    ForEach(model.paired, id: \.id) { w in WatchRow(watch: w) }
                }
                Section("Nearby") {
                    Button(model.scanning ? "Stop scanning" : "Scan for watches") {
                        model.scanning ? model.gravel.stopScan() : model.gravel.startScan()
                    }
                    ForEach(model.nearby, id: \.id) { w in
                        Button { model.gravel.connect(id: w.id) } label: { Label(w.name, systemImage: "applewatch") }
                    }
                }
                Section("Emulator") {
                    TextField("host:port", text: $emulator).textInputAutocapitalization(.never).autocorrectionDisabled()
                    Button("Connect to emulator") { model.gravel.addEmulator(address: emulator) }
                }
            }
            .navigationTitle("Gravel")
        }
    }
}

struct WatchRow: View {
    @EnvironmentObject var model: WatchModel
    let watch: WatchSummary

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(watch.name).font(.headline)
            Text(status).font(.subheadline).foregroundStyle(.secondary)
            HStack {
                switch watch.link {
                case .connected: Button("Disconnect") { model.gravel.disconnect(id: watch.id) }
                default: Button("Connect") { model.gravel.connect(id: watch.id) }
                }
                Spacer()
                Button("Forget", role: .destructive) { model.gravel.forget(id: watch.id) }
            }
            .buttonStyle(.borderless)
        }
    }

    private var status: String {
        var parts: [String] = []
        switch watch.link {
        case .connected: parts.append("Connected")
        case .connecting: parts.append("Connecting…")
        default: parts.append("Not connected")
        }
        if let fw = watch.firmware { parts.append(fw) }
        if let b = watch.battery { parts.append("\(b.intValue)%") }
        if let f = watch.failure { parts.append(f) }
        return parts.joined(separator: " · ")
    }
}
