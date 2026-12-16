# Orbit-Messenger

Orbit Messenger is an Android messaging app for private chats, random video calls, and live audio/video rooms.

## Stack

- Kotlin
- Jetpack Compose
- Navigation Compose
- Firebase Authentication
- Cloud Firestore
- Firebase Storage
- Material 3

## Setup

1. Open the project in Android Studio.
2. Create a Firebase project.
3. Register an Android app with package name `com.orbitmessenger.app`.
4. Download `google-services.json` and place it in `app/google-services.json` (the placeholder in `app/google-services.json.example` is for reference only).
5. In Firebase Console, enable **Authentication → Email/Password** and create a Cloud Firestore database.
6. Publish the rules in `firestore.rules` to your Firestore database.
7. Sync Gradle and run the app. A missing Firebase config shows setup guidance rather than silently signing in.

Users can register or sign in with email and password. Chats are created with the other participant's user ID (shown on their Profile tab); conversation lists and message timelines update from Firestore listeners in real time. User profiles do not expose email addresses in Firestore.
