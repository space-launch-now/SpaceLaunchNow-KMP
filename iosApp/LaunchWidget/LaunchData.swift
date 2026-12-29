import CryptoKit
import Foundation
import SwiftUI
import UIKit
import WidgetKit

// MARK: - Launch Data Models
struct LaunchEntry: WidgetKit.TimelineEntry {
    let date: Date
    let launches: [LaunchData]
    let isPlaceholder: Bool
    let errorMessage: String?
    let hasWidgetAccess: Bool  // Premium entitlement check

    static var placeholder: LaunchEntry {
        LaunchEntry(
            date: Date(),
            launches: [LaunchData.placeholder],
            isPlaceholder: true,
            errorMessage: nil,
            hasWidgetAccess: true  // Show placeholder as if they have access
        )
    }
}

struct LaunchData: Identifiable {
    let id: String
    let name: String
    let agency: String
    let agencyAbbrev: String?
    let location: String
    let launchTime: Date
    let status: String
    let imageUrl: String?
    var image: UIImage?

    var displayAgency: String {
        if agency.count > 15, let abbrev = agencyAbbrev, !abbrev.isEmpty {
            return abbrev
        }
        return agency
    }
    /// Splits "Provider | Vehicle" into two lines
    var formattedName: String {
        name
    }
    var timeUntilLaunch: String {
        let interval = launchTime.timeIntervalSinceNow

        if interval < 0 {
            // Launch has already happened - show time since launch
            let timeSince = abs(interval)
            let totalDays = Int(timeSince / 86400)
            let hours = Int((timeSince.truncatingRemainder(dividingBy: 86400)) / 3600)
            let minutes = Int((timeSince.truncatingRemainder(dividingBy: 3600)) / 60)

            if totalDays > 0 {
                let dayText = totalDays == 1 ? "One day ago" : "\(totalDays) days ago"
                if hours > 0 {
                    return "\(dayText)"
                } else {
                    return "\(dayText)"
                }
            } else if hours > 0 {
                if minutes > 0 {
                    return "\(hours) hr, \(minutes) min ago"
                } else {
                    return "\(hours) hr ago"
                }
            } else if minutes > 0 {
                return "\(minutes) min ago"
            } else {
                return "Just launched"
            }
        }

        let totalDays = Int(interval / 86400)
        let hours = Int((interval.truncatingRemainder(dividingBy: 86400)) / 3600)
        let minutes = Int((interval.truncatingRemainder(dividingBy: 3600)) / 60)

        // Format like "One day 2 hr, 45 min" or "2 days 5 hr, 30 min"
        if totalDays > 0 {
            let dayText = totalDays == 1 ? "One day" : "\(totalDays) days"
            if hours > 0 && minutes > 0 {
                return "\(dayText) \(hours) hr, \(minutes) min"
            } else if hours > 0 {
                return "\(dayText) \(hours) hr"
            } else {
                return "\(dayText)"
            }
        } else if hours > 0 {
            if minutes > 0 {
                return "\(hours) hr, \(minutes) min"
            } else {
                return "\(hours) hr"
            }
        } else if minutes > 0 {
            return "\(minutes) min"
        } else {
            return "Less than 1 min"
        }
    }

    static var placeholder: LaunchData {
        LaunchData(
            id: "1",
            name: "Falcon 9 Block 5 | Starlink Group",
            agency: "SpaceX",
            agencyAbbrev: nil,
            location: "Kennedy Space Center, FL",
            launchTime: Date().addingTimeInterval(3600),
            status: "Go",
            imageUrl: nil,
            image: nil
        )
    }
}

extension LaunchData {
    /// A row from the Terminus client. In an extension so the memberwise init stays.
    init(_ launch: TerminusLaunch) {
        self.init(
            id: launch.id,
            name: launch.name,
            agency: launch.agency,
            agencyAbbrev: launch.agencyAbbrev,
            location: launch.location,
            launchTime: launch.launchTime,
            status: launch.status,
            imageUrl: launch.imageUrl,
            image: nil
        )
    }
}

// MARK: - Widget Provider
struct LaunchProvider: WidgetKit.TimelineProvider {
    typealias Entry = LaunchEntry

    // Placeholder while widget is loading
    func placeholder(in context: Context) -> LaunchEntry {
        print("🚀 Widget: placeholder() called")
        return .placeholder
    }

    // Shown in widget gallery
    func getSnapshot(in context: Context, completion: @escaping (LaunchEntry) -> Void) {
        print("🚀 Widget: getSnapshot() called, isPreview: \(context.isPreview)")
        if context.isPreview {
            completion(.placeholder)
        } else {
            Task {
                let entry = await fetchLaunches()
                completion(entry)
            }
        }
    }

