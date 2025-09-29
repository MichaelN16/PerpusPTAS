# PerpusPTAS

PerpusPTAS is an Android app (Kotlin) for managing library activities at PTAS. Users can browse books by category, request rentals, track history, receive notifications, and manage their profile.

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Requirements](#requirements)
- [Getting Started](#getting-started)
- [Build and Run](#build-and-run)
- [Configuration](#configuration)
- [Architecture](#architecture)
- [API Overview](#api-overview)
- [Project Structure](#project-structure)
- [Troubleshooting](#troubleshooting)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Authentication**: Login, registration, and session management using bearer token.
- **Browse catalog**: View book list and filter by category.
- **Search**: Keyword search in the book list.
- **Rent requests**: Submit rent requests and view rent history (by type/status).
- **Notifications**: View notifications and mark as read.
- **User profile**: View, edit profile, and profile completeness check.
- **Password management**: Change password and request password reset via email.
- **Modern UI**: Material components with ViewBinding and fragment-based navigation.

## Tech Stack

- **Language**: Kotlin (JVM target 17)
- **Android**: minSdk 26, targetSdk 34, compileSdk 34
- **Gradle Plugins**: Android Gradle Plugin 8.8.0, Kotlin 1.9.22
- **Jetpack**:
  - AppCompat, Material Components, ConstraintLayout
  - Lifecycle (ViewModel, LiveData)
  - Navigation (fragment, ui)
  - SwipeRefreshLayout
- **Networking**: Retrofit 2.9, OkHttp 4.9.1, Gson 2.8.8
- **Image Loading**: Glide 4.12.0
- **Testing**: JUnit 4, AndroidX Test, Espresso

## Requirements

- Android Studio (Giraffe/Koala or newer that supports AGP 8.8+)
- JDK 17
- Android SDK Platform 34

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/MichaelN16/PerpusPTAS.git
   cd PerpusPTAS
   ```
2. Open the project in Android Studio and let Gradle sync.
3. Ensure `local.properties` points to your Android SDK (Android Studio generates this).
4. Optional: If you change the backend environment, update the API base URL in `app/src/main/java/com/perkantas/perpusptas_new/Constants.kt`.

## Build and Run

- From Android Studio: Run the `app` configuration on a device/emulator.
- From command line:
  ```bash
  ./gradlew assembleDebug
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```

Release builds use the `release` buildType (ProGuard rules in `app/proguard-rules.pro`). Configure signing in Android Studio or via `gradle.properties` and `signingConfigs` if distributing.

## Configuration

Key runtime constants live in `Constants.kt`:

```text
app/src/main/java/com/perkantas/perpusptas_new/Constants.kt
```

- **BASE_URL**: API server base, default `https://perpusptassmg.online`.
- Endpoint paths (e.g., `/api/login`, `/api/index`, etc.) are defined as constants.

Networking stack:
- `ApiClient` sets up Retrofit with `GsonConverterFactory`, timeouts, and two interceptors:
  - `HttpLoggingInterceptor` for request/response logging (BODY level).
  - `AuthInterceptor` attaches `Authorization: Bearer <token>` if available from `SessionManager`.

Cleartext note: `network_security_config` is enabled and `usesCleartextTraffic=true` in the manifest. Ensure your server configuration matches your security requirements before production.

## Architecture

- UI: Activities and Fragments with ViewBinding and Navigation.
- State: AndroidX Lifecycle (ViewModel, LiveData).
- Data: Retrofit API service and models under `model/`.
- Auth: `SessionManager` persists token and user data in `SharedPreferences`; `AuthInterceptor` injects bearer token.

This is a straightforward MVVM-style structure with clear separation between UI, data, and networking layers.

## API Overview

Defined in `retrofit/ApiService.kt` (paths come from `Constants.kt`):

- `POST /api/login` — login
- `POST /api/register` — register
- `GET /api/index` — list books (`category` optional)
- `GET /api/myProfile` — get profile
- `POST /api/myProfile` — update profile
- `GET /api/checkProfile` — profile completeness check
- `POST /api/rent` — rent request
- `GET /api/rent?type={...}` — rent history by type/status
- `GET /api/notifications` — list notifications
- `POST /api/notifications/{id}` — mark notification read
- `POST /api/change-password-dummy` — change password
- `POST /api/forgot-password` — password reset (FormUrlEncoded `email`)

## Project Structure

```text
app/
  src/main/
    java/com/perkantas/perpusptas_new/
      activity/            # Screens (Activities)
      fragment/            # Feature Fragments (tabs: books, library, history, etc.)
      adapter/             # RecyclerView adapters
      model/               # Data models and request/response DTOs
      retrofit/            # ApiService and ApiClient (Retrofit/OkHttp)
      auth/                # SessionManager and AuthInterceptor
      util/                # Utilities/helpers
      Constants.kt         # BASE_URL and endpoint paths
    res/                   # Layouts, drawables, values, navigation
  build.gradle             # Module-level Gradle config
build.gradle               # Project-level Gradle config
settings.gradle            # Project settings
```

## Troubleshooting

- Gradle sync issues: Ensure Android Gradle Plugin 8.8.0 and Kotlin 1.9.22 are available.
- Java/Kotlin compatibility: Project uses JVM target 17. Make sure JDK 17 is configured.
- Network errors: Verify `BASE_URL` is reachable and device/emulator has internet.
- Auth header missing: Confirm login flow saves token via `SessionManager.saveDataLog`/`saveAuthToken`.

## Contributing

1. Fork the repository and create a feature branch.
2. Make your changes with clear commit messages.
3. Open a Pull Request describing the changes and screenshots if UI is affected.

## License

This project is maintained by its authors. If you need a specific license, add one and update this section.