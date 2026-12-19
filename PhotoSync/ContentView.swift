import SwiftUI
import UniformTypeIdentifiers

struct ContentView: View {
    @StateObject private var model = SyncViewModel()
    @State private var showFolderPicker = false
    @Environment(\.openURL) private var openURL

    var body: some View {
        NavigationStack {
            Form {
                datesSection
                driveSection
                accessSection
                syncSection
                resultSection
            }
            .navigationTitle("PhotoSync")
            .fileImporter(isPresented: $showFolderPicker, allowedContentTypes: [.folder]) {
                model.choose($0)
            }
            .task { await model.requestAccess() }
            .task(id: model.selectionKey) { model.refreshCount() }
        }
    }

    private var datesSection: some View {
        Section("Dates") {
            DatePicker("From", selection: $model.fromDate, in: ...Date(), displayedComponents: .date)
            DatePicker("To", selection: $model.toDate, in: model.fromDate..., displayedComponents: .date)
            Toggle("Include videos", isOn: $model.includeVideos)
            if let count = model.matchCount {
                Text("\(count) item(s) in these dates")
                    .foregroundStyle(.secondary)
            }
        }
        .disabled(model.isSyncing)
    }

    private var driveSection: some View {
        Section {
            if let drive = model.drive {
                Label(drive.lastPathComponent, systemImage: "externaldrive")
            }
            Button(model.drive == nil ? "Choose pendrive folder" : "Change folder") {
                showFolderPicker = true
            }
        } header: {
            Text("Pendrive")
        } footer: {
            Text("Plug in the drive, then in the picker open Browse and select it under Locations.")
        }
        .disabled(model.isSyncing)
    }

    @ViewBuilder
    private var accessSection: some View {
        if model.access == .denied || model.access == .restricted {
            Section {
                Text("PhotoSync has no access to your photos.")
                openSettingsButton
            }
        } else if model.access == .limited {
            Section {
                Text("You allowed only some photos, so only those will be synced.")
                openSettingsButton
            }
        }
    }

    private var openSettingsButton: some View {
        Button("Open Settings") {
            if let url = URL(string: UIApplication.openSettingsURLString) {
                openURL(url)
            }
        }
    }

    private var syncSection: some View {
        Section {
            if model.isSyncing {
                Button(model.isStopping ? "Stopping after this item…" : "Stop", role: .destructive) {
                    model.stop()
                }
                .disabled(model.isStopping)
            } else {
                Button("Sync to pendrive") { model.start() }
                    .disabled(!model.canSync)
            }
        } footer: {
            Text("Keep the app open while syncing.")
        }
    }

    @ViewBuilder
    private var resultSection: some View {
        if model.progress != nil || model.message != nil {
            Section("Progress") {
                if let progress = model.progress {
                    ProgressView(value: Double(progress.done), total: Double(max(progress.total, 1)))
                    Text("\(progress.done) of \(progress.total): \(progress.copied) copied, \(progress.skipped) already on drive")
                }
                if let message = model.message {
                    Text(message)
                }
                ForEach(Array((model.progress?.failures ?? []).enumerated()), id: \.offset) { _, failure in
                    Text(failure)
                        .font(.footnote)
                        .foregroundStyle(.red)
                }
            }
        }
    }
}
