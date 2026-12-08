# Lemon — Digital Focus & Social Media Blocker (Android)

[![Android CI](https://img.shields.io/badge/Platform-Android_10.0%2B_%28API_29%2B%29-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin_2.0-blue.svg)](https://kotlinlang.org)
[![UI Framework](https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-purple.svg)](https://developer.android.com/jetpack/compose)
[![Database](https://img.shields.io/badge/Persistence-Room_ORM-orange.svg)](https://developer.android.com/training/data-storage/room)

**Lemon** is an autonomous, local-first Android digital wellbeing and habit-reformation utility designed to suppress compulsive social media usage across **Instagram**, **Snapchat**, and **YouTube** through a non-negotiable shared 30-minute aggregate daily budget and pre-launch behavioral friction interventions.

---

## 🌟 Key Features

### ⏱️ Shared 30-Minute Aggregate Daily Budget
Draws down from a unified 1,800-second pool consumed collectively across Instagram (`com.instagram.android`), Snapchat (`com.snapchat.android`), and YouTube (`com.google.android.youtube`). Quota exhausted in one app drains the allowance for all monitored apps.

### ⏸️ Pre-Launch Pause Gate (Behavioral Friction)
Mandatory 10-second modal friction barrier inserted directly preceding target app execution to disrupt automatic micro-habits. Requires the user to reflect and select an intention chip:
- *"Reply to a message"*
- *"Search specific tutorial/info"*
- *"Quick check"*
- *"Just scrolling"*

Includes a **"Cancel / Close App"** action that routes back to the home screen without deducting daily budget seconds.

### ❄️ Calm Dark Freeze Overlay
When quota is exhausted or Wind-Down is active, displays a pure black screen (`FreezeOverlayActivity`) with 🍋 emoji, time remaining until unlock, and a configurable "Take a breath..." hold button (10–120 seconds) before enabling "Return to Home Screen".

### 🚫 Granular Sub-Feature Feed Blocking
Low-latency layout node tree inspector parsed via Android's `AccessibilityService` APIs. Automatically identifies restricted short-form algorithmic feed view containers:
- **YouTube**: Shorts player hosts (`shorts_container`, `reel_recycler_view`)
- **Instagram**: Reels viewer hosts (`reels_viewer_container`, `clips_video_container`)
- **Snapchat**: Spotlight and Stories carousels

Dismisses algorithmic feeds by executing a system `GLOBAL_ACTION_BACK` within **200 milliseconds** while preserving direct messages and long-form content.

### 🛡️ 15-Minute Cooling-Off Delay (Anti-Bypass Protection)
Any user request to raise the 30-minute daily budget cap or deactivate rules invokes an irreversible 15-minute countdown period before changes take effect. Intercepts system settings (`com.android.settings`) if the user attempts to disable accessibility permissions during an active cooling-off state.

### 🌙 Scheduled Wind-Down Mode
Enforces an immutable overnight lockdown between **22:30 and 07:00** device local time, during which access to target applications is blocked entirely regardless of remaining daily quota balance.

### 📊 On-Device Behavioral Telemetry Dashboard
Rendered via Jetpack Compose Material 3:
- **Rolling 7-day usage density bar chart** tracking daily usage trends.
- **Categorized launch motivation matrix** exposing habitual trigger patterns (% "Just scrolling").
- **Real-time remaining pool indicator**.

### 🔒 100% Local & Privacy Preserving
Operates completely on-device with sandboxed local storage (Room ORM). **Zero network tracking SDKs, zero external analytics, and zero keystroke logging.**

---

## 🛠️ Architecture & Tech Stack

```
com.example.lemon/
├── data/
│   ├── local/
│   │   ├── dao/          # Room DAOs (DailyUsageDao, AppConfigDao, SessionLogDao)
│   │   ├── entity/       # Room Entities (DailyUsageEntity, AppConfigEntity, SessionLogEntity)
│   │   └── AppDatabase   # Room Database Singleton
│   └── repository/       # FocusRepository (Unified Flow State Management)
├── service/
│   ├── FocusAccessibilityService  # Real-time A11y package monitor & view-tree inspector
│   ├── FocusMonitoringService     # Foreground service with 1 Hz ticker & ongoing notification
│   ├── ActiveSessionManager       # Active friction state validator
│   └── SubFeatureDetector         # YouTube Shorts, Reels & Spotlight layout matcher
├── ui/
│   ├── MainActivity               # Main Compose Scaffold & Navigation host
│   ├── PauseGateActivity          # Pre-launch intervention screen
│   ├── FreezeOverlayActivity      # Calm black screen quota & wind-down freeze overlay
│   ├── dashboard/                 # DashboardScreen (Budget ring & app metrics)
│   ├── analytics/                 # AnalyticsScreen (7-day bar chart & intention breakdown)
│   ├── settings/                  # SettingsScreen (Limit slider & cooling-off indicator)
│   └── permissions/               # PermissionsScreen (Entitlements setup)
├── receiver/                      # BootReceiver (System boot persistence)
└── worker/                        # MidnightResetWorker (WorkManager 00:00:00 reset)
```

- **Min SDK**: API Level 29 (Android 10.0)
- **Target SDK**: API Level 35 (Android 15)
- **Language**: Kotlin 2.0
- **UI Framework**: Jetpack Compose Material 3
- **Database**: Room ORM 2.6
- **Asynchronous**: Kotlin Coroutines & Reactive Flow
- **Background Work**: WorkManager & Foreground Services

---

## 🔐 System Entitlements Required

To function deterministically as a behavioral firewall, the application requires the following Android permissions:

1. **Accessibility Service** (`android.permission.BIND_ACCESSIBILITY_SERVICE`): Low-latency package filtering and view-tree node inspection.
2. **Usage Statistics Access** (`android.permission.PACKAGE_USAGE_STATS`): Verified active foreground package accounting.
3. **Overlay Permission** (`android.permission.SYSTEM_ALERT_WINDOW`): Full-screen Pause Gate and Freeze Overlay presentation.
4. **Ignore Battery Optimizations** (`android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`): Prevents OEM battery saver termination.
5. **Post Notifications** (`android.permission.POST_NOTIFICATIONS`): Ongoing foreground status display.

---

## ⚡ Building & Running

### Prerequisites
- Android Studio Ladybug (2024.2.1+) or newer
- JDK 17
- Android SDK 35

### Clone & Build
```powershell
# Clone the repository
git clone https://github.com/Satyam180606/Lemon.git
cd Lemon

# Build the debug APK
.\gradlew.bat app:assembleDebug

# Run unit tests
.\gradlew.bat test
```

The compiled APK will be output to `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 License
Licensed under the [MIT License](LICENSE).
