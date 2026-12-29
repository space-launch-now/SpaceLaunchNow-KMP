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
        var components = URLComponents(
            url: baseURL.appendingPathComponent("api/v1/launches/mini/"),
            resolvingAgainstBaseURL: false
        )!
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

    static func fetchUpcoming(
        limit: Int = defaultLimit,
        filters: WidgetLaunchFilters,
        session: URLSession = .shared
    ) async throws -> [TerminusLaunch] {
        var request = URLRequest(url: miniListURL(limit: limit, filters: filters))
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
        return try decode(data)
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
        let name: String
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
                name: name,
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
