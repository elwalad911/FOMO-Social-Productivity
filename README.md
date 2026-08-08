# FOMO — Focus On Moving Onward

Native Android foundation for an online-first social-productivity platform. The project uses Kotlin, XML layouts, ViewBinding, Material 3, Navigation, Firebase Authentication, Cloud Firestore, Android Credential Manager, coroutines, and RecyclerView `ListAdapter`.

## Architecture

- `LoginActivity`: Google authentication through Credential Manager and Firebase Authentication.
- `MainActivity`: single product activity hosting a Navigation `NavHostFragment`.
- `HomeFeedFragment`: lifecycle-aware real-time Firestore feed.
- `PostRepository`: listens to the `posts` collection and rejects cache-only snapshots.
- `FomoApplication`: initializes Firebase and configures Firestore with memory-only cache, so data is not persisted to disk.

## Firebase setup

1. Create a Firebase Android app with package name `com.fomo.app`.
2. Add the debug and release SHA-1/SHA-256 fingerprints.
3. Enable **Google** in Firebase Authentication → Sign-in method.
4. Create or enable Cloud Firestore.
5. Download the updated `google-services.json` and place it at `app/google-services.json`.
6. Re-sync Gradle. The Google Services plugin generates `R.string.default_web_client_id`.

The module applies the Google Services plugin only when `app/google-services.json` exists. Without it, a blank compile-time `default_web_client_id` resource is generated so the source remains buildable; sign-in shows a configuration message instead of crashing.

## Firestore collection contract

Collection: `posts`

Required fields:

- `authorName`: string
- `caption`: string
- `category`: string
- `createdAt`: Firestore timestamp

Optional fields:

- `authorHandle`: string
- `avatarUrl`: string
- `circleName`: string
- `imageUrl`: string
- `milestoneText`: string

Recommended query index: single-field descending index on `createdAt` (normally created automatically).

## Build

Open the project in a recent Android Studio with Android SDK 34 and JDK 17, then run:

```bash
gradle :app:assembleDebug
```

A Gradle wrapper binary is not included because the execution environment used to generate this foundation did not contain Gradle or network access. Android Studio can create/update the wrapper, or run `gradle wrapper --gradle-version 8.11.1` once Gradle is installed.
