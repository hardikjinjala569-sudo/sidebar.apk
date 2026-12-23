# sidebar.apk · EdgePanel

An Android app that puts four phone features in one place: a **screen-edge sidebar**, **split screen**,
a **floating window**, and an **app lock**. The interface is in English and Gujarati, switchable from the
home screen.

Built with Kotlin, classic Android views and ViewBinding. No third-party libraries beyond AndroidX and
Material Components.

## Features

| Feature | What it does | Permission it needs |
| --- | --- | --- |
| **Sidebar** | A thin handle on the left or right screen edge. Tap it and your chosen apps slide out in a panel over the current app. Drag the handle up or down to move it. | Display over other apps |
| **Split screen** | Pick two apps, then open them side by side. | Display over other apps (for the guided mode) + accessibility service for opening Recents |
| **Floating window** | A draggable bubble that opens a small, resizable panel of app shortcuts on top of any app. Size is set in settings; the corner handle resizes it on screen. | Display over other apps |
| **App lock** | Set a 4-6 digit PIN, tick the apps to protect, and a full-screen PIN gate appears whenever one of them comes to the front. | Accessibility service **or** usage access; the PIN screen itself needs display over other apps |

## How each feature is implemented

* **Sidebar** - `services/SidebarService.kt` is a foreground service that adds two `TYPE_APPLICATION_OVERLAY`
  windows through `WindowManager`: the handle and the panel. Touch handling on the handle separates a drag
  (moves the window) from a tap (opens or closes the panel).
* **Floating window** - `services/FloatingService.kt`, same overlay approach: a circular bubble plus a panel
  window whose header drags the window and whose corner handle resizes it.
* **App lock** - two watchers, both optional:
  * `services/EdgeAccessibilityService.kt` reacts to `TYPE_WINDOW_STATE_CHANGED` and opens `LockActivity`
    for a locked package.
  * `services/AppWatchService.kt` is the fallback for people who do not want accessibility: it polls
    `UsageStatsManager` every 800 ms for the foreground package and locks it.
  Unlocks are remembered per app for five minutes (`UnlockState.kt`), and "Lock everything now" clears them.
  The PIN is stored as a salted SHA-256 hash in `SharedPreferences` (`Prefs.kt`).
* **Split screen** - `SplitLauncher.kt` tries a real side-by-side launch with `ActivityOptions.setLaunchBounds`
  plus `FLAG_ACTIVITY_LAUNCH_ADJACENT` on phones that report `FEATURE_FREEFORM_WINDOW_MANAGEMENT`
  (Samsung DeX, tablets, some Pixel builds). Everywhere else no app can place two windows itself, so it opens
  the first app, opens Recents through the accessibility service and shows the two remaining taps.

## Building

Open the folder in Android Studio (Ladybug or newer) and press Run, or from a terminal with a JDK 17 installed:

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

* `compileSdk` 34, `minSdk` 26 (Android 8.0), `targetSdk` 34
* AGP 8.5.2, Gradle 8.7, Kotlin 1.9.24

The Gradle wrapper jar is included, so no local Gradle install is needed. If `./gradlew` complains about the
wrapper on your machine, run `gradle wrapper --gradle-version 8.7` once.

## First run checklist

1. Open the app, allow notifications (Android 13+).
2. **Sidebar** → switch on → allow "display over other apps" → tick the apps you want.
3. **Floating window** → switch on → tick apps, set a size.
4. **App lock** → set a PIN → tick apps → enable the accessibility service (or usage access).
5. **Split screen** → choose two apps → Start split screen.

The accessibility service is only used to see which app is in the foreground and to open Recents. It does not
read screen content (`canRetrieveWindowContent="false"`).

## Known limits

* Android does not let a normal app put two *other* apps side by side unless the phone supports free-form
  windows. On most phones the split screen flow therefore ends with two taps from you.
* `QUERY_ALL_PACKAGES` is declared so the app can list every launchable app. Google Play restricts that
  permission; for a Play release you would need a declared use case or to switch to the
  `ACTION_MAIN`/`CATEGORY_LAUNCHER` query with `<queries>` instead.
* Accessibility-based app lock can be bypassed by a determined user (for example by force-stopping the app).
  It is a convenience lock, not a security boundary like a work profile.
* Usage-access polling costs a little battery; prefer the accessibility watcher where possible.
* Not compiled or run in the environment where it was generated (no Android SDK there), so treat the first
  build in Android Studio as the first real check.

## Project layout

```
app/src/main/java/com/hardik/edgepanel/
  MainActivity.kt              home screen, one card per feature, language switch
  SidebarSettingsActivity.kt   sidebar apps, edge, on/off
  FloatingSettingsActivity.kt  floating apps, size, on/off
  AppLockActivity.kt           PIN, locked apps, permission status
  LockActivity.kt              the PIN gate
  SplitActivity.kt             two app pickers + start
  SplitLauncher.kt             free-form attempt, then guided flow
  Prefs.kt                     all settings, salted PIN hash
  UnlockState.kt               five-minute unlock memory
  InstalledApps.kt             launcher app list, icons, launching
  PermissionHelper.kt          overlay / accessibility / usage-access checks
  Notifications.kt             foreground-service notification
  services/                    sidebar, floating window, accessibility watcher, usage watcher
  ui/                          list adapters and the app picker dialog
app/src/main/res/
  layout/  values/  values-gu/  xml/accessibility_service_config.xml  drawable/
```
