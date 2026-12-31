import Foundation

/// Colours from the TS code. Compiled into the app and into the widget extension.
enum WidgetColor {

    /// Returns 0xRRGGBB for #RRGGBB and #RGB, or nil for everything else.
    static func rgb(_ text: String) -> UInt32? {
        guard text.hasPrefix("#") else { return nil }
        var digits = String(text.dropFirst())
        if digits.count == 3 {
            digits = digits.map { "\($0)\($0)" }.joined()
        }
        guard digits.count == 6, digits.allSatisfy({ $0.isASCII && $0.isHexDigit }) else { return nil }
        return UInt32(digits, radix: 16)
    }
}
