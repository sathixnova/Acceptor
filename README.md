# Acceptor

Acceptor (`com.example.acceptor`) is a premium auto-accept and ride management application for delivery/ride-hailing drivers (such as Rapido captains/riders). Built with **Jetpack Compose** and **Firebase** (Authentication + Cloud Firestore), it features real-time order monitoring via Accessibility Service, floating overlays, flexible subscription plans, live countdown timers, and a seamless guest-to-paid upgrade flow.

> **⚠️ Security Note**: No Firebase credentials (`google-services.json`), signing keystores (`*.jks`), or local properties are included in this repository. You must supply your own configuration files as detailed in the setup instructions below.

---
## Screenshots

| Login Screen | Dashboard (Guest Trial) | Ride Controls | Plans & License |
| :---: | :---: | :---: | :---: |
| <img src="https://github.com/user-attachments/assets/4fffaec5-1929-42f9-b6c1-9eb076fc023a" width="180" /> | <img src="https://github.com/user-attachments/assets/b7edfbbe-5f19-448e-875d-ce89562ba7a8" width="180" /> | <img src="https://github.com/user-attachments/assets/8bdb5b9e-2339-49f1-92b2-a7d23135c85a" width="180" /> | <img src="https://github.com/user-attachments/assets/3806b6a9-c4b8-4dfe-a6b3-bf75a0681862" width="180" /> |

## Project Setup & Configuration

To build and run this project locally or prepare it for distribution, follow these steps:

### 1. Firebase Project Configuration
1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Add an Android app with the package name: `com.example.acceptor`.
3. Enable **Authentication** (specifically **Google Sign-In**, **Phone (OTP)**, and **Anonymous** sign-in providers).
4. Enable **Cloud Firestore**.
5. Ensure your Firestore security rules require authentication (`request.auth != null`).

### 2. Add Firebase Configuration
1. Download your `google-services.json` file from your Firebase console.
2. Place it in the `app/` directory:
   ```
   app/google-services.json
   ```
   *(An example template is provided at `app/google-services.json.example`).*

### 3. Configure Google Sign-In SHA Fingerprints
1. Generate your debug and release keystore SHA-1 and SHA-256 fingerprints.
2. Add them in the Firebase Console under **Project Settings → Your Android App** to ensure Google Sign-In (Credential Manager) works correctly.

### 4. Release Signing Setup
1. Generate a release keystore (e.g., `acceptor-release.jks`) and place it in the project root directory.
2. Create a `keystore.properties` file in the project root (ignored by git):
   ```properties
   storePassword=YOUR_KEYSTORE_PASSWORD
   keyAlias=YOUR_KEY_ALIAS
   keyPassword=YOUR_KEY_PASSWORD
   storeFile=../acceptor-release.jks
   ```
   *(An example template is provided at `keystore.properties.example`).*

---

## Building the App

### Build Debug APK
```bash
./gradlew assembleDebug
```
*(Or `gradlew.bat assembleDebug` on Windows)*

### Build Signed Release APK
```bash
./gradlew assembleRelease
```
The output APK will be generated at:
`app/build/outputs/apk/release/app-release.apk`
