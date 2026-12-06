# Contributing to Notey

Thank you for your interest in **Notey**, developed by **TECH VISION DZ** and owned by **Younes Meliani**.

## Proprietary Status

Please note that Notey is a proprietary software project belonging to TECH VISION DZ. While contributions, bug reports, and suggestions are welcomed under specific collaborative terms, all contributions submitted to this repository are subject to the ownership and governance of TECH VISION DZ.

## Contribution Guidelines

1. **Authorization & Review:** All pull requests and code modifications require rigorous review and explicit approval from repository maintainers before integration.
2. **Code Quality & Architecture:**
   - Maintain the established offline-first MVVM architecture.
   - Adhere to idiomatic Kotlin and Jetpack Compose best practices.
   - Ensure clean separation of concerns between UI, ViewModels, and Room persistence layers.
3. **Data Integrity & Offline-First Behavior:**
   - Notey operates entirely offline without internet permissions. Never introduce code that attempts network connections, telemetry tracking, or cloud syncing without explicit architectural authorization.
   - Ensure database queries, Room migrations, and backup/restore mechanisms maintain robust data integrity.
4. **Localization & RTL Support:**
   - Support English, Arabic, French, and Russian.
   - Ensure proper Right-to-Left (RTL) layout compatibility for localized text and UI components.
5. **Security & Vulnerability Reporting:**
   - If you discover security vulnerabilities or sensitive data exposure risks, report them directly to the repository owners rather than opening public issues.

## Communication Channels

Please use official project channels for coordination. No unauthorized contact addresses or email endpoints are maintained in this repository.
