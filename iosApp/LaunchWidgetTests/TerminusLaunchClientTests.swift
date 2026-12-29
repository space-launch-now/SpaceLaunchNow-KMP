// TerminusLaunchClientTests.swift
// LaunchWidgetTests
//
// Tests for the widget's own launch source (Tasks#2326). Unlike CacheKeyTests, these run the
// real code: LaunchWidget/TerminusLaunchClient.swift is also a member of this test target
// with WidgetLaunchFilters.swift and WidgetLaunchCache.swift (Foundation only, so they compile
// outside the extension).

import Foundation
import XCTest

final class TerminusLaunchClientTests: XCTestCase {

    // MARK: - Fixture (rows trimmed from composeApp/src/desktopTest/resources/terminus/launches_mini_list.json)

    private let page = """
        {"count":4,"next":null,"previous":null,"results":[
        {"id":"ef9850ad-1096-425b-9d27-f7bbd186e61a","name":"Vulcan VC6L | Amazon Leo (LV-01)",
         "status":{"id":2,"name":"To Be Determined","abbrev":"TBD"},
         "net":"2026-11-13T00:00:00Z",
         "image":{"id":1,"name":"Vulcan","image_url":"https://example.test/vulcan.jpg","thumbnail_url":"https://example.test/vulcan_t.jpg"},
         "launch_service_provider":{"id":124,"name":"United Launch Alliance","abbrev":"ULA"},
         "location_name":"Cape Canaveral SFS, FL, USA","pad_name":"SLC-41","webcast_live":false},
        {"id":"a2975167-7c6f-4403-99e1-b40df17c8140","name":"Long March 8A | SatNet LEO Group TBD?",
         "status":{"id":8,"name":"To Be Confirmed"},
         "net":"2026-11-20T11:00:00.500Z",
         "image":null,
         "launch_service_provider":{"id":88,"name":"China Aerospace Science and Technology Corporation","abbrev":"CASC"},
         "location_name":"Wenchang Space Launch Site, People's Republic of China"},
        {"id":"no-net","name":"Row without a launch time","status":{"name":"Go"},"net":null,
         "launch_service_provider":{"name":"Nobody"},"location_name":"Nowhere"},
        {"id":"bare","name":"Row with only the required fields","net":"2026-12-01T10:00:00Z"},
        {"id":"nameless","net":"2026-12-02T10:00:00Z"}
        ]}
        """

    // MARK: - Decode

    func testDecodeMapsEveryFieldTheWidgetsDraw() throws {
        let rows = try TerminusLaunchClient.decode(Data(page.utf8))

        let first = try XCTUnwrap(rows.first)
        XCTAssertEqual(first.id, "ef9850ad-1096-425b-9d27-f7bbd186e61a")
        XCTAssertEqual(first.name, "Vulcan VC6L | Amazon Leo (LV-01)")
        XCTAssertEqual(first.agency, "United Launch Alliance")
        XCTAssertEqual(first.agencyAbbrev, "ULA")
        XCTAssertEqual(first.location, "Cape Canaveral SFS, FL, USA")
        XCTAssertEqual(first.status, "To Be Determined")
        XCTAssertEqual(first.imageUrl, "https://example.test/vulcan.jpg")
        XCTAssertEqual(first.launchTime, Date(timeIntervalSince1970: 1_794_528_000))  // 2026-11-13T00:00:00Z
    }

    func testDecodeAcceptsFractionalSecondsAndNullImage() throws {
        let rows = try TerminusLaunchClient.decode(Data(page.utf8))

        let second = rows[1]
        XCTAssertNil(second.imageUrl)
        XCTAssertEqual(second.launchTime.timeIntervalSince1970, 1_795_172_400.5, accuracy: 0.001)
    }

    func testDecodeSkipsRowsWithNoLaunchTime() throws {
        let rows = try TerminusLaunchClient.decode(Data(page.utf8))

        XCTAssertFalse(rows.contains { $0.id == "no-net" })
        XCTAssertEqual(rows.count, 4)
    }

    func testDecodeFillsTheSameDefaultsAsBefore() throws {
        let rows = try TerminusLaunchClient.decode(Data(page.utf8))

        let bare = try XCTUnwrap(rows.first { $0.id == "bare" })
        XCTAssertEqual(bare.agency, "Unknown")
        XCTAssertNil(bare.agencyAbbrev)
        XCTAssertEqual(bare.location, "Unknown Location")
        XCTAssertEqual(bare.status, "Unknown")
        XCTAssertNil(bare.imageUrl)
    }

