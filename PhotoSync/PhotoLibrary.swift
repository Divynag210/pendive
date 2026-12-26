import Photos
import PhotosUI
import UIKit

enum PhotoLibrary {
    static func requestAccess() async -> PHAuthorizationStatus {
        await PHPhotoLibrary.requestAuthorization(for: .readWrite)
    }

    /// Photos (and optionally videos) taken within the span, oldest first.
    static func assets(in span: DaySpan, includeVideos: Bool) -> [PHAsset] {
        let options = PHFetchOptions()
        var predicates = [
            NSPredicate(format: "creationDate >= %@ AND creationDate < %@",
                        span.start as NSDate, span.end as NSDate)
        ]
        if !includeVideos {
            predicates.append(NSPredicate(format: "mediaType == %d", PHAssetMediaType.image.rawValue))
        }
        options.predicate = NSCompoundPredicate(andPredicateWithSubpredicates: predicates)
        options.sortDescriptors = [NSSortDescriptor(key: "creationDate", ascending: true)]

        var result: [PHAsset] = []
        PHAsset.fetchAssets(with: options).enumerateObjects { asset, _, _ in
            if asset.mediaType == .image || asset.mediaType == .video {
                result.append(asset)
            }
        }
        return result
    }

    /// A small preview for the screen.
    static func thumbnail(for asset: PHAsset, pixels: CGFloat) async -> UIImage? {
        let options = PHImageRequestOptions()
        // This mode calls back exactly once.
        options.deliveryMode = .highQualityFormat
        options.resizeMode = .fast
        options.isNetworkAccessAllowed = true
        return await withCheckedContinuation { continuation in
            PHImageManager.default().requestImage(
                for: asset,
                targetSize: CGSize(width: pixels, height: pixels),
                contentMode: .aspectFill,
                options: options
            ) { image, _ in
                continuation.resume(returning: image)
            }
        }
    }

    /// Lets someone who shared only some photos change which ones.
    @MainActor
    static func chooseMorePhotos(then done: @escaping @MainActor () -> Void) {
        let window = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
            .first { $0.isKeyWindow }
        guard let root = window?.rootViewController else { return }
        PHPhotoLibrary.shared().presentLimitedLibraryPicker(from: root) { _ in
            Task { @MainActor in done() }
        }
    }

    /// The files worth keeping for one item, with the name each should have.
    static func files(for asset: PHAsset) -> [(resource: PHAssetResource, name: String)] {
        let wanted: [(PHAssetResource, ResourceRole)] = PHAssetResource.assetResources(for: asset)
            .compactMap { resource in
                role(of: resource.type, in: asset.mediaType).map { (resource, $0) }
            }
        guard let primary = wanted.first(where: { $0.1 == .original })?.0 ?? wanted.first?.0 else {
            return []
        }
        let names = FileNaming.fileNames(
            assetID: asset.localIdentifier,
            primaryName: primary.originalFilename,
            resources: wanted.map { (role: $0.1, originalName: $0.0.originalFilename) }
        )
        return zip(wanted, names).map { (resource: $0.0, name: $1) }
    }

    private static func role(of type: PHAssetResourceType, in media: PHAssetMediaType) -> ResourceRole? {
        switch type {
        case .photo: return .original
        case .video: return media == .video ? .original : nil
        case .pairedVideo: return .liveVideo
        case .alternatePhoto: return .alternate
        case .fullSizePhoto, .fullSizeVideo, .fullSizePairedVideo: return .edited
        default: return nil // edit instructions and other internal data
        }
    }

    /// Writes one file out of the library, downloading it from iCloud if needed.
    static func export(_ resource: PHAssetResource, to url: URL) async throws {
        let options = PHAssetResourceRequestOptions()
        options.isNetworkAccessAllowed = true
        try await PHAssetResourceManager.default().writeData(for: resource, toFile: url, options: options)
    }
}
