import Photos
import SwiftUI

private enum DateField: String, Identifiable {
    case from, to
    var id: String { rawValue }
}

struct DatesCard: View {
    @ObservedObject var model: SyncViewModel
    @State private var editing: DateField?

    var body: some View {
        Card {
            Text("Which dates?").font(.title3.bold())

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(DatePreset.allCases) { preset in
                        chip(preset)
                    }
                }
            }

            HStack(spacing: 10) {
                tile("FROM", model.fromDate) { editing = .from }
                Image(systemName: "arrow.right").foregroundStyle(Brand.violet)
                tile("TO", model.toDate) { editing = .to }
            }

            Toggle("Include videos", isOn: Binding(
                get: { model.includeVideos },
                set: { model.chooseVideos($0) }
            ))
            .tint(Brand.violet)

            if model.hasAccess {
                matches
            }
        }
        .sheet(item: $editing) { field in
            DateSheet(
                title: field == .from ? "First day" : "Last day",
                date: field == .from ? model.fromDate : model.toDate
            ) { picked in
                if field == .from { model.chooseFrom(picked) } else { model.chooseTo(picked) }
            }
        }
    }

    private func chip(_ preset: DatePreset) -> some View {
        let selected = model.isSelected(preset)
        return Button { model.choose(preset) } label: {
            Text(preset.title)
                .font(.footnote.weight(.semibold))
                .foregroundStyle(selected ? Color.white : Brand.violet)
                .padding(.horizontal, 14)
                .padding(.vertical, 9)
                .background {
                    if selected {
                        Capsule().fill(Brand.action)
                    } else {
                        Capsule().fill(Brand.violet.opacity(0.13))
                    }
                }
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func tile(_ label: String, _ date: Date, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Text(label).font(.caption2.bold()).foregroundStyle(Brand.violet)
                Text(date.formatted(.dateTime.day()))
                    .font(.system(size: 38, weight: .heavy, design: .rounded))
                Text(date.formatted(.dateTime.month(.abbreviated).year()))
                    .font(.subheadline.weight(.medium))
                Text(date.formatted(.dateTime.weekday(.wide)))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
            .background(Brand.violet.opacity(0.08), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var matches: some View {
        if let found = model.matches {
            HStack(alignment: .firstTextBaseline, spacing: 6) {
                Text("\(found.count)")
                    .font(.system(size: 30, weight: .heavy, design: .rounded))
                    .foregroundStyle(Brand.violet)
                    .contentTransition(.numericText())
                Text("items in these dates").font(.subheadline).foregroundStyle(.secondary)
            }
            .accessibilityElement(children: .combine)

            if !found.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    // Not lazy, so the row is as tall as its text needs at any text size.
                    HStack(alignment: .top, spacing: 8) {
                        ForEach(found.prefix(24), id: \.localIdentifier) { asset in
                            DatedThumbnail(asset: asset, side: 76)
                        }
                        if found.count > 24 {
                            Text("+\(found.count - 24)")
                                .font(.headline)
                                .foregroundStyle(.white)
                                .frame(width: 76, height: 76)
                                .background(Brand.action, in: RoundedRectangle(cornerRadius: 12))
                        }
                    }
                }
            }
        } else {
            ProgressView().frame(maxWidth: .infinity)
        }
    }
}

private struct DateSheet: View {
    let title: String
    let onPick: (Date) -> Void

    @State private var date: Date
    @Environment(\.dismiss) private var dismiss

    init(title: String, date: Date, onPick: @escaping (Date) -> Void) {
        self.title = title
        self.onPick = onPick
        _date = State(initialValue: date)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                DatePicker(title, selection: $date, in: ...Date(), displayedComponents: .date)
                    .datePickerStyle(.graphical)
                    .padding()
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") {
                        onPick(date)
                        dismiss()
                    }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

struct Thumbnail: View {
    let asset: PHAsset
    let side: CGFloat

    @State private var image: UIImage?
    @Environment(\.displayScale) private var scale

    var body: some View {
        ZStack {
            Brand.violet.opacity(0.15)
            if let image {
                Image(uiImage: image).resizable().scaledToFill()
            }
            if asset.mediaType == .video {
                Image(systemName: "play.circle.fill")
                    .font(.title2)
                    .foregroundStyle(.white)
                    .shadow(radius: 3)
            }
        }
        .frame(width: side, height: side)
        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        .task(id: asset.localIdentifier) {
            image = await PhotoLibrary.thumbnail(for: asset, pixels: side * scale)
        }
        .accessibilityLabel(asset.mediaType == .video ? "Video" : "Photo")
    }
}

/// A preview with the time and day it was taken underneath.
struct DatedThumbnail: View {
    let asset: PHAsset
    let side: CGFloat

    var body: some View {
        VStack(spacing: 4) {
            Thumbnail(asset: asset, side: side)
            if let taken = asset.creationDate {
                VStack(spacing: 0) {
                    // Follows the phone's own 12 or 24 hour setting.
                    Text(taken.formatted(date: .omitted, time: .shortened))
                        .font(.caption.weight(.semibold))
                        .accessibilityIdentifier("takenAt")
                    Text(taken.formatted(.dateTime.day().month(.abbreviated)))
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                }
                .lineLimit(1)
                .minimumScaleFactor(0.6)
            }
        }
        .frame(width: side)
    }
}

struct DriveCard: View {
    let drive: DriveInfo?
    let choose: () -> Void

    var body: some View {
        Card {
            HStack(spacing: 14) {
                Image(systemName: "externaldrive.fill")
                    .font(.title2)
                    .foregroundStyle(.white)
                    .frame(width: 52, height: 52)
                    .background {
                        if drive == nil {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Color.gray.opacity(0.6))
                        } else {
                            RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Brand.action)
                        }
                    }
                VStack(alignment: .leading, spacing: 2) {
                    Text(drive?.name ?? "No pendrive yet").font(.headline)
                    Text(drive.map { "Folder: \($0.folder)" } ?? "Plug it in, then choose a folder on it.")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 0)
                Button(drive == nil ? "Choose" : "Change", action: choose)
                    .buttonStyle(.bordered)
            }
            if let free = drive?.freeBytes, let total = drive?.totalBytes {
                ProgressView(value: Double(max(0, total - free)), total: Double(total))
                    .tint(Brand.teal)
                Text("\(Self.size(free)) free of \(Self.size(total))")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            } else {
                Text("In the picker, open Browse and pick your drive under Locations.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private static func size(_ bytes: Int64) -> String {
        ByteCountFormatter.string(fromByteCount: bytes, countStyle: .file)
    }
}

struct SyncingCard: View {
    let progress: SyncProgress?

    var body: some View {
        let total = progress?.total ?? 0
        let done = progress?.done ?? 0
        let fraction = total == 0 ? 0 : Double(done) / Double(total)

        Card {
            VStack(spacing: 16) {
                ZStack {
                    ProgressRing(fraction: fraction)
                    VStack(spacing: 2) {
                        Text("\(Int(fraction * 100))%")
                            .font(.system(size: 42, weight: .heavy, design: .rounded))
                        Text("\(done) of \(total)").font(.subheadline).foregroundStyle(.secondary)
                    }
                }
                .frame(width: 200, height: 200)

                if let asset = progress?.current {
                    DatedThumbnail(asset: asset, side: 76)
                }
                Text("\(progress?.copied ?? 0) copied · \(progress?.skipped ?? 0) already there")
                    .font(.subheadline)
                Text("Keep the app open and the drive plugged in.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity)
        }
    }
}

struct ResultCard: View {
    let result: SyncResult
    let failures: [String]

    var body: some View {
        Card {
            VStack(spacing: 12) {
                ResultMark(success: result.success)
                Text(result.title).font(.title2.bold())
                Text(result.detail)
                    .multilineTextAlignment(.center)
                    .foregroundStyle(.secondary)
                ForEach(Array(failures.prefix(20).enumerated()), id: \.offset) { _, failure in
                    Text(failure).font(.footnote).foregroundStyle(Brand.coral)
                }
            }
            .frame(maxWidth: .infinity)
        }
    }
}
