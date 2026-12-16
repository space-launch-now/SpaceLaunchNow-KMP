//
//  NSEWeatherLine.swift
//  NotificationServiceExtension
//
//  The weather line of a pre-launch notification (Tasks#1811). It mirrors the Kotlin
//  WeatherNotificationLine (domain/weather/WeatherNotificationLine.kt) and WeatherUnits
//  (domain/weather/WeatherPresentation.kt): keep the two in step.
//
//  Example: "Forecast at liftoff: Drizzle · 26°C · wind 8 km/h · rain 92%".
//
//  The words use NSLocalizedString with the English text as the default, so a catalog can
//  translate them later. The extension has no string catalog yet, so it shows English.
//

import Foundation

enum NSEWeatherLine {

    /// The pre-launch types that carry the line (`notification_type`, lower case).
    private static let preLaunchTypes: Set<String> = ["twentyfourhour", "onehour", "tenminutes", "oneminute"]

    /// The line, or nil when the notification stays as it is: not a pre-launch notice, no `wx_*` keys,
    /// "Include weather" off, no Premium or 24 h unlock, or nothing in the keys to show.
    static func line(
        notificationType: String,
        userInfo: [AnyHashable: Any],
        preferences: NSEFilterPreferences
    ) -> String? {
        guard preferences.weatherInclude, preferences.weatherPremium else { return nil }
        return line(notificationType: notificationType, userInfo: userInfo, imperial: preferences.weatherImperial)
    }

    /// The same without the gate, so it can be tested.
    static func line(
        notificationType: String,
        userInfo: [AnyHashable: Any],
        imperial: Bool
    ) -> String? {
        guard preLaunchTypes.contains(notificationType.lowercased()) else { return nil }
        let hasWeatherKeys = userInfo.keys.contains { ($0 as? String)?.hasPrefix("wx_") == true }
        guard hasWeatherKeys else { return nil }

        var parts: [String] = []
        if let sky = skyWords(code: number(userInfo["wx_code"]).map { Int($0) }) {
            parts.append(sky)
        }
        if let celsius = number(userInfo["wx_temp_c"]) {
            let whole = roundHalfUp(imperial ? celsius * 9.0 / 5.0 + 32.0 : celsius)
            parts.append("\(whole)°\(imperial ? "F" : "C")")
        }
        if let metresPerSecond = number(userInfo["wx_wind_ms"]) {
            let whole = roundHalfUp(metresPerSecond * (imperial ? 2.2369362920544 : 3.6))
            let unit = imperial ? "mph" : "km/h"
            parts.append(String(format: localized("weather_notification_wind", "wind %d %@"), whole, unit))
        }
        if let fact = extraFact(rain: number(userInfo["wx_rain_pct"]), cloud: number(userInfo["wx_cloud_pct"])) {
            parts.append(fact)
        }
        guard !parts.isEmpty else { return nil }
        return String(format: localized("weather_notification_line", "Forecast at liftoff: %@"), parts.joined(separator: " · "))
    }

    /// Rain chance from 30% up, else cloud cover, else nothing.
    private static func extraFact(rain: Double?, cloud: Double?) -> String? {
        if let rain = rain, percent(rain) >= 30 {
            return String(format: localized("weather_notification_rain", "rain %@"), "\(percent(rain))%")
        }
        if let cloud = cloud {
            return String(format: localized("weather_notification_clouds", "clouds %@"), "\(percent(cloud))%")
        }
        return nil
    }

    /// The sky words of a WMO weather code; Thunderstorm for 95 to 99. Nil for no code or an unknown one.
    static func skyWords(code: Int?) -> String? {
        guard let code = code else { return nil }
        switch code {
        case 0: return localized("weather_sky_clear", "Clear")
        case 1: return localized("weather_sky_mostly_clear", "Mostly clear")
        case 2: return localized("weather_sky_partly_cloudy", "Partly cloudy")
        case 3: return localized("weather_sky_overcast", "Overcast")
        case 45, 48: return localized("weather_sky_fog", "Fog")
        case 51...57: return localized("weather_sky_drizzle", "Drizzle")
        case 61...67: return localized("weather_sky_rain", "Rain")
        case 71...77, 85, 86: return localized("weather_sky_snow", "Snow")
        case 80...82: return localized("weather_sky_showers", "Showers")
        case 95...99: return localized("weather_sky_thunderstorm", "Thunderstorm")
        default: return nil
        }
    }

    /// FCM data arrives as strings; accept a number too.
    private static func number(_ value: Any?) -> Double? {
        let parsed: Double?
        if let string = value as? String {
            parsed = Double(string.trimmingCharacters(in: .whitespaces))
        } else if let number = value as? NSNumber {
            parsed = number.doubleValue
        } else {
            parsed = nil
        }
        guard let result = parsed, result.isFinite else { return nil }
        return result
    }

    /// Kotlin `roundToInt`: halves round up.
    private static func roundHalfUp(_ value: Double) -> Int { Int((value + 0.5).rounded(.down)) }

    private static func percent(_ value: Double) -> Int { min(100, max(0, roundHalfUp(value))) }

    private static func localized(_ key: String, _ english: String) -> String {
        NSLocalizedString(key, tableName: "NotificationText", bundle: .main, value: english, comment: "")
    }
}