    func testARowWithNoNameDoesNotFailThePage() throws {
        let rows = try TerminusLaunchClient.decode(Data(page.utf8))

        let nameless = try XCTUnwrap(rows.first { $0.id == "nameless" })
        XCTAssertEqual(nameless.name, "")
    }

    func testDecodeThrowsOnABodyThatIsNotAMiniList() {
        XCTAssertThrowsError(try TerminusLaunchClient.decode(Data("{\"detail\":\"nope\"}".utf8)))
    }

    // MARK: - Request URL

    private func query(_ url: URL) -> [String: String] {
        let items = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems ?? []
        return Dictionary(uniqueKeysWithValues: items.map { ($0.name, $0.value ?? "") })
    }

    func testURLWithNoFiltersAsksForTheNextTen() {
        let url = TerminusLaunchClient.miniListURL(filters: .none)

        let components = URLComponents(url: url, resolvingAgainstBaseURL: false)
        XCTAssertEqual(components?.host, "terminus.spacelaunchnow.app")
        XCTAssertEqual(components?.path, "/api/v1/launches/mini/")
        XCTAssertEqual(query(url), ["limit": "10", "upcoming": "true", "ordering": "net"])
    }

    func testURLCarriesAgencyAndLocationFiltersAsCommaLists() {
        let filters = WidgetLaunchFilters(agencyIds: [44, 121], locationIds: [12, 27], hideTbd: false)

        let params = query(TerminusLaunchClient.miniListURL(filters: filters))

        XCTAssertEqual(params["lsp__id"], "44,121")
        XCTAssertEqual(params["location__ids"], "12,27")
        XCTAssertNil(params["status__ids"])
    }

    func testURLHidesTbdAndTbcWhenAsked() {
        let filters = WidgetLaunchFilters(agencyIds: [], locationIds: [], hideTbd: true)

        let params = query(TerminusLaunchClient.miniListURL(filters: filters))

        XCTAssertEqual(params["status__ids"], "1,3,4,5,6,7,9")
        XCTAssertNil(params["lsp__id"])
        XCTAssertNil(params["location__ids"])
    }

    // MARK: - Filters from the App Group

    private func freshDefaults() -> UserDefaults {
        let name = "TerminusLaunchClientTests.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: name)!
        addTeardownBlock { defaults.removePersistentDomain(forName: name) }
        return defaults
    }

    func testFiltersReadTheListsTheAppWrites() {
        let defaults = freshDefaults()
        defaults.set(["44", "121"], forKey: "widget_filter_agency_ids")
        defaults.set(["12"], forKey: "widget_filter_location_ids")
        defaults.set(true, forKey: "widget_filter_hide_tbd")

        let filters = WidgetLaunchFilters.read(from: defaults)

        XCTAssertEqual(filters, WidgetLaunchFilters(agencyIds: [44, 121], locationIds: [12], hideTbd: true))
    }

    func testMissingKeysMeanNoFilter() {
        XCTAssertEqual(WidgetLaunchFilters.read(from: freshDefaults()), .none)
        XCTAssertEqual(WidgetLaunchFilters.read(from: nil), .none)
    }

    func testAnIdThatIsNotANumberIsDropped() {
        let defaults = freshDefaults()
        defaults.set(["44", "x", "121"], forKey: "widget_filter_agency_ids")

        XCTAssertEqual(WidgetLaunchFilters.read(from: defaults).agencyIds, [44, 121])
    }

    func testKeysMatchWhatTheKotlinAppWrites() {
        // composeApp/.../widgets/WidgetFilterSnapshot.kt (Keys) holds the same three names.
        XCTAssertEqual(WidgetLaunchFilters.Keys.agencyIds, "widget_filter_agency_ids")
        XCTAssertEqual(WidgetLaunchFilters.Keys.locationIds, "widget_filter_location_ids")
        XCTAssertEqual(WidgetLaunchFilters.Keys.hideTbd, "widget_filter_hide_tbd")
    }

    // MARK: - Fetch (URLProtocol stub, no network)

    private final class StubProtocol: URLProtocol {
        static var handler: ((URLRequest) -> (Int, Data))?
        static var lastRequest: URLRequest?

        override class func canInit(with request: URLRequest) -> Bool { true }
        override class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

