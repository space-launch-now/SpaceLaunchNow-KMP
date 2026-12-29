// TerminusLaunchClient.swift
// LaunchWidget
//
// The widget's own launch source (Tasks#2326). It calls the Terminus mini list with
// URLSession and decodes the few fields the widgets draw. The widget no longer links the
// shared Kotlin framework (ComposeApp), which cut the widget executable from about 115 MB
// to a few MB.
//
// This file uses Foundation only, so the LaunchWidgetTests target compiles it too.
// The filters live in WidgetLaunchFilters.swift and the last-page cache in WidgetLaunchCache.swift.

import Foundation

/// The App Group both the app and the widget can open (the one in LaunchWidgetExtension.entitlements).
enum WidgetAppGroup {
    static let id = "group.me.calebjones.spacelaunchnow"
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
