# Changelog

All notable changes to MediTrack are documented in this file. Dates use `YYYY-MM-DD`.
Release notes on GitHub mirror the entries below.

## [1.1.0] - 2026-12-03

### Added

- **Light / dark / system theme** — choose from **Profile → Appearance**. The preference is
  saved locally and applied to every screen, including the full-screen dose reminder.
- **Pharmacy (Shop) tab** — a local demo medicine catalogue with category filters,
  search-as-you-type suggestions, a cart with quantity controls, and order history stored
  on the device. No payment, account server, or internet permission.
- **Medicine autosuggestions** — the name field on Add/Edit Medicine suggests entries from
  the catalogue while you type.
- **Help & consult** — a new screen with common medicine questions, a medical-emergency dial
  action (`112`) and a pharmacist email action. Open it from **Profile → Help & consult** or
  from the Pharmacy header.
- **Direct History access** — History is now reachable from **Home** and **Profile**, while
  the bottom navigation keeps five tabs: Home, Medicines, Schedule, Shop and Profile.
- **Release distribution** — signed release APK attached to the GitHub Releases page, with
  this changelog and version tags for every release.

### Changed

- Themed the whole app with `Theme.Material3.DayNight` and resource qualifiers
  (`values-night`), including status/navigation bars, dialogs, cards, chips and buttons.
- Selected tab is restored after the activity recreation caused by a theme change.
- README expanded with download instructions and release links.

### Fixed

- Dark-mode contrast on extended FABs and the emergency call button: hard-coded white
  foregrounds were replaced with theme-aware `on_primary` / `on_danger` colours.
- Medicine-name field no longer overlaps its placeholder on Add Medicine.

## [1.0.0] - 2026-12-02

### Added

- Local account registration and sign-in with PBKDF2-hashed passwords and a remembered
  session.
- Medicine list with name, strength, total and remaining stock, low-stock threshold and
  notes; stock is filled in automatically and decreases when a dose is taken.
- Daily schedules with multiple times per medicine, selectable weekdays and units per dose.
- Home dashboard with next dose, taken/pending/skipped counters and inline dose actions.
- Exact `AlarmManager` reminders with high-priority notifications and Taken / Skip /
  Snooze actions, plus an optional full-screen reminder on locked devices.
- Low-stock notifications and a daily stock check; alarms rescheduled after reboot,
  time-zone or time changes and app updates.
- History screen with 30-day adherence percentage, taken/skipped/missed totals, day streak,
  7-day chart and a filterable dose log.
- Hand-drawn vector logo used for the launcher icon and authentication headers.
- Local-only storage (Room), no network permission, no analytics.

### Fixed

- Removed a recursive focus listener that caused a stack overflow and ANRs while editing
  text fields.
- Add Medicine field labels no longer overlap their translucent example text.

[1.1.0]: https://github.com/Nikhil-Nirupam-Sahoo/MediTrack/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Nikhil-Nirupam-Sahoo/MediTrack/releases/tag/v1.0.0
