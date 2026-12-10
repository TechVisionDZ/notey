<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="112" alt="Notey app icon" />

# Notey 2.0

**A quiet place for your notes — offline, local, and entirely yours.**

Notey is an offline-first note-taking app for Android. Every note, folder, tag,
image and reminder lives in private app storage on your device. There is no
account, no server and no sync — the app does not even request the internet
permission.

<br />

![Version](https://img.shields.io/badge/version-2.0.0-F0921F?style=flat-square)
![Min SDK](https://img.shields.io/badge/Android-16%2B%20%2F%20API%2036-22C55E?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/offline--first-yes-F0921F?style=flat-square)
![No Internet Permission](https://img.shields.io/badge/internet%20permission-not%20requested-E2491C?style=flat-square)

[![Android CI](https://github.com/TechVisionDZ/notey/actions/workflows/android.yml/badge.svg)](https://github.com/TechVisionDZ/notey/actions/workflows/android.yml)
[![Latest Release](https://img.shields.io/github/v/release/TechVisionDZ/notey?style=flat-square&label=release&color=F0921F)](https://github.com/TechVisionDZ/notey/releases/latest)

[Download](#installation) · [What's new](#whats-new-in-notey-20) · [Features](#features) · [Privacy](#privacy--security) · [Backup](#backup--restore) · [Development](#development)

</div>

---

## What's new in Notey 2.0

Notey 2.0 is a complete redesign, not a repaint. The app now carries one
identity — **Sunlit Paper** — built around the new official logo: a sunrise
gradient tile in amber and coral, holding a cream page and a white **N**.

- **New design language.** Layered paper surfaces, frosted glass panels,
  soft sunrise light in the background, and continuous rounded corners.
- **New colour system.** Amber, coral and cream in light mode; warm graphite
  lit by a low amber lamp in dark mode. Both themes were designed together.
- **New typography.** One calm geometric sans with a tight, confident title
  scale, tuned for English, Arabic, French and Russian.
- **New navigation surfaces.** A large-title home header, a rebuilt drawer,
  rebuilt sheets, dialogs and empty states.
- **New app icon, splash screen and notification mark**, all drawn from the
  official logo.
- **Everything that worked still works.** Notes, folders, tags, attachments,
  reminders, search, calendar, dashboard and backup are unchanged in
  behaviour, and the existing database upgrades in place.

---

## About Notey

Most note apps are built around an account and a cloud. Notey is built around a
file on your phone.

The design goal is unglamorous and deliberate: notes should open instantly,
survive without a connection, and never leave the device unless you explicitly
export them. There is no sign-in screen, no telemetry, and no background sync
engine, because none of those things are needed to write something down.

What you get instead is a full local note system: folders and tags for
structure, rich text and attachments for content, reminders that fire from the
device's own scheduler, a calendar and a dashboard for looking back, and a
single ZIP export you can keep wherever you trust.

Notey is developed by **Tech Vision DZ**.

---

## Features

### Notes and editing

| Feature | Details |
|---|---|
| **Rich text** | Bold, italic and underline, bullet lists, numbered lists and checklists, stored as a small Markdown subset inside the note body. Existing plain-text notes remain valid. |
| **Checklists** | Tap a checkbox to toggle it; pressing Enter continues the list automatically. |
| **Attachments** | Add images through the system photo picker and PDFs through the system file picker. Files are copied into private app storage. |
| **Inline images** | Embed attached images directly in the note body, with a full-screen viewer and safe handling of deleted attachments. |
| **Folders and tags** | File a note into one folder and apply any number of tags. |
| **Pin and favorite** | Keep important notes at the top of a list or one tap away in Favorites. |
| **Explicit save** | The editor saves on demand and warns before discarding unsaved changes. |

### Organization

- **Folders** — create, rename and delete. Deleting a folder keeps its notes and
  leaves them unfiled.
- **Tags** — create, rename and delete. Deleting a tag detaches it from every
  note without touching the notes themselves.
- **Archive** — move notes out of the active list without deleting them.
- **Trash** — deleted notes are soft-deleted first. Restore them, delete one
  permanently, or empty the trash in a single action.

### Finding things

- **Search** across titles, content, folder names and tag names, split into terms
  where every term must match. Search is substring based, so `shop` finds
  `Shopping`.
- **Markdown-aware** — you never have to type `**` to find bold text.
- **Arabic-aware normalization** — alef and hamza variants, alef maqsura, teh
  marbuta and tatweel are folded, so results match the way people actually type.
- **Filters** — All, Favorites, Archived and Trash, plus folder, tag, creation
  date and modification date filters.
- **Eight sort orders** — recently modified, oldest modified, recently created,
  oldest created, title A–Z, title Z–A, pinned first and reminders first.

### Reminders

- Attach a reminder date and time to any note.
- Reminders are scheduled with **WorkManager** and delivered as a local
  notification; tapping one opens the note directly.
- Past times are rejected, and a reminder is still stored if notification
  permission is denied.
- Deleting or archiving a note cancels its reminder.

### Calendar and dashboard

- **Calendar** — a month grid marking days with note activity and scheduled
  reminders, with a day detail panel, today shortcut and month navigation.
- **Dashboard** — active notes, notes created today and this week, favorites,
  archived count, reminders, overdue reminders, an upcoming reminder list and a
  seven-day creation rhythm.

### Backup

- Export a **single ZIP** containing every note, folder, tag, relationship and
  attachment, through the system file picker.
- Restore with a **merge** or a **replace** strategy.
- Reminders in the backup are rescheduled for notes restored with a future
  reminder time.

### Appearance and language

- **Theme** — follow the system, or force light or dark mode.
- **Language** — English, Arabic, French and Russian, selectable inside the app
  independently of the system language, with right-to-left layout support.

---

## Design

The Notey 2.0 identity is called **Sunlit Paper**.

| Element | Direction |
|---|---|
| Logo | Sunrise tile (gold to coral) with a cream folded page and a white N |
| Light theme | Warm paper, apricot glass, ink text |
| Dark theme | Warm graphite, deep ember glass, amber light |
| Type | One geometric sans; heavy tight titles, open reading text |
| Shape | Continuous rounded corners, squircle icon badges |
| Motion | Short, soft slides that follow the reading direction, including RTL |

## Screenshots

No screenshots are committed to this repository yet. This section will be updated
with real device captures; until then it references no image files.

<!--
  To populate this section, place real screenshots in a folder such as
  docs/screenshots/ and replace the block below. Keep file names descriptive.

  <p align="center">
    <img src="docs/screenshots/home.png" width="200" alt="Note list" />
    <img src="docs/screenshots/editor.png" width="200" alt="Rich text editor" />
    <img src="docs/screenshots/calendar.png" width="200" alt="Calendar" />
    <img src="docs/screenshots/dashboard.png" width="200" alt="Dashboard" />
  </p>
-->

---

## Privacy & Security

Notey's privacy model is structural rather than promissory: the capability to
send data off the device is not present in the app.

### No network capability

The built release APK does **not** declare `android.permission.INTERNET`. Without
it, the app cannot open a socket, upload a note, or phone home — regardless of
what any dependency might attempt. There are no analytics SDKs, no crash
reporting service, no advertising identifiers and no Google Play Services
dependency.

### Permissions actually declared

| Permission | Origin | Why |
|---|---|---|
| `POST_NOTIFICATIONS` | App manifest | Show the reminders you schedule |
| `WAKE_LOCK` | WorkManager | Keep the device awake while a scheduled job runs |
| `RECEIVE_BOOT_COMPLETED` | WorkManager | Re-register scheduled reminder work after a reboot |
| `FOREGROUND_SERVICE` | WorkManager | Support long-running work |
| `ACCESS_NETWORK_STATE` | WorkManager | Read connectivity state; grants no ability to transmit data |

Notey requests **no** camera, microphone, location, contacts or broad storage
permission. Images and PDFs are selected through the system picker, so you pick
exactly which files Notey receives.

### Where your data lives

All paths are inside the app's private sandbox and are inaccessible to other apps
without root:

| Data | Location |
|---|---|
| Notes, folders, tags, attachments metadata | Room database under the app's `databases/` directory |
| Attachments (images, PDFs) | `files/attachments/` |
| Theme and language preferences | `shared_prefs/notey_settings.xml` |

Attachments are shared with other apps only when you open one, through a
non-exported `FileProvider` scoped to the `attachments/` directory.

### Device backup is disabled

The manifest sets `android:allowBackup="false"` and `data_extraction_rules.xml`
excludes every domain from both cloud backup and device-to-device transfer. That
means Android will not silently copy your notes to Google Drive or to a new
phone. It also means **exporting a backup is your responsibility** — see below.

### Honest limitations

- Notey cannot protect data on a compromised device, a rooted phone, or against
  someone who can unlock your screen. It does not add its own encryption layer.
- Backup ZIP files are **not encrypted**. They are only as safe as the location
  you save them to.
- Individual note titles may appear in notification text and in the app switcher
  preview, as with any Android app.
- "No internet permission" means Notey itself cannot transmit data; it is not a
  claim about every other app on your device.

---

## Supported Languages

The interface is fully translated — each locale ships a complete string set
(342 strings, matching the English base).

| Language | Code | Direction |
|---|---|---|
| English | `en` | Left-to-right (default) |
| Arabic | `ar` | Right-to-left |
| French | `fr` | Left-to-right |
| Russian | `ru` | Left-to-right |

The language can be changed in **Settings → Language** and applies immediately,
including layout direction. Dates and times are formatted with the selected
locale.

---

## System Requirements

| Requirement | Value |
|---|---|
| Minimum Android version | **Android 16** (API 36) |
| Target SDK | 37 |
| Compile SDK | 37 |
| Google Play Services | Not required |
| Network | Not required at any point |
| Free storage | About 13 MB download, plus the size of your attachments |

Notey installs and runs fully on de-Googled and AOSP-based devices.

---

## Installation

Notey is distributed as a signed APK through GitHub Releases.

1. Open the [latest release](https://github.com/TechVisionDZ/notey/releases/latest).
2. Download the APK asset (for example `Notey-v2.0.0-release.apk`).
3. Open the file on your device and allow installation from that source when
   Android prompts you.
4. Launch Notey.

> **Updating:** install the new APK over the existing app. Do not uninstall
> first — uninstalling removes the app's private storage and therefore your notes
> and attachments.

The release APK is signed with the project's release key, so upgrades install
cleanly over previous versions.

---

## Backup & Restore

Because Android's own backup is disabled, the in-app export is the only way to
move or safeguard your library.

### What a backup contains

A single ZIP file:

```
manifest.json     version, app version, timestamp, item counts
data.json         notes, folders, tags, note/tag links, attachment metadata
attachments/      the actual image and PDF files
```

Attachment files are included only if the underlying file still exists on disk.

### Exporting

1. Open the navigation drawer and choose **Backup & Restore**.
2. Tap **Create backup file**.
3. Pick a destination with the system file picker and confirm.

Notey writes the ZIP wherever you choose. It does not keep a copy and does not
upload anything.

### Restoring

1. Tap **Choose a backup file** and select a previously exported ZIP.
2. Choose a strategy:

| Strategy | Behaviour |
|---|---|
| **Merge** | Adds the backup's notes, folders and tags to your library. Folders and tags matching an existing name are reused instead of duplicated. Nothing is deleted first, though an item with the same identifier as an existing one is overwritten. |
| **Replace** | Permanently deletes your current notes, folders, tags, attachments and their scheduled reminders first, then imports the backup. |

Restored notes with a reminder time still in the future are rescheduled
automatically.

### Precautions

- **Replace is destructive.** It wipes the current library before importing. If
  the restore then fails, the previous data is already gone. Export a fresh
  backup before using it.
- **Backups are unencrypted ZIP archives.** Store them somewhere you trust, or
  encrypt them yourself before moving them off-device.
- Backups are versioned. A backup written in a newer format (`manifest.json`
  version above 2) is rejected rather than partially imported.
- A backup file is not a substitute for a device backup: only what the export
  captured is included. Attachments missing from disk at export time are absent
  from the archive.
- Restoring large libraries with many attachments takes a moment; the import runs
  in a single database transaction.

---

## Technology Stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose with Material 3 |
| Design system | Compose BOM 2026.02.01, Material Icons Extended |
| Architecture | Layered: `domain` (models, repositories, use cases) → `data` (Room, repositories) → `feature` (Compose screens + ViewModels) |
| Persistence | Room 2.8.5 (schema version 4) with KSP |
| Background work | WorkManager 2.12.0 |
| Preferences | SharedPreferences KTX |
| Async | Kotlin Coroutines and Flow |
| Navigation | Single-activity Compose state machine with animated transitions |
| Serialization | `org.json` for the backup manifest and payload |
| Build | Gradle 9.9.0, Android Gradle Plugin 9.5.3 |
| Testing | JUnit 4, Robolectric 4.17, `kotlinx-coroutines-test`, Room testing |
| CI | GitHub Actions — lint, unit tests, debug build, signed release |

No cloud SDKs, HTTP clients or analytics libraries are included.

---

## Development

### Prerequisites

| Tool | Version |
|---|---|
| JDK | **17** (required by the build and used in CI) |
| Android SDK | Platform **37**, plus SDK Build-Tools |
| Gradle | Not installed separately — use the wrapper |
| `ANDROID_HOME` / `local.properties` | Pointing at your SDK |

### Clone and build

```bash
git clone https://github.com/TechVisionDZ/notey.git
cd notey
```

Open the project in Android Studio, or build from the command line.

**Windows**

```powershell
.\gradlew.bat assembleDebug
```

**macOS / Linux**

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Useful tasks

```bash
./gradlew lint                 # Android Lint
./gradlew testDebugUnitTest    # JVM unit tests (Robolectric)
./gradlew assembleDebug        # Debug APK
./gradlew assembleRelease      # Signed release APK (requires signing config)
```

`lint` and `testDebugUnitTest` are the tasks CI runs on every branch and pull
request. The unit suite covers the Room DAOs and migrations, repositories,
backup and restore, rich-text parsing, advanced search, and the home, editor,
calendar and dashboard ViewModels.

### Release signing

Release builds never fall back to an unsigned APK. Provide credentials either
locally in an ignored `keystore.properties` at the repository root:

```properties
storeFile=keystore/notey-release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

…or through the `NOTEY_STORE_FILE`, `NOTEY_STORE_PASSWORD`, `NOTEY_KEY_ALIAS`
and `NOTEY_KEY_PASSWORD` environment variables used by CI. If they are missing,
the release task fails immediately with an explanatory message.

### Repository layout

```
app/src/main/java/com/techvisiondz/notey/
├── data/        Room entities and DAOs, repositories, reminders
├── di/          Manual dependency container
├── domain/      Models, repository contracts, use cases, rich text, search
├── feature/     Compose screens and ViewModels (home, editor, calendar,
│                dashboard, backup, settings)
├── settings/    Theme and language preferences
└── ui/          App navigation, theme, shared components
```

---

## Project Information

| Field | Value |
|---|---|
| App name | Notey |
| Package | `com.techvisiondz.notey` |
| Version | 2.0.0 |
| Version code | 8 |
| Minimum SDK | 36 (Android 16) |
| Signature | Release-signed APK |
| Developer | Tech Vision DZ |
| Repository | https://github.com/TechVisionDZ/notey |
| Issues | https://github.com/TechVisionDZ/notey/issues |

---

## License

**This repository does not currently include a `LICENSE` file.**

No open-source license has been granted for this code, which means the default
"all rights reserved" applies: the source is readable, but reuse, modification
and redistribution are not permitted without the author's permission.

The published APK is provided for personal use. If you would like to use Notey's
code in your own project, please open an issue to ask about licensing.

---

## Acknowledgements

Notey stands on the Android open-source ecosystem:

- **Kotlin** and **Kotlin Coroutines** — the language and concurrency model
- **Jetpack Compose** and **Material 3** — the entire interface
- **AndroidX Room** — local persistence, DAOs and migrations
- **AndroidX WorkManager** — reliable reminder scheduling
- **AndroidX Activity, Lifecycle and Core KTX** — the Android integration layer
- **Robolectric** and **JUnit** — the test suite
- **Gradle** and the **Android Gradle Plugin** — the build

Thanks also to everyone who reports issues and tests builds on real devices.

---

<div align="center">

### Your notes are yours

No account to create. No server to trust. No terms to accept beyond keeping a
backup.

Write something down. It stays with you.

<br />

<sub>Made by <strong>Tech Vision DZ</strong> · <a href="https://github.com/TechVisionDZ/notey/releases/latest">Download Notey 2.0</a></sub>

</div>
