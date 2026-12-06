# AGENTS.md — AI Coding Assistant Guidelines for Notey

This document establishes operational instructions, technical specifications, and safety rules for AI coding agents working within the **Notey** Android repository owned by **TECH VISION DZ** (Younes Meliani).

---

## 1. Verified Project Facts

- **Application ID / Namespace:** `com.techvisiondz.notey`
- **Language:** Kotlin `2.2.10`
- **Android Gradle Plugin (AGP):** `9.5.2`
- **Gradle Version:** `9.9.0`
- **Compose BOM:** `2026.02.01`
- **SDK Specifications:**
  - `compileSdk`: `37`
  - `targetSdk`: `37`
  - `minSdk`: `36`
- **Key Dependencies & Versions:**
  - Room Persistence: `2.8.5` (KSP `2.3.6`)
  - WorkManager: `2.12.0`
  - Activity Compose: `1.13.0`
  - Lifecycle Runtime KTX / ViewModel Compose: `2.11.0`
- **Architecture & Features:**
  - Offline-first MVVM architecture.
  - Jetpack Compose declarative UI.
  - Room local database persistence.
  - WorkManager local notification reminders.
  - FileProvider attachments and backup/restore (ZIP export/import).
  - Multilingual support: English, Arabic, French, and Russian with full Right-to-Left (RTL) layout support.

---

## 2. Mandatory Agent Rules

1. **Secret & Credential Protection:** Never expose, hardcode, or log signing credentials, keystores, or API secrets.
2. **Signing & Release Configuration:** Never modify release signing configuration (`keystore.properties`, GitHub Actions release signing workflows) without explicit authorization.
3. **Offline-First Preservation:** Preserve the offline-first capability of Notey. Do not add internet permissions or cloud sync mechanisms unless explicitly requested.
4. **Data Integrity & Database Safety:** Avoid destructive Room database migrations. Always provide safe migration paths or type converters when altering schemas.
5. **Coding Conventions:** Respect existing architecture, Jetpack Compose UI state hoisting patterns, and idiomatic Kotlin conventions.
6. **Dependency Control:** Do not introduce new external dependencies or version bumps without explicit approval.
7. **Git Restrictions:**
   - Do **not** execute Git operations unless explicitly requested.
   - **Never** use `git add .` or `git add -A`.
   - Respect repository working tree and untracked files (especially `.idea/`).
