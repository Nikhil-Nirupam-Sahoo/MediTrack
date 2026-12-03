# MediTrack

MediTrack is a local-first Android medicine reminder app. It keeps your medicine stock,
daily dose schedule, reminders and adherence history on the device — no account server,
no internet permission, no analytics.

## Download

Get the latest signed APK from the [GitHub Releases page](https://github.com/Nikhil-Nirupam-Sahoo/MediTrack/releases/latest).
Download `MediTrack-v1.1.0.apk` to your phone, open it, and allow installation from unknown
sources when Android asks. If you previously installed a debug build, uninstall it first —
release and debug builds use different signing keys. Version history and release notes are
in [CHANGELOG.md](CHANGELOG.md).

## Features

- **Account:** register / sign in with a locally stored PBKDF2-hashed password and a
  remembered session.
- **Medicines:** name, strength, total/remaining stock, low-stock threshold and notes.
  Remaining stock fills in automatically when a new medicine is added and decreases when
  a dose is marked as taken.
- **Schedules:** one or more daily times per medicine, any combination of weekdays, and
  units taken per dose. New schedules default to all seven days.
- **Today:** next dose card, taken / pending / skipped counters, today’s dose list with
  inline **Taken** and **Skip** actions.
- **Reminders:** exact `AlarmManager` alarms (with an inexact fallback when the exact-alarm
  permission is unavailable), high-priority notification with **Taken**, **Skip** and
  **Snooze** actions, plus an optional full-screen reminder when the device is locked.
  Snooze re-alerts after 10 minutes.
- **History:** 30-day adherence percentage, taken/skipped/missed totals, day streak,
  7-day chart and a filterable dose log. Open it from **Home → History** or
  **Profile → History**.
- **Stock alerts:** immediate notification when stock reaches the threshold, plus a daily
  WorkManager stock check.
- **Appearance:** light, dark or system theme from **Profile → Appearance**; the choice is
  remembered and applies to every screen, including the reminder.
- **Pharmacy:** a local demo catalogue with category filters, search-as-you-type medicine
  suggestions, a cart and order history saved on the device. No payment or network call.
- **Help & consult:** emergency dialling, a pharmacist email action and common medicine
  questions from **Profile → Help & consult** or the Pharmacy header.
- **Boot/time-change safety:** alarms are rescheduled after reboot, time or timezone
  changes, and app updates.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | XML views, Material Components 1.12, ViewBinding |
| Data | Room 2.6.1 (KSP), SharedPreferences session |
| Background | `AlarmManager`, `WorkManager` 2.9.1 |
| Auth | PBKDF2-HMAC-SHA256 with per-user random salt |
| SDK | minSdk 26, compile/targetSdk 35 |

## Build

The project uses the Gradle 8.9 wrapper and requires JDK 17 and Android SDK platform 35.

```bash
cd MediTrack
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew assembleDebug
```

The debug APK is written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install and launch it with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p com.meditrack.app -c android.intent.category.LAUNCHER 1
```

### Building a signed release

Release builds are signed with a locally generated JKS keystore. The keystore and its
passwords are deliberately kept out of Git; add these keys to `local.properties` on the
machine that builds releases:

```properties
release.keystore=keystore/meditrack-release.jks
release.storePassword=<store password>
release.keyAlias=meditrack
release.keyPassword=<key password>
```

Then run:

```bash
./gradlew assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`. Keep the
keystore file and passwords safe — every future update must be signed with the same key.
Without the keys, the build still succeeds but produces an unsigned APK.

## First run

1. Create an account on the **Create account** screen.
2. Add a medicine from **Medicines → Add medicine**.
3. Add a schedule from **Schedule → Add schedule**, pick the medicine and reminder time.
4. Allow notifications when prompted. On Android 12+ also allow **exact alarms** from the
   banner on Home or from **Profile → Exact alarms** so reminders arrive on time.
5. For the lock-screen reminder style, allow full-screen notifications in system settings
   on Android 14+.

## Data model

- `users` — local accounts with hashed passwords.
- `medicines` — stock and low-stock threshold per user.
- `schedules` — weekday bitmask, minutes after midnight, dose quantity.
- `dose_logs` — one row per schedule per day (`PENDING`, `TAKEN`, `SKIPPED`).

Deleting a medicine or schedule cascades to its schedules/logs. Signing out cancels alarms
and notifications but keeps local data for the next sign-in. Demo pharmacy orders are kept
in a separate local preference file.

## Project layout

```
app/src/main/java/com/meditrack/app/
  data/            Room entities, DAOs, repository, session, password hashing
  notifications/   notification helper, alarm scheduler, receivers, stock worker
  ui/              auth, home, medicines, schedule, shop, help, history, profile, reminder screens
  util/            date/time helpers, theme preference
app/src/main/res/
  layout/          screen and list item layouts
  drawable/        icons and backgrounds
  values/          colors, themes, strings
```
