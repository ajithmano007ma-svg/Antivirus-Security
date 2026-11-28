<img width="930" height="768" alt="WhatsApp Image 2026-11-28 at 6 00 42 PM" src="https://github.com/user-attachments/assets/ac18366d-7e19-447e-9cb5-d5a574288782" />

## 🛡️ Android Antivirus & Security Scanner

An open-source Android security application built with **Kotlin** and **Jetpack Compose** that inspects installed applications, distinguishes **System Apps** from **User Apps**, prevents accidental removal of core system packages, and provides a clean workflow to uninstall user-installed apps.

### ✨ Key Features
- **Complete App Listing:** Queries installed packages cleanly on modern Android versions (`QUERY_ALL_PACKAGES`) so apps appear reliably in the list.
- **System App Protection:** Identifies system/pre-installed packages and the app itself, locking/guarding system apps against accidental deletion.
- **Safe Uninstall Workflow:** Triggers `Intent.ACTION_DELETE` for user-installed apps and refreshes the list automatically when returning to the screen.
- **Fixed Cybersecurity UI:** Uses a stationary background layer (`Box` with fixed backdrop and dark overlay) paired with scrollable foreground cards for clear contrast and readability.

### 🛠️ Tech Stack
- **Language:** Kotlin
- **UI Framework:** Jetpack Compose
- **IDE:** Android Studio
