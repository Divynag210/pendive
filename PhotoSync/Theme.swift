import SwiftUI

/// Colours and shared building blocks, matching the Android app.
enum Brand {
    static let indigo = Color(red: 0.165, green: 0.106, blue: 0.431)
    static let violet = Color(red: 0.424, green: 0.231, blue: 1.0)
    static let blue = Color(red: 0.239, green: 0.482, blue: 1.0)
    static let teal = Color(red: 0.0, green: 0.761, blue: 0.698)
    static let mint = Color(red: 0.486, green: 0.961, blue: 0.894)
    static let amber = Color(red: 1.0, green: 0.71, blue: 0.278)
    static let coral = Color(red: 1.0, green: 0.42, blue: 0.478)

    static let header = LinearGradient(
        colors: [indigo, violet, teal], startPoint: .topLeading, endPoint: .bottomTrailing
    )
    static let action = LinearGradient(colors: [violet, blue, teal], startPoint: .leading, endPoint: .trailing)
}

struct Card<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            content
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            Color(.secondarySystemGroupedBackground),
            in: RoundedRectangle(cornerRadius: 22, style: .continuous)
        )
        .shadow(color: .black.opacity(0.06), radius: 10, y: 4)
    }
}

/// The large rounded button at the bottom of a screen.
struct PillButtonStyle: ButtonStyle {
    var fill: LinearGradient = Brand.action
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity, minHeight: 56)
            .background {
                if isEnabled {
                    Capsule().fill(fill)
                } else {
                    Capsule().fill(Color.gray.opacity(0.45))
                }
            }
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.easeOut(duration: 0.12), value: configuration.isPressed)
    }
}
