import SwiftUI

/// Shows the welcome notice until it is accepted, then the app.
struct ContentView: View {
    @StateObject private var model = SyncViewModel()
    @State private var showPrivacy = false
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        Group {
            if model.hasAccepted {
                HomeView(model: model, showPrivacy: $showPrivacy)
            } else {
                WelcomeView(accept: { model.accept() }, showPrivacy: $showPrivacy)
            }
        }
        .tint(Brand.violet)
        .sheet(isPresented: $showPrivacy) {
            PrivacyView(
                canForget: model.hasAccepted && !model.isSyncing,
                forget: { model.forgetEverything() }
            )
        }
        .task { model.refresh() }
        .onChange(of: scenePhase) { phase in
            // Permissions or the library may have changed while we were away.
            if phase == .active { model.refresh() }
        }
    }
}
