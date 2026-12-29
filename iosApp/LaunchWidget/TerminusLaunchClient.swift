// TerminusLaunchClient.swift
// LaunchWidget
//
// The widget's own launch source (Tasks#2326). It calls the Terminus mini list with
// URLSession and decodes the few fields the widgets draw. The widget no longer links the
// shared Kotlin framework (ComposeApp), which cut the widget executable from about 115 MB
// to a few MB.
//
// This file uses Foundation only, so the LaunchWidgetTests target compiles it too.

import Foundation

// MARK: - Filters

/// The user's launch filters, as the app writes them to the widget's App Group.
///
/// The app computes the final id lists (it expands grouped locations and honours "follow all
/// launches") and writes them as string arrays. An empty list means "no filter". The key names
/// are repeated in `WidgetFilterSnapshot.Keys` in Kotlin (commonMain/widgets); change both.
struct WidgetLaunchFilters: Equatable {
    let agencyIds: [Int]
    let locationIds: [Int]
    let hideTbd: Bool

    static let none = WidgetLaunchFilters(agencyIds: [], locationIds: [], hideTbd: false)

    enum Keys {
        static let agencyIds = "widget_filter_agency_ids"
        static let locationIds = "widget_filter_location_ids"
        static let hideTbd = "widget_filter_hide_tbd"
    }

    /// Status ids shown when TBD (2) and TBC (8) are hidden. The same list as the Kotlin
    /// repository (`TerminusLaunchRepositoryImpl.hideTbdStatusIds`).
    static let statusIdsWithoutTbd = [1, 3, 4, 5, 6, 7, 9]

    /// Reads the filters from the shared defaults. A missing key means no filter.
    static func read(from defaults: UserDefaults?) -> WidgetLaunchFilters {
        guard let defaults else { return .none }
        return WidgetLaunchFilters(
            agencyIds: ids(defaults.array(forKey: Keys.agencyIds)),
            locationIds: ids(defaults.array(forKey: Keys.locationIds)),
            hideTbd: defaults.bool(forKey: Keys.hideTbd)
        )
    }

    private static func ids(_ raw: [Any]?) -> [Int] {
        (raw ?? []).compactMap { item in
            if let text = item as? String { return Int(text) }
            return item as? Int
        }
    }
}

// MARK: - Launch row

/// One launch, as the widgets draw it.
struct TerminusLaunch: Equatable {
    let id: String
    let name: String
    let agency: String
    let agencyAbbrev: String?
    let location: String
    let launchTime: Date
    let status: String
    let imageUrl: String?
}

// MARK: - Client

enum TerminusLaunchClientError: Error, Equatable {
    case badStatus(Int)
    case notHTTP
}

enum TerminusLaunchClient {
    /// Release builds use production only; the Debug Settings host switch is app-only.
    static let baseURL = URL(string: "https://terminus.spacelaunchnow.app")!

    static let defaultLimit = 10

    // MARK: Request

    /// `/api/v1/launches/mini/` with the same parameters as the Kotlin widget list
    /// (`TerminusLaunchRepositoryImpl.getUpcomingLaunchesForWidget`).
    static func miniListURL(
        limit: Int = defaultLimit,
        filters: WidgetLaunchFilters,
        baseURL: URL = TerminusLaunchClient.baseURL
    ) -> URL {
        var components = URLComponents(url: baseURL, resolvingAgainstBaseURL: false)!
        components.path = "/api/v1/launches/mini/"
        var items = [
            URLQueryItem(name: "limit", value: String(limit)),
            URLQueryItem(name: "upcoming", value: "true"),
            URLQueryItem(name: "ordering", value: "net"),
        ]
        if !filters.agencyIds.isEmpty {
            items.append(URLQueryItem(name: "lsp__id", value: join(filters.agencyIds)))
        }
        if !filters.locationIds.isEmpty {
            items.append(URLQueryItem(name: "location__ids", value: join(filters.locationIds)))
        }
        if filters.hideTbd {
            items.append(
                URLQueryItem(
                    name: "status__ids", value: join(WidgetLaunchFilters.statusIdsWithoutTbd)))
        }
        components.queryItems = items
        return components.url!
    }

