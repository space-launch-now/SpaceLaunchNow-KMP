// WidgetLaunchCache.swift
// LaunchWidget
//
// The last page the widget read (Tasks#2326). Foundation only, so the LaunchWidgetTests
// target compiles it too.

import Foundation

/// The last page the client read, kept in the widget's App Group so the widget can draw it when
/// the next read fails. One file per widget request shape: a page for other filters is not used.
struct WidgetLaunchCache {
    let directory: URL

    private struct Stored: Codable {
        let url: String
        let body: Data
    }

    /// The App Group container, or the temporary folder when the group cannot be opened.
    static var appGroup: WidgetLaunchCache {
        let container =
            FileManager.default.containerURL(
                forSecurityApplicationGroupIdentifier: WidgetAppGroup.id
            ) ?? FileManager.default.temporaryDirectory
        return WidgetLaunchCache(directory: container.appendingPathComponent("widget_launch_cache"))
    }

    private var file: URL { directory.appendingPathComponent("last_page.json") }

    func save(body: Data, for url: URL) {
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        guard let data = try? JSONEncoder().encode(Stored(url: url.absoluteString, body: body)) else {
            return
        }
        try? data.write(to: file, options: .atomic)
    }

    /// The stored body, only when it was read for exactly this request.
    func load(for url: URL) -> Data? {
        guard let data = try? Data(contentsOf: file),
            let stored = try? JSONDecoder().decode(Stored.self, from: data),
            stored.url == url.absoluteString
        else { return nil }
        return stored.body
    }
}
