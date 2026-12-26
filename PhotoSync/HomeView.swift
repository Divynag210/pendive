import Photos
import SwiftUI
import UniformTypeIdentifiers

/// The main screen: one column on iPhone, two side by side on iPad.
struct HomeView: View {
    @ObservedObject var model: SyncViewModel
    @Binding var showPrivacy: Bool

    @State private var showFolderPicker = false
    @Environment(\.horizontalSizeClass) private var sizeClass
    @Environment(\.openURL) private var openURL

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    HeroPanel(syncing: model.isSyncing, height: sizeClass == .regular ? 220 : 160)
                    if let error = model.errorMessage {
                        Text(error)
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Brand.coral.opacity(0.18), in: RoundedRectangle(cornerRadius: 14))
                    }
                    content
                }
                .padding(16)
                .frame(maxWidth: 1000)
                .frame(maxWidth: .infinity)
            }
            .background(Color(.systemGroupedBackground))
            .safeAreaInset(edge: .bottom) { actionBar }
            .navigationTitle("PhotoSync")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button { showPrivacy = true } label: {
                        Label("Privacy", systemImage: "hand.raised.fill")
                    }
                }
            }
            .fileImporter(isPresented: $showFolderPicker, allowedContentTypes: [.folder]) {
                model.chooseDrive($0)
            }
            .task(id: model.selectionKey) { model.recount() }
            .task(id: model.isSyncing) {
                // Notice a pendrive being plugged in or pulled out.
                while !model.isSyncing && !Task.isCancelled {
                    await model.refreshDrive()
                    try? await Task.sleep(nanoseconds: 2_500_000_000)
                }
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        if model.isSyncing {
            SyncingCard(progress: model.progress)
        } else if let result = model.result {
            ResultCard(result: result, failures: model.progress?.failures ?? [])
        } else if sizeClass == .regular {
            HStack(alignment: .top, spacing: 16) {
                DatesCard(model: model)
                VStack(spacing: 16) {
                    accessCard
                    DriveCard(drive: model.drive) { showFolderPicker = true }
                }
            }
        } else {
            accessCard
            DatesCard(model: model)
            DriveCard(drive: model.drive) { showFolderPicker = true }
        }
    }

    @ViewBuilder
    private var accessCard: some View {
        switch model.access {
        case .limited:
            Card {
                Label("Only selected photos", systemImage: "photo.badge.checkmark").font(.headline)
                Text("You shared only some photos, so only those can be synced.")
                    .foregroundStyle(.secondary)
                HStack(spacing: 20) {
                    Button("Change selection") {
                        PhotoLibrary.chooseMorePhotos { model.recount() }
                    }
                    Button("Open Settings", action: openSettings)
                }
            }
        case .denied, .restricted:
            Card {
                Label("No photo access", systemImage: "lock.fill").font(.headline)
                Text("Allow photo access in Settings so PhotoSync can copy your photos.")
                    .foregroundStyle(.secondary)
                Button("Open Settings", action: openSettings)
            }
        default:
            EmptyView()
        }
    }

    private func openSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) {
            openURL(url)
        }
    }

    // MARK: The button at the bottom

    private var actionBar: some View {
        let action = currentAction
        return Button(action.title) { action.run?() }
            .buttonStyle(PillButtonStyle(fill: model.isSyncing ? stopFill : Brand.action))
            .disabled(action.run == nil)
            .accessibilityIdentifier("actionButton")
            .frame(maxWidth: 520)
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity)
            .background(.bar)
    }

    private var stopFill: LinearGradient {
        LinearGradient(colors: [Brand.coral, .orange], startPoint: .leading, endPoint: .trailing)
    }

    private var currentAction: (title: String, run: (() -> Void)?) {
        if model.isSyncing {
            if model.isStopping { return ("Stopping after this item…", nil) }
            return ("Stop", { model.stop() })
        }
        if model.result != nil { return ("Done", { model.dismissResult() }) }
        if model.access == .notDetermined {
            return ("Allow photo access", { Task { await model.requestAccess() } })
        }
        if !model.hasAccess { return ("Open Settings", { openSettings() }) }
        if model.drive == nil { return ("Choose pendrive folder", { showFolderPicker = true }) }
        guard let matches = model.matches else { return ("Looking for photos…", nil) }
        if matches.isEmpty { return ("Nothing in these dates", nil) }
        return ("Sync \(matches.count) items to pendrive", { model.start() })
    }
}
