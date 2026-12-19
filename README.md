# StandByMe

A quiet landscape clock for the night. Leave the phone in landscape on a stand. When the screen turns off, the standby screen wakes at low brightness with two carousels.

## Pages

Left square, top to bottom:

1. Analog clock
2. Circle clock
3. Calculator
4. Timer
5. Todo list
6. Status dashboard (battery, charging, network, free RAM, free storage, uptime)

Right square, top to bottom:

1. Date
2. Calendar
3. Music with lyrics
4. Stopwatch
5. Daily quote
6. Quick controls (brightness, volume, flashlight)

## Screenshots

> `![Standby screen](misc/Page1.jpg)`
> `![Standby screen](misc/Page2.jpg)`
> `![Standby screen](misc/Page3.jpg)`
> `![Standby screen](misc/Page4.jpg)`
> `![Standby screen](misc/Page5.jpg)`
> `![Standby screen](misc/Page6.jpg)`

## Features

- Automatic trigger: when the screen turns off in landscape, the standby screen opens. A small check on the sensors also tries to wake it when the phone is placed flat on a stand.
- Low brightness: the standby screen holds the display on at about 12% brightness.
- No auto-scroll: only a swipe changes the page.
- Night friendly colors: dark background, soft text, amber and teal accents.
- Todo list: add tasks, mark them done. Done tasks are removed the next day.
- Daily quote: one quote per day from a built-in list of 50.
- Music: shows title, artist and playback state from the active media app (for example YouTube Music). Lyrics come from [LRCLIB](https://lrclib.net).
- Quick controls: brightness changes only the standby window. Volume changes the media volume. The flashlight uses the camera flash.
- Error guards: media session calls, player controls, lyrics fetch and torch calls are wrapped so one failure does not crash the app.

## Permissions

StandByMe asks for these permissions on the first screen:

| Permission | Why it is needed |
| --- | --- |
| Notification access | Reads the title, artist and playback state of the music app |
| Show over other apps | Lets the standby screen open while the display is off |
| Notifications | Keeps the watcher service running in the background |
| Full screen notifications (Android 14+) | Fallback way to open the screen when overlay is not allowed |

The manifest also asks for internet (for lyrics) and a foreground service (for the screen-off watcher).

## How to use

1. Install the APK.
2. Open the app. Grant the permissions shown on the screen. Each row turns green when it is OK.
3. Turn on **Automatic standby** if you want the standby screen to open by itself.
4. Tap **Preview standby** to open the screen by hand.
5. Put the phone in landscape on a stand and let the screen turn off. The standby screen opens.
6. Close the standby screen with the small × in the top right corner.

The automatic wake uses Android limits. Some phone brands block background start or overlay actions unless you allow them in the battery or autostart settings.

## Build from source

Requirements:

- Android SDK with platform 35
- JDK 17
- Internet access for the first Gradle run

Create `local.properties` in the project root with your SDK path:

```properties
sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk
```

Then build:

```bash
./gradlew assembleDebug
```

On Windows:

```bash
gradlew.bat assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. A ready debug APK is also kept at the project root as `StandbyMe-debug.apk`.

## Tech stack

- Kotlin 2.0.21
- Jetpack Compose (BOM 2024.10.01, Material 3)
- Android Gradle Plugin 8.7.2, Gradle 8.9
- minSdk 26, targetSdk 35
- Package name: `com.nightglance.standby`

## Project layout

```
app/src/main/java/com/nightglance/standby/
  MainActivity.kt              Setup screen and permissions
  StandbyActivity.kt           The standby screen host (landscape, low brightness)
  StandbyTriggerService.kt     Watches screen-off in landscape and opens standby
  NotificationAccessService.kt Gives the app access to the media session
  media/
    NowPlaying.kt              Reads the active media session
    LyricsRepository.kt        Fetches lyrics from LRCLIB and parses LRC
  ui/
    StandbyScreen.kt           Two cards with vertical carousels
    Theme.kt                   Night palette
    Clocks.kt                  Tick helper and shared drawing helpers
    ClockPages.kt              Analog and circle clocks
    CalculatorPage.kt          Calculator
    TimerPages.kt              Timer and stopwatch
    TodoPage.kt                Todo list and storage
    CalendarPages.kt           Date and calendar
    MusicPage.kt               Music player and lyrics
    QuotePage.kt               Daily quote
    DashboardPage.kt           Status dashboard
    QuickControlsPage.kt       Brightness, volume, flashlight
```

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).
