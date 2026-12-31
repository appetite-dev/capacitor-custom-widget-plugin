# Accessibility

Everyone should be able to read and use the StockEdge home screen widgets, also with a screen reader, a
large font size or high contrast. This page says what works, what does not work yet, and how to report a
barrier. It describes version 9.1.0.

The widgets have not been audited against a standard such as WCAG, so we do not claim that they conform to
one. We use the WCAG 2.2 AA contrast of 4.5:1 for text as our target.

## What the widgets support

- **Screen readers**: each figure and each stock is read as one sentence, with words instead of signs and
  colours, for example "FII Cash Market (Provisional), net buy 4,731.02 crore rupees". The selected tab and
  the selected Gainers/Losers or High/Low are announced, and each refresh button names its widget.
- **Not only colour**: rises and falls also have a plus or minus sign. The large FII/DII tiles say Net Buy
  or Net Sell.
- **Contrast**: the widgets follow the theme of the app. High Contrast is the theme for accessible
  colours. All text in High Contrast and Dark has a contrast of at least 4.5:1.
  An app that sends its own colours has to check their contrast itself.
- **Large fonts (Android)**: text follows the font size of the phone. When less fits, the widget shows fewer
  rows instead of cutting them off.
- **Tapping (Android)**: refresh, tabs and Gainers/Losers or High/Low are at least 48dp high.

## Where it was tested

| Environment | Status |
| ----------- | ------ |
| Android 16 emulator: Light, Dark and High Contrast, large font sizes, small widgets | Tested |
| Android: the texts that a screen reader gets | Checked in the emulator, not yet with TalkBack itself |
| Android: Switch Access, Voice Access, and phones of different makers | Not tested yet |
| iOS: VoiceOver labels and larger buttons | Written, not tested yet |

## Known limitations

- In the Light theme, the names of the tabs that are not selected have a contrast of 4.1:1. High Contrast
  and Dark do not have this problem.
- The arrows next to the tabs are 48dp high but only 28dp wide.
- Long names are shortened on the screen. Screen readers get the full name.
- After a change of the font size on Android, tab names can be cut off until the next update of the widget.
- On iOS the text does not follow the text size of the phone yet.
- Names from the API follow the language of the app. The fixed texts and the sentences for screen readers
  are in English.

## Report a barrier

[Open a bug report](https://github.com/appetite-dev/capacitor-custom-widget-plugin/issues/new?template=bug_report.yml)
and choose "Accessibility", or write to [support@stockedge.com](mailto:support@stockedge.com) with
"Accessibility" in the subject. It helps to know:

- What you wanted to do and what stopped you
- Your phone, its system version and the theme of the app
- The assistive technology or setting you use, such as TalkBack, VoiceOver or a large font size

Issues are public, so please leave out personal and account details.

## For contributors

Check visible changes in all three themes, with a small widget and a large font size. Give every new button
and row a text for screen readers, and never show something with colour alone.