        override func startLoading() {
            Self.lastRequest = request
            let (status, body) = Self.handler?(request) ?? (500, Data())
            let response = HTTPURLResponse(
                url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
            client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
            client?.urlProtocol(self, didLoad: body)
            client?.urlProtocolDidFinishLoading(self)
        }

        override func stopLoading() {}
    }

    private func stubbedSession() -> URLSession {
        let config = URLSessionConfiguration.ephemeral
        config.protocolClasses = [StubProtocol.self]
        return URLSession(configuration: config)
    }

    func testFetchSendsTheFiltersAndANamedUserAgentAndReturnsTheRows() async throws {
        StubProtocol.handler = { [page] _ in (200, Data(page.utf8)) }
        let filters = WidgetLaunchFilters(agencyIds: [121], locationIds: [], hideTbd: false)

        let rows = try await TerminusLaunchClient.fetchUpcoming(
            filters: filters, session: stubbedSession(), cache: nil)

        XCTAssertEqual(rows.count, 4)
        let request = try XCTUnwrap(StubProtocol.lastRequest)
        XCTAssertEqual(query(try XCTUnwrap(request.url))["lsp__id"], "121")
        XCTAssertTrue(request.value(forHTTPHeaderField: "User-Agent")?.hasPrefix("SpaceLaunchNow-v") == true)
        XCTAssertEqual(request.value(forHTTPHeaderField: "Accept"), "application/json")
        XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"), "Terminus needs no key")
    }

    func testFetchThrowsOnAClientError() async {
        StubProtocol.handler = { _ in (404, Data()) }

        do {
            _ = try await TerminusLaunchClient.fetchUpcoming(
                filters: .none, session: stubbedSession(), cache: nil)
            XCTFail("a 404 must throw")
        } catch {
            XCTAssertEqual(error as? TerminusLaunchClientError, .badStatus(404))
        }
    }

    func testFetchThrowsOnAServerError() async {
        StubProtocol.handler = { _ in (503, Data()) }

        do {
            _ = try await TerminusLaunchClient.fetchUpcoming(
                filters: .none, session: stubbedSession(), cache: nil)
            XCTFail("a 503 must throw")
        } catch {
            XCTAssertEqual(error as? TerminusLaunchClientError, .badStatus(503))
        }
    }

    // MARK: - Last good page

    private func freshCache() -> WidgetLaunchCache {
        let dir = FileManager.default.temporaryDirectory
            .appendingPathComponent("TerminusLaunchClientTests-\(UUID().uuidString)")
        addTeardownBlock { try? FileManager.default.removeItem(at: dir) }
        return WidgetLaunchCache(directory: dir)
    }

    func testAFailedReadFallsBackToTheLastPageForTheSameRequest() async throws {
        let cache = freshCache()
        let session = stubbedSession()
        StubProtocol.handler = { [page] _ in (200, Data(page.utf8)) }
        let fresh = try await TerminusLaunchClient.fetchUpcoming(
            filters: .none, session: session, cache: cache)

        StubProtocol.handler = { _ in (503, Data()) }
        let fallback = try await TerminusLaunchClient.fetchUpcoming(
            filters: .none, session: session, cache: cache)

        XCTAssertEqual(fallback, fresh)
    }

    func testTheFallbackIsNotUsedForOtherFilters() async throws {
        let cache = freshCache()
        let session = stubbedSession()
        StubProtocol.handler = { [page] _ in (200, Data(page.utf8)) }
        _ = try await TerminusLaunchClient.fetchUpcoming(filters: .none, session: session, cache: cache)

        StubProtocol.handler = { _ in (503, Data()) }
        let other = WidgetLaunchFilters(agencyIds: [121], locationIds: [], hideTbd: false)
        do {
            _ = try await TerminusLaunchClient.fetchUpcoming(filters: other, session: session, cache: cache)
            XCTFail("a page for other filters must not be shown")
        } catch {
            XCTAssertEqual(error as? TerminusLaunchClientError, .badStatus(503))
        }
    }

    func testABadBodyAfterAGoodReadFallsBackToo() async throws {
        let cache = freshCache()
        let session = stubbedSession()
        StubProtocol.handler = { [page] _ in (200, Data(page.utf8)) }
        let fresh = try await TerminusLaunchClient.fetchUpcoming(
            filters: .none, session: session, cache: cache)

        StubProtocol.handler = { _ in (200, Data("not json".utf8)) }
        let fallback = try await TerminusLaunchClient.fetchUpcoming(
            filters: .none, session: session, cache: cache)

        XCTAssertEqual(fallback, fresh)
    }
}
