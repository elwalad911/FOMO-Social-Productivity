# FOMO — Social Productivity for Android

FOMO is a native Android social-productivity app inspired by familiar Instagram interaction patterns without public popularity pressure. It uses Kotlin, XML/ViewBinding, Material 3, Navigation, MVVM, Coroutines, Firebase Authentication, Cloud Firestore, Firebase Storage, Coil, and Credential Manager.

## Included experience

- Google sign-in through the existing `LoginActivity` flow.
- Real-time home feed with progress stories, category filters, pull-to-refresh, encouragement, sharing, and intentional empty/error states.
- Explore grid with responsive columns and live search across people, captions, categories, and circles.
- Create Post composer with Android Photo Picker, category/circle/milestone fields, Firestore writes, and optional Firebase Storage upload.
- Private Tracker with weekly goal, total progress, topics, streak, top category, and recent activity.
- Google-backed Profile with responsive post grid, private stats, offline-safe account display, and sign-out confirmation.
- Five top-level destinations with `BottomNavigationView` and Navigation Component state restoration.
- English and Indonesian resources plus tablet gutters in `values-sw600dp`.

## Architecture

```text
app/src/main/java/com/fomo/app/
├── data/
│   ├── model/          Post, PostDraft, ProgressStats
│   └── repository/     PostRepository, PostStreamState
├── ui/
│   ├── home/           Feed UI, ViewModel, adapters
│   ├── explore/        Explore UI, ViewModel, grid adapter
│   ├── create/         Composer UI, ViewModel
│   ├── tracker/        Tracker UI, ViewModel, adapter
│   └── profile/        Profile UI, ViewModel
├── util/               Network and progress-stat helpers
├── FomoApplication.kt  Firebase service initialization
├── LoginActivity.kt    Existing Google/Firebase authentication
└── MainActivity.kt     Navigation host and five-tab shell
```

Each screen owns its UI state and rendering. Firestore access and mapping stay in `PostRepository`; Fragments never query Firebase directly.

## Firebase setup

1. Create/select a Firebase Android app with package `com.fomo.app`.
2. Add debug and release SHA-1/SHA-256 fingerprints.
3. Enable **Google** under Authentication → Sign-in method.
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

The Google authentication implementation in `LoginActivity.kt` is unchanged. Successful authentication still launches `MainActivity`; the new destination graph starts at `HomeFeedFragment`. Sign-out is isolated to `ProfileViewModel` and returns to the same login screen.
