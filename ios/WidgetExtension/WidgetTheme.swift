import SwiftUI

/// Colours of the widgets: those that the app sends, and for the others the ones of a built-in theme.
struct WidgetTheme {
    var background: Color
    var textPrimary: Color
    var textSecondary: Color
    var positive: Color
    var negative: Color
    var headerBackground: Color
    var segmentBackground: Color
    var segmentSelected: Color
    var segmentSelectedText: Color
    var segmentText: Color
    var positiveBackground: Color
    var negativeBackground: Color
    var cardBackground: Color
    var avatarBackground: Color
    var avatarText: Color

    /// Names of the colours in the TS code. Its border is only for Android.
    private static let names: [String: WritableKeyPath<WidgetTheme, Color>] = [
        "background": \.background,
        "textPrimary": \.textPrimary,
        "textSecondary": \.textSecondary,
        "positive": \.positive,
        "negative": \.negative,
        "headerBackground": \.headerBackground,
        "segmentBackground": \.segmentBackground,
        "segmentSelected": \.segmentSelected,
        "segmentSelectedText": \.segmentSelectedText,
        "segmentText": \.segmentText,
        "positiveBackground": \.positiveBackground,
        "negativeBackground": \.negativeBackground,
        "cardBackground": \.cardBackground,
        "avatarBackground": \.avatarBackground,
        "avatarText": \.avatarText
    ]

    static var current: WidgetTheme {
        var theme = builtIn
        for (name, text) in WidgetStore.colors {
            if let path = names[name], let rgb = WidgetColor.rgb(text) {
                theme[keyPath: path] = Color(hex: rgb)
            }
        }
        return theme
    }

    private static var builtIn: WidgetTheme {
        switch WidgetStore.themeCode {
        case "dark": return dark
        case "high-contrast-dark": return highContrastDark
        default: return light
        }
    }

    private static let light = WidgetTheme(
        background: Color(hex: 0xFFFFFF), textPrimary: Color(hex: 0x1B1B1B),
        textSecondary: Color(hex: 0x707070), positive: Color(hex: 0x027A48),
        negative: Color(hex: 0xD31D23), headerBackground: Color(hex: 0xEAEAEA),
        segmentBackground: Color(hex: 0xEEEEEE),
        segmentSelected: Color(hex: 0xFFFFFF), segmentSelectedText: Color(hex: 0x1B1B1B),
        segmentText: Color(hex: 0x1B1B1B), positiveBackground: Color(hex: 0xEDFFF3),
        negativeBackground: Color(hex: 0xFFEDED), cardBackground: Color(hex: 0xF5F5F5),
        avatarBackground: Color(hex: 0xDEEEFF), avatarText: Color(hex: 0x0B57D0))

    private static let dark = WidgetTheme(
        background: Color(hex: 0x131722), textPrimary: Color(hex: 0xDCE0E5),
        textSecondary: Color(hex: 0xB7B9BE), positive: Color(hex: 0x00AD93),
        negative: Color(hex: 0xFE625D), headerBackground: Color(hex: 0x112D43),
        segmentBackground: Color(hex: 0x2F2F2F),
        segmentSelected: Color(hex: 0x505050), segmentSelectedText: Color(hex: 0xD1D4DC),
        segmentText: Color(hex: 0xD1D4DC), positiveBackground: Color(hex: 0x002D07),
        negativeBackground: Color(hex: 0x3A0000), cardBackground: Color(hex: 0x2A2B2F),
        avatarBackground: Color(hex: 0x112D43), avatarText: Color(hex: 0xDCE0E5))

    private static let highContrastDark = WidgetTheme(
        background: Color(hex: 0x131722), textPrimary: Color(hex: 0xDCE0E5),
        textSecondary: Color(hex: 0xB7B9BE), positive: Color(hex: 0x4BBB35),
        negative: Color(hex: 0xFE7B77), headerBackground: Color(hex: 0x2A457A),
        segmentBackground: Color(hex: 0xF2F8FF),
        segmentSelected: Color(hex: 0x2A457A), segmentSelectedText: Color(hex: 0xDCE0E5),
        segmentText: Color(hex: 0x131722), positiveBackground: Color(hex: 0x002D07),
        negativeBackground: Color(hex: 0x3A0000), cardBackground: Color(hex: 0x2A2B2F),
        avatarBackground: Color(hex: 0x2A457A), avatarText: Color(hex: 0xDCE0E5))

    func changeColor(_ value: Double) -> Color {
        if value == 0 {
            return textPrimary
        }
        return value > 0 ? positive : negative
    }

    func changeBackground(_ value: Double) -> Color {
        if value == 0 {
            return cardBackground
        }
        return value > 0 ? positiveBackground : negativeBackground
    }
}

private extension Color {
    init(hex: UInt32) {
        self.init(
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255)
    }
}
