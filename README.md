# FOMO — Social Productivity for Android

FOMO is a native Android social-productivity app inspired by familiar Instagram interaction patterns without public popularity pressure. It uses Kotlin, XML/ViewBinding, Material 3, Navigation, MVVM, Coroutines, Firebase Authentication, Cloud Firestore, Firebase Storage, Coil, and Credential Manager.

## Included experience

- Google sign-in through the existing `LoginActivity` flow, plus optional email/password sign-in and registration.
- Real-time home feed with progress stories, category filters, pull-to-refresh, encouragement, sharing, and intentional empty/error states.
- Real-time Circle discussions with three focused communities, chat bubbles, member profiles, and a thoughtful composer.
- Private Direct Messages backed by `chats/{chatId}/messages`, with deterministic one-to-one chat IDs.
- Create Post composer with Android Photo Picker, category/circle/milestone fields, Firestore writes, and optional Firebase Storage upload.
- Private Tracker with weekly goal, total progress, topics, streak, top category, and recent activity.
- Firebase-backed member directory and profile detail screen opened through an explicit Android Intent.
- Profile with responsive post grid, private stats, offline-safe account display, and sign-out confirmation.
- Five top-level destinations: Feed, Circles, Create, Tracker, and Profile.
- Implicit Android Intents for sharing progress and opening reference links found in a post.
- English and Indonesian resources plus tablet gutters in `values-sw600dp`.

## Architecture

```text
app/src/main/java/com/fomo/app/
├── data/
│   ├── model/          Posts, users, circles, chat messages, progress stats
│   └── repository/     Post, user, registration, and conversation data sources
├── ui/
│   ├── home/           Feed UI, ViewModel, adapters
│   ├── circles/        Circle discussion UI, ViewModel, message adapter
│   ├── messages/       Member directory and direct chat
│   ├── create/         Composer UI, ViewModel
│   ├── tracker/        Tracker UI, ViewModel, adapter
│   ├── profile/        Current-user profile
│   └── profiledetail/  Other-member profile state
├── util/               Network and progress-stat helpers
├── FomoApplication.kt  Firebase service initialization
├── LoginActivity.kt    Existing Google authentication plus route choices
├── EmailLoginActivity.kt and RegisterActivity.kt
├── UserProfileActivity.kt
└── MainActivity.kt     Navigation host and five-tab shell
```

Each screen owns its UI state and rendering. Firestore access and mapping stay in `PostRepository`; Fragments never query Firebase directly.

## Firebase setup

1. Create/select a Firebase Android app with package `com.fomo.app`.
2. Add debug and release SHA-1/SHA-256 fingerprints.
3. Enable **Google** and **Email/Password** under Authentication → Sign-in method.
4. Enable Cloud Firestore and Firebase Storage.
5. Download the current `google-services.json` into `app/google-services.json`.
6. Deploy the included rules from the repository root:

```bash
firebase deploy --only firestore:rules,storage
```

`app/google-services.json` is intentionally ignored by Git. Without it, the project still compiles and the login screen shows a configuration message instead of crashing.

## Firestore contract

Collection: `posts`, ordered descending by `createdAt`.

| Field | Type | Required | Purpose |
|---|---|---:|---|
| `authorId` | String | Yes | Firebase UID and ownership |
| `authorName` | String | Yes | Display name |
| `authorHandle` | String | No | Handle derived from Google email |
| `avatarUrl` | String | No | Google profile image |
| `circleName` | String | No | Optional circle context |
| `createdAt` | Timestamp | Yes | Server timestamp |
| `category` | String | Yes | Progress category |
| `caption` | String | Yes | Main progress reflection |
| `imageUrl` | String | No | Firebase Storage download URL |
| `milestoneText` | String | No | Optional milestone |
| `likeCount` | Number | Yes | Encouragement transaction counter |
| `commentCount` | Number | Yes | Reserved for threaded reflections |

Likes use `posts/{postId}/likes/{uid}` so one authenticated account can encourage a post once.

Additional collections:

- `users/{uid}` stores the authenticated member profile used by Direct Messages.
- `circles/{circleId}/messages/{messageId}` stores real-time group discussion messages.
- `chats/{sortedUidPair}/messages/{messageId}` stores private one-to-one messages. The parent chat document contains exactly two participant IDs and the latest-message metadata.

## Build and run

Use Android Studio with JDK 17 and Android SDK 34. Open the repository root, let Gradle sync, select a device, then run `app`.

Command line:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The Gradle wrapper targets 8.11.1, compatible with the Android Gradle Plugin declared in this project.
The included GitHub Actions workflow runs unit tests and assembles the debug app on pushes and pull requests without requiring `google-services.json`.

## Existing login safety

The Google Credential Manager and Firebase authentication methods in `LoginActivity.kt` are unchanged. Only two navigation buttons were added for email sign-in and registration. Successful Google authentication still launches `MainActivity`, and sign-out still returns to the same Google-first login screen.
