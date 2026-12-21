# Browser Controller (Android)

An Android app skeleton that controls a web browser: it scrolls pages and
clicks links/buttons automatically.

Two control modes are built into the skeleton:

1. **In-app WebView mode** (works immediately, no special permission)
   The app loads a page in its own WebView and controls it with JavaScript:
   scroll down/up/to bottom, click by visible text, click by CSS selector,
   tap at coordinates, auto-scroll loop, and multi-step automation scripts.

2. **External browser mode** (Accessibility Service)
   Controls other browsers (Chrome etc.) with swipe gestures and node clicks.
   The user must enable it manually in
   Settings > Accessibility > Installed apps > Browser Controller.
   Nothing runs on its own: actions happen only when triggered from the app.

## Open in Android Studio

1. Clone this repo (or download the ZIP and unzip it).
2. In Android Studio: **File > Open** and pick this folder.
3. Wait for Gradle sync (the Gradle wrapper is included).
4. Run on a device/emulator with **Run > Run 'app'** (min Android 8.0 / API 26).

## Try it

- The app opens `https://example.com`. Tap **Scroll down**, then
  **Click** with text `More information` to follow the link.
- Turn on **Auto-scroll** to scroll every 2 seconds.
- Tap **Run demo script** for a scroll down/down/up sequence.
- For external mode: tap **Accessibility settings**, enable
  "Browser Controller", open Chrome, come back and tap
  **Scroll other browser**.

## Project structure

```
app/src/main/java/pl/joaosilva/browsercontroller/
  MainActivity.kt                  App entry point
  ui/BrowserControllerApp.kt       Compose UI: URL bar, WebView, controls, log
  ui/theme/Theme.kt                Material 3 theme
  web/BrowserController.kt         WebView control via JavaScript injection
  web/AutomationScript.kt          Script steps (Navigate/Scroll/Click/Wait) + runner
  accessibility/BrowserAccessibilityService.kt
                                   Scroll/click in other browsers (gestures + nodes)
app/src/main/res/xml/accessibility_service_config.xml
```

## Roadmap ideas

- [ ] Floating overlay control panel over other browsers
- [ ] Script editor UI (build/save/load step lists, JSON import/export)
- [ ] Record mode: capture taps/scrolls and replay them
- [ ] Scheduled runs (WorkManager) and repeat loops with stop conditions
- [ ] "Wait for text/element" steps and page assertions
- [ ] Fill forms / type text steps

## Notes

- Automate only sites and accounts you have the right to automate, and
  respect each site's terms of use.
- Tech: Kotlin, Jetpack Compose, Material 3, AndroidX WebKit.
  Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compileSdk 35.