    private static func join(_ ids: [Int]) -> String {
        ids.map(String.init).joined(separator: ",")
    }

    /// Terminus needs no key or login; it asks only for a User-Agent that names the app.
    static func userAgent(bundle: Bundle = .main) -> String {
        let version = bundle.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String
        return "SpaceLaunchNow-v\(version ?? "0") (iOS Widget)"
    }

    // MARK: Fetch

    /// Reads the next launches. A failed read (no network, a bad status, a body that does not
    /// decode) falls back to the last page this same request read, when [cache] holds one, so a
    /// flaky connection does not blank the widget. With no cached page the error is thrown.
    static func fetchUpcoming(
        limit: Int = defaultLimit,
        filters: WidgetLaunchFilters,
        session: URLSession = .shared,
        cache: WidgetLaunchCache? = .appGroup
    ) async throws -> [TerminusLaunch] {
        let url = miniListURL(limit: limit, filters: filters)
        do {
            let data = try await read(url, session: session)
            let rows = try decode(data)
            cache?.save(body: data, for: url)
            return rows
        } catch {
            if let cached = cache?.load(for: url), let rows = try? decode(cached) {
                return rows
            }
            throw error
        }
    }

    private static func read(_ url: URL, session: URLSession) async throws -> Data {
        var request = URLRequest(url: url)
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(userAgent(), forHTTPHeaderField: "User-Agent")
        request.timeoutInterval = 20

        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse else {
            throw TerminusLaunchClientError.notHTTP
        }
        guard (200..<300).contains(http.statusCode) else {
            throw TerminusLaunchClientError.badStatus(http.statusCode)
        }
        return data
    }

    // MARK: Decode

    /// Decodes a mini list page. A row with no launch time is skipped, as the widget did before.
    static func decode(_ data: Data) throws -> [TerminusLaunch] {
        let page = try JSONDecoder().decode(MiniListPage.self, from: data)
        return page.results.compactMap { $0.launch }
    }

    private struct MiniListPage: Decodable {
        let results: [Row]
    }

    private struct Row: Decodable {
        let id: String
        let name: String?
        let net: String?
        let status: Status?
        let image: Image?
        let launchServiceProvider: Provider?
        let locationName: String?

        enum CodingKeys: String, CodingKey {
            case id, name, net, status, image
            case launchServiceProvider = "launch_service_provider"
            case locationName = "location_name"
        }

        struct Status: Decodable { let name: String? }
        struct Image: Decodable {
            let imageUrl: String?
            enum CodingKeys: String, CodingKey { case imageUrl = "image_url" }
        }
        struct Provider: Decodable {
            let name: String?
            let abbrev: String?
        }

        var launch: TerminusLaunch? {
            guard let net, let launchTime = TerminusDate.parse(net) else { return nil }
            return TerminusLaunch(
                id: id,
                name: name ?? "",
                agency: launchServiceProvider?.name ?? "Unknown",
                agencyAbbrev: launchServiceProvider?.abbrev,
                location: locationName ?? "Unknown Location",
                launchTime: launchTime,
                status: status?.name ?? "Unknown",
                imageUrl: image?.imageUrl
            )
        }
    }
}

// MARK: - Last good page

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
                forSecurityApplicationGroupIdentifier: "group.me.calebjones.spacelaunchnow"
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

// MARK: - Dates

enum TerminusDate {
    /// Terminus sends ISO 8601 UTC, with or without fractional seconds.
    static func parse(_ text: String) -> Date? {
        let plain = ISO8601DateFormatter()
        plain.formatOptions = [.withInternetDateTime]
        if let date = plain.date(from: text) { return date }
        let fractional = ISO8601DateFormatter()
        fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return fractional.date(from: text)
    }
}
