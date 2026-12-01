# Climbing Copilot

Climbing Copilot is an offline Android bouldering journal. Start a visit, record each problem at the wall, and finish to see sends, flashes, XP, and badges. Each installation starts with an empty journal. Profile → Load demo sessions adds nine labeled visits across three gyms.

## Install and run

Open the project directory in Android Studio. Use JDK 21 for Gradle and install Android SDK Platform 37.0 and Build Tools 36.0.0. The app runs on Android 8.0 (API 26) and later. The wrapper and dependency versions are pinned. The first build downloads dependencies, and the installed app works offline.

From PowerShell in the project directory:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n app.climbing.copilot/.MainActivity
```

The connected-test task needs a running emulator or connected device. The instrumentation runner uses a separate in-memory application repository. Persistence tests create and reopen disposable database files.

## Verification

The full Gradle build produced a debug APK and an unsigned release APK. All 13 JVM unit tests and all seven Android instrumentation tests passed on a Pixel 4a emulator running Android 17 (API 37). Five device tests exercise Room transactions, concurrent starts, editing, demo data and database reopening. Two Compose tests exercise onboarding, active-session resumption after activity recreation, completion, historical entry, correction, filtering, and deletion. Lint completed with zero errors and nine warnings about dependency versions, backup configuration and launcher icon resources.

## Screens

| Destination | What you can do |
| --- | --- |
| Onboarding | Enter a name, starting grade and preferred gym, or skip. |
| Home | See level progress, weekly activity, session totals and recent unlocks. Start or resume a session. |
| Log | Choose a gym, record VB–V17 problems and manage attempts, outcomes and prior attempts. Each added problem is a separate record. |
| Session summary | Review duration, grade breakdown, personal best, XP and unlocks. Open the completed session to make corrections. |
| History | Browse by month, filter by gym or date range, create a past session, and edit or delete sessions and climbs. |
| Progress | Explore sends, flash count, send rate, attempts per send, session frequency, grade distribution and best-grade trends. Filter by gym and date. |
| Profile | Edit your name and preferences, view badges, manage gyms, add demo sessions, or erase local data with confirmation. |

## How scoring works

A completed session containing at least one climb earns 20 XP. Each send earns 10 XP. A confirmed flash adds 5 XP and requires a send in one attempt with **No** selected for “Tried before this session?” The default **Unknown** preserves uncertainty. Each failed problem contributes zero problem XP.

The first recorded send establishes a personal best. A session that sets or improves the lifetime best receives a single 30 XP bonus. Initial onboarding grade is a preference. Only logged sends establish a personal best. Session rewards are recalculated in completion-time order with session ID as a stable tiebreaker.

Level 1 starts at 0 XP. Each level requires `100 + 50 × (level − 1)` additional XP. Levels measure participation. The achievement collection has 20 badges and records the first qualifying session's completion time. A historical session can be saved before its climbs are entered. Such a session appears in history and visit counts, earns zero XP, and starts counting toward badges once a climb is added.

Send rate is sends divided by logged problems. Average attempts per send uses attempts on sent problems. Weekly activity starts on Monday in the device's local time zone. Chart points group visits by start date into up to seven time buckets. The highest-grade chart shows the running best within the selected gym and time window. The all-gyms view uses each gym's recorded V grades.

## Architecture

- Kotlin, Jetpack Compose, Material 3, Navigation Compose and a shared Android ViewModel.
- Room stores profiles, gyms, sessions, climbs and achievement timestamps. Foreign keys preserve history and cascade climb deletion when a session is removed.
- `data/JournalRepository.kt` serializes writes in Room transactions, validates inputs, and refreshes achievement timestamps after changes to completed activity. A missing session end time denotes the active visit. Concurrent start requests return the same active session.
- `domain/Progression.kt` implements grade ordering, flash classification, statistics, XP, levels and milestones. Rewards are derived from recorded activity, so a correction to an earlier session can change a later personal best or unlock.
- `domain/Trends.kt` groups observations into chronological buckets. Canvas charts, illustrated alpine cards and a custom adaptive launcher icon share the visual identity.
- `ui/JournalViewModel.kt` exposes the repository as a StateFlow. The navigation host observes journal updates with lifecycle awareness. Screen drafts use saveable state and saved climbs persist in Room.
- Room's version 1 schema is checked into `app/schemas`. Barlow and Barlow Condensed ship with SIL Open Font Licenses in `licenses`.

## University demonstration · about four minutes

1. **Introduce the journal.** Launch, enter a name and preferred gym, and show the empty dashboard.
2. **Log at the wall.** Start a session. Add a V2 send in one attempt and choose **No** for previous attempts. Add another V2 as **Not sent**, with three attempts. Return Home and choose **Resume session**. Both problems remain separate.
3. **Explain scoring.** Finish the session. On a fresh journal, the result is one send, one flash, four attempts, a 50% send rate, and **65 XP** from completion, the send, the flash and the first personal best.
4. **Correct a record.** Open the completed session and mark the second problem sent. Lifetime XP rises to **75**, the send rate becomes 100%, and the flash count stays at one. Reopen the session to show that XP stays at 75.
5. **Explore trends.** Use Profile → Load demo sessions. Compare gyms under Progress, change time windows, and open Achievements to show progress and unlock dates.
6. **Show local persistence.** Close and relaunch the app. History and the profile are still available. Archive a gym in Profile and show that its original sessions remain in History.

