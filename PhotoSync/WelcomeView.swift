import SwiftUI

/// Explains what the app does with data before it asks for anything.
struct WelcomeView: View {
    let accept: () -> Void
    @Binding var showPrivacy: Bool

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                HeroPanel(syncing: false, height: 180)
                Text("Welcome to PhotoSync")
                    .font(.largeTitle.bold())
                feature("calendar", "Pick your dates",
                        "PhotoSync reads your photos and videos to find the ones taken in those days.")
                feature("externaldrive.fill", "Copy to your pendrive",
                        "Copies are kept in folders by day. Your originals are never changed or deleted.")
                feature("lock.shield.fill", "Private by design",
                        "No account, ads or tracking. Nothing is sent to the developer or anyone else.")
                feature("exclamationmark.triangle.fill", "Good to know",
                        "Copies keep the location saved in your photos and are not encrypted, so keep the drive safe.")
                Button("Read the Privacy Policy") { showPrivacy = true }
            }
            .padding(24)
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity)
        }
        .background(Color(.systemGroupedBackground))
        .safeAreaInset(edge: .bottom) {
            // Apple asks for a neutral word here; the system asks for permission later.
            Button("Continue", action: accept)
                .buttonStyle(PillButtonStyle())
                .accessibilityIdentifier("continueButton")
                .frame(maxWidth: 520)
                .padding(.horizontal, 24)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity)
                .background(.bar)
        }
    }

    private func feature(_ symbol: String, _ title: String, _ text: String) -> some View {
        HStack(alignment: .top, spacing: 16) {
            Image(systemName: symbol)
                .font(.title3)
                .foregroundStyle(.white)
                .frame(width: 44, height: 44)
                .background(Brand.action, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.headline)
                Text(text).font(.subheadline).foregroundStyle(.secondary)
            }
        }
        .accessibilityElement(children: .combine)
    }
}