    // Provides timeline of entries
    func getTimeline(in context: Context, completion: @escaping (Timeline<LaunchEntry>) -> Void) {
        print("🚀 Widget: getTimeline() called")
        Task {
            let entry = await fetchLaunches()

            // Refresh every 15 minutes
            let nextUpdate = Calendar.current.date(byAdding: .minute, value: 15, to: Date())!
            let timeline = Timeline(entries: [entry], policy: .after(nextUpdate))

            completion(timeline)
        }
    }

    // Fetch launches from Terminus (no shared Kotlin framework: the widget fetches in Swift)
    private func fetchLaunches() async -> LaunchEntry {
        // Check if user has widget access using fail-safe cache
        print("🚀 Widget: Checking widget access...")
        let accessState = WidgetAccessState.readFromCache()
        print(
            "🚀 Widget: Widget access: \(accessState.shouldShowUnlocked) (hasAccess=\(accessState.hasAccess), wasEverPremium=\(accessState.wasEverPremium), expiry=\(String(describing: accessState.subscriptionExpiry)))"
        )

        // If no access, return locked entry
        if !accessState.shouldShowUnlocked {
            print("🚀 Widget: User does not have widget access - showing paywall")
            return LaunchEntry(
                date: Date(),
                launches: [],
                isPlaceholder: false,
                errorMessage: nil,
                hasWidgetAccess: false
            )
        }

        let filters = WidgetLaunchFilters.read(
            from: UserDefaults(suiteName: "group.me.calebjones.spacelaunchnow"))

        do {
            print("🚀 Widget: Fetching launches from Terminus...")
            let rows = try await TerminusLaunchClient.fetchUpcoming(filters: filters)
            print("🚀 Widget: Got \(rows.count) launches")

            guard !rows.isEmpty else {
                // The same message the widget showed before the change.
                return LaunchEntry(
                    date: Date(),
                    launches: [],
                    isPlaceholder: false,
                    errorMessage: "API returned \(rows.count) items but 0 were valid",
                    hasWidgetAccess: true
                )
            }

            // Download images for launches
            var launches = rows.map { LaunchData($0) }
            for i in launches.indices {
                if let urlString = launches[i].imageUrl {
                    launches[i].image = await Self.downloadImage(from: urlString, maxSize: 200)
                }
            }
            return LaunchEntry(
                date: Date(),
                launches: launches,
                isPlaceholder: false,
                errorMessage: nil,
                hasWidgetAccess: true
            )
        } catch {
            let errorMsg = "Error: \(error.localizedDescription)"
            print("🚀 Widget error: \(errorMsg)")
            return LaunchEntry(
                date: Date(),
                launches: [],
                isPlaceholder: false,
                errorMessage: errorMsg,
                hasWidgetAccess: true
            )
        }
    }

    // MARK: - Image Download & Cache

    private static var imageCacheDir: URL {
        let container =
            FileManager.default.containerURL(
                forSecurityApplicationGroupIdentifier: "group.me.calebjones.spacelaunchnow"
            ) ?? FileManager.default.temporaryDirectory
        let cacheDir = container.appendingPathComponent("widget_image_cache")
        try? FileManager.default.createDirectory(at: cacheDir, withIntermediateDirectories: true)
        return cacheDir
    }

    static func cacheFile(for urlString: String) -> URL {
        let data = Data(urlString.utf8)
        let hash = SHA256.hash(data: data)
        let hashString = hash.compactMap { String(format: "%02x", $0) }.joined()
        return imageCacheDir.appendingPathComponent(hashString + ".jpg")
    }

    private static func downloadImage(from urlString: String, maxSize: CGFloat) async -> UIImage? {
        let cacheFile = cacheFile(for: urlString)

        // Check cache (valid for 1 hour)
        if let attrs = try? FileManager.default.attributesOfItem(atPath: cacheFile.path),
            let modified = attrs[.modificationDate] as? Date,
            Date().timeIntervalSince(modified) < 3600,
            let cached = UIImage(contentsOfFile: cacheFile.path)
        {
            print("🖼️ Widget: Using cached image for \(urlString)")
            return cached
        }

        guard let url = URL(string: urlString) else { return nil }

        do {
            let (data, _) = try await URLSession.shared.data(from: url)
            guard let original = UIImage(data: data) else { return nil }

            // Downscale to save memory
            let scale = min(maxSize / original.size.width, maxSize / original.size.height, 1.0)
            let newSize = CGSize(
                width: original.size.width * scale, height: original.size.height * scale)
            let renderer = UIGraphicsImageRenderer(size: newSize)
            let resized = renderer.image { _ in
                original.draw(in: CGRect(origin: .zero, size: newSize))
            }

            // Cache to disk
            if let jpegData = resized.jpegData(compressionQuality: 0.7) {
                try? jpegData.write(to: cacheFile)
            }

            print("🖼️ Widget: Downloaded & cached image for \(urlString)")
            return resized
        } catch {
            print("🖼️ Widget: Failed to download image: \(error.localizedDescription)")
            return nil
        }
    }
}
