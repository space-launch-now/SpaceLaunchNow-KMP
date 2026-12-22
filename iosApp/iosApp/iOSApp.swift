import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    // Register AppDelegate for Firebase initialization
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate
    
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    handleDeepLink(url)
                }
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL {
                        handleWebLink(url)
                    }
                }
        }
    }
    
    // SwiftUI can deliver one Universal Link to both onOpenURL and onContinueUserActivity.
    // Ignore the same URL arriving twice within a second so the screen opens once.
    private static var lastWebLink: (url: String, time: Date)?

    private func handleWebLink(_ url: URL) {
        guard url.scheme == "https" || url.scheme == "http" else { return }
        let now = Date()
        if let last = Self.lastWebLink, last.url == url.absoluteString, now.timeIntervalSince(last.time) < 1.0 {
            return
        }
        Self.lastWebLink = (url.absoluteString, now)
        // Dispatch asynchronously so the Compose view hierarchy is ready on cold start.
        DispatchQueue.main.async {
            MainViewControllerKt.setWebLink(url: url.absoluteString)
        }
    }

    private func handleDeepLink(_ url: URL) {
        if url.scheme == "https" || url.scheme == "http" {
            handleWebLink(url)
            return
        }
        guard url.scheme == "spacelaunchnow" else { return }
        
        switch url.host {
        case "subscription":
            // Navigate to subscription screen
            MainViewControllerKt.setNavigationDestination(destination: "subscription")
            print("Deep link: Navigating to subscription screen")
            
        default:
            print("Deep link: Unknown host: \(url.host ?? "nil")")
        }
    }
}
