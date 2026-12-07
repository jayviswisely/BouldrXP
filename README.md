# BouldrXP

<img src="docs/bouldrxp-logo.png" alt="BouldrXP logo with a purple climbing hold and upward arrow" width="144">

BouldrXP is an offline Android journal for indoor bouldering. Start a gym session,
log each problem and its attempts, and finish to review your sends, flashes,
personal bests, and XP. Your journal is stored on your device.

## MVP 1.0 features

| Feature | What you can do |
| --- | --- |
| Live session logging | Start or resume a timed session and log individual problems from VB through V17. Record attempts, sends, prior-attempt status, and notes. |
| Session summary and history | Review duration, sends, flashes, send rate, and results by grade. Filter by gym or date, log a past visit, and correct or delete past entries. |
| Progress | Track sends, attempts per send, grade distribution, highest grade, and session frequency. Filter by gym and by the last 7 days, last 30 days, or all time. |
| XP, levels, and achievements | Earn XP for completed sessions, sends, confirmed flashes, and new personal bests. Unlock 20 achievements. History edits recalculate affected rewards. |
| Profile and gyms | Set your name and preferred gym. Add, rename, archive, or restore gyms while retaining their session history. |
| Demo data | Start with an empty journal or use **Profile → Load demo sessions** to add nine sample visits across three gyms. |

## Screenshots

Pixel 4a emulator captures with sample journal data.

| Home dashboard | Active climb log | Session summary | Progress |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" alt="Home dashboard with level, XP, and weekly activity" width="200"> | <img src="docs/screenshots/active-climb-log.png" alt="Active session showing a V2 flash and a V3 project" width="200"> | <img src="docs/screenshots/session-summary.png" alt="Completed session summary showing XP and results" width="200"> | <img src="docs/screenshots/progress.png" alt="Progress charts and send rate with date and gym filters" width="200"> |

## Install and run

1. Clone the project.

   ```sh
   git clone https://github.com/jayviswisely/BouldrXP.git
   cd BouldrXP
   ```

2. Open the cloned folder in Android Studio. Select **JDK 25** as the Gradle JVM
   to match the checked-in daemon toolchain. Android Studio's bundled runtime
   works if it is Java 25.
3. Use SDK Manager to install **Android SDK Platform 37.0**, **Build Tools 36.0.0**,
   and **Android SDK Platform-Tools**. The first build may need internet access
   to download Gradle or dependencies.
4. Sync Gradle, select the **app** configuration and an emulator or device running
   **Android 8.0 (API 26) or later**, then click **Run**.

To build and run the JVM tests from PowerShell:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

On macOS or Linux, use `./gradlew assembleDebug testDebugUnitTest`. The debug APK
is generated at `app/build/outputs/apk/debug/app-debug.apk`.

With an emulator or device connected, run the Android instrumentation tests
with `.\gradlew.bat connectedDebugAndroidTest` or `./gradlew connectedDebugAndroidTest`.
The instrumentation runner uses a separate in-memory application repository.
Persistence tests create and reopen disposable database files.

## Verification

The full Gradle build produced a debug APK and an unsigned release APK. All 13 JVM unit tests and all seven Android instrumentation tests passed on a Pixel 4a emulator running Android 17 (API 37). Five device tests exercise Room transactions, concurrent starts, editing, demo data and database reopening. Two Compose tests exercise onboarding, active-session resumption after activity recreation, completion, historical entry, correction, filtering, and deletion. Lint completed with zero errors and nine warnings about dependency versions, backup configuration and launcher icon resources.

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

