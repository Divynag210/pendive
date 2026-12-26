import SwiftUI

/// The full policy, readable offline, with the control to erase saved choices.
struct PrivacyView: View {
    let canForget: Bool
    let forget: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var confirmForget = false

    private static let onlineURL = URL(
        string: "https://github.com/Divynag210/pendive/blob/ios-2/ios-privacy/PRIVACY.md"
    )!

    /// The published policy, split into its paragraphs.
    private let blocks: [String] = {
        guard let url = Bundle.main.url(forResource: "PRIVACY", withExtension: "md"),
              let text = try? String(contentsOf: url, encoding: .utf8) else { return [] }
        return text.components(separatedBy: "\n\n")
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }()

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    ForEach(Array(blocks.enumerated()), id: \.offset) { _, block in
                        paragraph(block)
                    }
                    Link("View online", destination: Self.onlineURL)
                    if canForget {
                        Button("Forget my choices", role: .destructive) { confirmForget = true }
                            .buttonStyle(.bordered)
                    }
                }
                .padding(20)
                .frame(maxWidth: 640, alignment: .leading)
                .frame(maxWidth: .infinity)
            }
            .navigationTitle("Privacy")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
            .confirmationDialog("Forget the saved pendrive folder?", isPresented: $confirmForget,
                                titleVisibility: .visible) {
                Button("Forget my choices", role: .destructive) {
                    forget()
                    dismiss()
                }
            } message: {
                Text("Your photos and the copies on the drive stay where they are.")
            }
        }
    }

    @ViewBuilder
    private func paragraph(_ block: String) -> some View {
        if block.hasPrefix("## ") {
            Text(block.dropFirst(3)).font(.headline).padding(.top, 6)
        } else if block.hasPrefix("# ") {
            Text(block.dropFirst(2)).font(.title2.bold())
        } else {
            Text(Self.styled(block))
        }
    }

    /// Joins wrapped lines, keeps bullets apart and applies bold text.
    private static func styled(_ block: String) -> AttributedString {
        var text = ""
        for line in block.components(separatedBy: "\n") {
            let trimmed = line.trimmingCharacters(in: .whitespaces)
            if trimmed.hasPrefix("- ") {
                if !text.isEmpty { text += "\n" }
                text += "• " + trimmed.dropFirst(2)
            } else {
                if !text.isEmpty { text += " " }
                text += trimmed
            }
        }
        let options = AttributedString.MarkdownParsingOptions(
            interpretedSyntax: .inlineOnlyPreservingWhitespace
        )
        return (try? AttributedString(markdown: text, options: options)) ?? AttributedString(text)
    }
}
