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


## Muse tab monitoring (v0.2.0)

The app monitors the Chrome tab containing **muse.ai**:

- The Accessibility Service watches Chrome (including Beta/Dev/Canary),
  reads the address bar, and snapshots the visible text of the muse.ai tab.
- New text is diffed against the previous snapshot. When text changes and
  then stays quiet for 3 seconds, Muse is treated as having finished a
  reply: the event is logged in the app, a notification is posted
  ("Muse finished a reply", tap opens Chrome), and optionally the page is
  scrolled down automatically.
- Toggles in the app: monitor on/off, notify on finished, auto-scroll on
  finished. The monitor card shows status, tab URL, last change/finish
  times, and the latest new text.
- The monitor never types or sends anything to Muse; it only reads the
  visible tab and optionally scrolls.

**Android limit:** an accessibility service can only read the active
window, so Chrome monitoring works while Chrome is in the foreground.
When Chrome leaves the foreground the status shows that honestly instead
of guessing. For monitoring that keeps working while you stay in this
app, use **"Monitor muse.ai in this app (WebView)"**: it loads muse.ai
in the built-in WebView and applies the same change + quiet detection.

### Try it

1. Enable the service: Settings > Accessibility > Installed apps >
   Browser Controller, and allow notifications when asked.
2. In the app, keep "Monitor Chrome muse.ai tab" and
   "Notify when Muse finishes" on.
3. Tap **Open muse.ai in Chrome**, send Muse a message, and watch the
   status change to "Watching muse.ai". When the reply settles, you get
   the notification.

## Project structure

```
app/src/main/java/pl/joaosilva/browsercontroller/
  MainActivity.kt                  App entry point
  ui/BrowserControllerApp.kt       Compose UI: URL bar, WebView, controls, log
  ui/theme/Theme.kt                Material 3 theme
  web/BrowserController.kt         WebView control via JavaScript injection
  web/AutomationScript.kt          Script steps (Navigate/Scroll/Click/Wait) + runner
  accessibility/BrowserAccessibilityService.kt
                                   Scroll/click in other browsers + Muse tab monitoring
  accessibility/MuseTabMonitor.kt  Chrome/muse.ai detection, text snapshots and diffs
  monitor/MonitorNotifier.kt       "Muse finished a reply" notification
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
