<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/app_icon.webp" alt="FilmFollower logo" width="150">
</p>

<h1 align="center">FilmFollower</h1>

<p align="center">
  Track the films and TV shows you watch, powered by TMDB.
</p>

[![en](https://img.shields.io/badge/lang-en-blue.svg)](readme.md)
[![es](https://img.shields.io/badge/lang-es-red.svg)](readme.es.md)

## Features

- **Search and discover:** Search films and TV shows, browse trending titles and get recommendations.
- **Details:** View overviews, cast, trailers, genres and ratings.
- **Film and series tracking:** Mark films and series as *watchlist*, *seen* or *archived*.
- **TV tracking:** Follow progress by season and episode, and see the next episode to watch.
- **Automatic completion:** Ended or cancelled shows are marked *completed* once every aired episode is watched.
- **Lists:** Keep favourites, create custom lists, reorder its items, export and import them.
- **Local storage:** Your watchlist is stored on your device in SQLite.

## Screenshots

<table>
  <tr>
    <td><img src="screenshots/StartScreen.png" alt="Start screen" width="250"></td>
    <td><img src="screenshots/ShowsScreen.png" alt="Shows screen" width="250"></td>
    <td><img src="screenshots/FilmsScreen.png" alt="Films screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/SearchScreen.png" alt="Search screen" width="250"></td>
    <td><img src="screenshots/ContentScreen.png" alt="Content screen" width="250"></td>
    <td><img src="screenshots/ProfileScreen.png" alt="Profile screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/SettingsScreen.png" alt="Settings screen" width="250"></td>
    <td><img src="screenshots/SettingsScreen2.png" alt="Settings screen" width="250"></td>
  </tr>
  <tr>
    <td><img src="screenshots/ListsScreen.png" alt="Lists screen" width="250"></td>
    <td><img src="screenshots/ListDetailScreen.png" alt="List detail screen" width="250"></td>
  </tr>
</table>

## Tech Stack

| Area          | Technology                     |
|---------------|--------------------------------|
| Language      | Kotlin                         |
| UI            | Jetpack Compose                |
| Networking    | Retrofit, OkHttp, Gson         |
| Persistence   | SQLite (`SQLiteOpenHelper`)    |
| Concurrency   | Kotlin Coroutines              |
| Date and time | ThreeTenABP                    |

## Download

[![Download APK](https://img.shields.io/badge/Download-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/DiegoGMD/FilmFollower/releases/tag/v0.1.1/FilmFollower_v0.1.1.apk)

1. Click the button above.
2. Open the downloaded file and, if asked, allow to install unknown apps.
3. Set up TMDB as described below.

## TMDB Setup

1. Sign in to TMDB and open **Settings → API**.
2. Copy your **API Read Access Token** (not the shorter API Key).
3. In FilmFollower, **paste** it **in** the text field from the **start screen**.

## Build from Source

### Prerequisites

- Android Studio
- An Android device or emulator
- A TMDB account

### Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/DiegoGMD/FilmFollower.git
   ```
2. Open the project in Android Studio and let Gradle sync.
3. Run the app on your device or emulator.

## Architecture

```text
com.diegogmd.filmfollower
├── data
│   ├── local        # SQLite database and API client
│   ├── remote       # Request interceptors
│   └── repository   # Data access for TMDB content
├── model            # Entities, database operations and API responses
├── ui               # Compose screens and components
└── viewmodels       # UI state and logic
```

## Data Model

| Table                      | Purpose                              |
|----------------------------|--------------------------------------|
| `Film`, `TvShow`           | Saved titles and their watch status  |
| `Season`, `Episode`        | TV structure and watched dates       |
| `Genre`                    | TMDB genres                          |
| `FilmGenre`, `TvShowGenre` | Links between titles and genres      |
| `List`, `ListItem`         | Favourites and custom lists          |

Saved films and shows are refreshed from TMDB when their data is more than
7 days old and a sync is triggered. Refreshing keeps your watch status and history.

## Attribution

This product uses the TMDB API but is not endorsed or certified by TMDB.

## Author

**DiegoGMD** ([@DiegoGMD](https://github.com/DiegoGMD))