# Plan

Each phase ends with something to look at on the TV. Phase 1 decides how the rest is built, so don't skip it.

## Phase 0: read facts off the box

The TV is a QLED Mini LED.

Turn on developer mode on the box: in Settings, find the About page and press the build entry seven times. Then enable USB or wireless debugging. Menu names vary. Connect with `adb connect <box-ip>` (some versions need `adb pair` first).

```
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abilist
adb shell wm size
adb shell wm density
adb shell pm list packages | grep -iE "youtube|launcher|crunchyroll|amazon"
```

Then start a song in YouTube Music on the TV and run:

```
adb shell dumpsys media_session
```

This shows whether YouTube Music shares the title, artist and position, before we write any code.

### Results (15 December 2026)

| Fact | Value |
| --- | --- |
| Model | `MiTV-AFMU0`, device `twilight`, Amlogic `s7d` |
| Android | 14, SDK 34, Google TV. Build `V816.0.25.7.22.UZFAABX`, security patch 2025-06-01 |
| CPU ABIs | `armeabi-v7a`, `armeabi` only (32-bit) |
| Screen | Panel 3840 x 2160, UI overridden to 1920 x 1080 at density 320, so 960 x 540 dp. The "divide px by 2" rule in DESIGN.md holds |
| RAM | 1.9 GB total, about 680 MB available while idle |
| Home activity | `com.google.android.apps.tv.launcherx/.home.HomeActivity` |
| Projectivy | `com.spocky.projengmenu`. Its accessibility service is the only one enabled, and it has a notification listener next to Google TV's |
| Apps | `youtube.tv`, `youtube.tvmusic`, `crunchyroll.crunchyroid`, `amazon.amazonvideo.livingroom`, `netflix.ninja`. No Spotify or Plex |
| Wireless debugging | Paired. The connect port changes whenever wireless debugging is toggled |

**Media session while YouTube Music plays:**

- The session belongs to **`com.google.android.youtube.tv`** (session tag `starboard`), not `youtube.tvmusic`. The resumed activity is also the YouTube app's `MainActivity`, though the `tvmusic` process is running. YouTube Music seems to play through the YouTube app's player.
- Title and artist are shared: `description=<title>, <artist>, <album>`, five metadata keys.
- State is `PLAYING` at speed 1.0. Position is a snapshot (0 at the last update) that the reader extrapolates from the update time, which is normal for media sessions.
- Supported actions are 382: play, pause, skip next and previous, seek, rewind and fast-forward.
- It is also the media button session, so it receives play/pause keys.

So for Phase 1 and 4: detect music by the active media session, not by package name, and expect `youtube.tv` to be the app we must not leave. Now playing doesn't try to tell music from an ordinary YouTube video (see `DECISIONS.md`). Duration wasn't visible in `dumpsys`; Phase 1 reads it through the API.

## Phase 1: test app

One plain screen that logs what happens. It answers these questions:

| # | Question | Pass | Result |
| --- | --- | --- | --- |
| 1 | Does our service see the remote's Home button? | The key is logged and Google TV doesn't appear | **Pass.** Sends `KEYCODE_HOME` (3), scan code 172, from "Xiaomi RC Consumer Control". Google TV's home never appeared. Test screen up about 220 ms after the press |
| 2 | Does music keep playing under our screen? | Plays for 30 minutes with our screen on top | **Pass.** Played for over 20 minutes under the test screen with no input. The screensaver (set to 10 minutes) never started, because YouTube keeps the screen awake while it plays |
| 3 | Can the remote control our screen without pausing YouTube? | D-pad moves our focus, music continues | **Pass** with the plain focusable window, so the pass-keys workaround isn't needed |
| 4 | Can we read and control the song? | Title and artist show; play, pause and skip work | **Pass.** Title, artist, album, duration and art all come through. On every skip YouTube drops its session for about 0.6 s and first sends a blank title, so the card must hold the last song briefly (see below) |
| 5 | Can we open another app from our screen? | Crunchyroll opens and our screen goes away | **Pass**, with two catches: YouTube shows for about 2 s while Crunchyroll starts, and Back from later apps returns to earlier ones. See findings |
| 6 | Is it smooth? | Focus movement looks smooth with a video playing underneath | **Pass** with a solid background. A see-through background lags, so stay opaque as designed |
| 7 | Does it come back after a restart? | Service is running and Home works without opening the app | Pass, tested with the launcher's own service: Sofakat opened by itself after a restart and Home worked |
| 8 | Which settings pages can we open? | Try main, network, Bluetooth, display and sound | Main and network open as expected. Display opens Xiaomi's picture side panel. Sound opens Display & Sound. Bluetooth has no standard page here (`BLUETOOTH_SETTINGS` isn't handled) |
| 9 | Can the box tell us where it is? | A location provider is on and gives a last-known location, for the weather | **Pass.** Location is on, with network and fused providers. A fresh network fix came back at once, accurate to 2 km: fine for weather |

### Findings so far

- **Skips blink.** On next or previous, YouTube sends blank metadata, removes its media session for about 0.6 s, then creates a new one. The now-playing card should keep showing the last song for a second or two when the session goes away, and ignore updates with a blank title. A song ending on its own does the same: measured on the `screensaver` branch at 0.7 s without a session, then 1.3 s without a title. The card now holds for 6 s.
- **YouTube Music's metadata** has title, artist, album, duration and album art, but nothing that marks it as music rather than video.
- **Opening an app shows the app underneath first.** Our screen closes the moment we ask for Crunchyroll, so YouTube shows until Crunchyroll draws, about 2 s. The launcher should keep its screen up until the accessibility service sees the new app's window, then close it.
- **Back walks through earlier apps.** Hiding our screen isn't the same as going home: apps opened from it stack on top of each other, so Back from YouTube landed in Crunchyroll. The launcher needs its own home activity in that stack (for example launching with `FLAG_ACTIVITY_TASK_ON_HOME` once ours is the home app), or to catch the home screen appearing and show ours. Decide in Phase 2.
- **Volume keys never reach Android.** Not one volume key event was logged, so the remote changes the TV's volume directly (IR or HDMI-CEC). Our key filter can't affect volume, for better or worse. Holding volume doesn't repeat, but it didn't with Projectivy either, so that's the remote, not us.
- **Settings pages.** For the Wi-Fi icon use `android.settings.WIFI_SETTINGS`, which opens network settings. Xiaomi maps `DISPLAY_SETTINGS` to its picture panel.

### How it works

- **Home button:** an accessibility service that filters keys. Other open-source projects report that this sees the key before the Home app does. At least one Xiaomi TV remote sends `KEYCODE_ALL_APPS` instead of `KEYCODE_HOME`, so log every key code and test with the real remote.
- **Drawing over YouTube Music:** the service adds a full-screen window of type `TYPE_ACCESSIBILITY_OVERLAY`. YouTube Music is never left, so Android still treats it as on screen.
- **Remote input:** try two versions. In the first, our window takes focus normally. If YouTube pauses when it loses focus, use the second: our window takes no focus, and the service passes D-pad keys to it.
- **Song info:** a notification listener service, which gives access to the active media sessions.

Compose inside a service window needs its own lifecycle, saved-state and view-model owners. A plain Android view is fine for the test app.

### Setup notes

- Turn off Projectivy's override first, so the two don't compete for Home.
- Read the current `enabled_accessibility_services` value before changing it over ADB. Writing it replaces the whole list.
- Filtering keys can break hold-to-repeat for volume on some firmware. Check it.

### If something fails

| Fails | Then |
| --- | --- |
| 1, Home button | Try setting our app as the home activity over ADB. Failing that, detect Google's launcher opening and open ours on top. That leaves YouTube Music, so the music feature is lost. |
| 2, music under our screen | Build the launcher without it. Test casting from a phone as a substitute. SmartTube has background audio, but it's unofficial and shipped malware in some official releases in late 2025. |
| 4, song info | Show only the app name and playback controls, or hide the widget. |
| 6, smoothness | Drop animations while music plays, and ask YouTube for lower video quality by hand. |

## Phase 2: home screen

Project setup with the package name `app.sofakat.launcher`, theme, wallpaper, clock, date and dock, as an ordinary home app. Then boot start and the Home button from Phase 1.

Done when it can replace Projectivy for a day.

Home is switched with the accessibility setting. Writing it replaces the whole list:

```
adb shell settings put secure enabled_accessibility_services app.sofakat.launcher/.HomeKeyService
```

To go back to Projectivy:

```
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
```

### Findings

- **Use the release build on the box.** The debug build drew a frame in 32 ms on average and a third of frames were late. The release build takes 13 ms, with 4% late in the dock and none in All apps. Build it with `./gradlew :app:assembleRelease`. It's signed with the debug key until Phase 5.
- **Force-stopping the launcher switches its Home service off,** and clears the accessibility setting. Installing an update doesn't. With the permission from INSTALL.md step 6, Sofakat switches it back on within about two seconds: Android restarts the notification listener straight away, and the listener repairs it.
- **Compose scrolls differently on TV.** By default it keeps the focused item 30% down a list, which cut rows in half in All apps. All apps now scrolls just far enough to show the focused row.
- **Left and Right stop at the ends of the dock.** Without that, Right from Settings jumped to the Wi-Fi icon in the corner.
- **YouTube Music on TV is a thin wrapper around YouTube.** Opening it starts YouTube's own activity with a link, so its window and media session both carry YouTube's package name. So the card shows Stop for both, and while YouTube plays, picking either app from the overlay just goes back to it. Opening YouTube Music again would send YouTube a new link and reload it, stopping the music.
- **Skips can take 2 seconds on the remote,** longer than Phase 1's 0.6 s, so the card holds the last song for 3 seconds, counted from when the player goes quiet.
- **A new app's window appears before it has drawn.** Closing the overlay at that moment flashed the app underneath, so it closes 0.4 s later.
- **YouTube and YouTube Music stop when they leave the screen,** and end their media session a few seconds later, so the now-playing card can't resume them. That's why Home shows the music overlay while they play (Phase 4, pulled forward).
- **None of the four dock apps ships a themed icon.** Checked every icon and banner in YouTube, YouTube Music, Crunchyroll, Prime Video, Netflix, Play Store and TV Settings, and TV Settings' overlays. Only Prime Video has an adaptive icon, with no monochrome layer, but its foreground is a plain white logo, which now stands in for one.

## Phase 3: widgets and screens

Weather, now playing, Wallpaper & style, then the full settings screen. **On the `settings` branch:** the settings panel, Wallpaper & style with custom wallpapers from the box, and the week and month dates are built. Holding OK on an app in All apps offers App info and Uninstall. **On the `dock` branch:** choosing the dock's apps and their order in settings, and Pin to dock in that menu. Still to come: the weather town search, the keep-playing apps, the cover toggle and an About row with Open-Meteo's credit. All apps was done in Phase 2. Settings includes choosing the dock's apps and their order, so the dock must show any app's icon, not just ours. Then tinted icons (see DESIGN.md "Icons"). First-run setup walks through the accessibility and notification permissions, with a check that each is really on.

**Weather is built, on the `widgets` branch.** It uses Open-Meteo: no key, free for non-commercial use. It fetches every 30 minutes for the box's network location, rounded to 2 decimals, and saves the last reading. A reading older than 3 hours hides the card. The location permission is asked once, on first launch. The town's name comes from Android's geocoder, asked again only when the rounded position changes. Still to do: Open-Meteo asks for attribution, which goes in settings' About line, and a town search for when location is off.

The location is picked in settings, never hardcoded. Use the box's own location if Phase 1 question 9 shows one is available. Otherwise search by town name with Open-Meteo's geocoding API, which is also keyless.

## Phase 4: music mode

**Started early, on the `widgets` branch:** Home while YouTube Music, Spotify or YouTube plays now shows the home screen as an overlay (DECISIONS.md). Still to do: testing the overlay with the real remote. **The idle music screen is music mode** (`screensaver` branch): the screensaver's layout over Home after a quiet minute while music plays.

Home press while music plays shows the overlay instead of switching apps. Add the idle music screen. Opening any other app closes the overlay, and the music stops, which is expected.

The home screen must be one shared UI used by both the normal activity and the overlay. Plan for that in Phase 2.

## Phase 5: updates

1. Pushing a version tag makes GitHub Actions build, sign and attach the APK to a release.
2. The launcher checks once a day and downloads a newer version.
3. It installs while the TV is idle, never during playback.

On Android 12 and up an app can update itself without a prompt if it holds `UPDATE_PACKAGES_WITHOUT_USER_ACTION` and `REQUEST_INSTALL_PACKAGES` and targets a recent enough SDK. The first install, and possibly the first update, needs approval.

- **Back up the signing key in two places.** Losing it means uninstalling and starting over.
- Verify the download's checksum and signature before installing.
- Check that the accessibility service is still on after an update.

**Google's developer verification** starts rolling out worldwide in January 2027. Apps from unregistered developers will need extra steps to install. Free hobbyist accounts cover up to 50 devices with no ID, and ADB installs aren't affected. How it treats TV boxes and silent updates wasn't confirmed, so register early and test.

## Risks

| Risk | What we do about it |
| --- | --- |
| A Google TV update breaks the Home override. Projectivy users reported this in 2026. | Keep Google's launcher as the fallback, and keep the override in one small class |
| A bad build breaks the home screen | Test on an emulator first; keep the previous APK to reinstall |
| 2 GB of RAM and video decoding underneath | No blur, wallpapers scaled to 1080p in memory, animations only on focus |
| The accessibility service turns itself off | Check on start and show a clear prompt |

## Tools

Android Studio, a TV emulator and ADB. In December 2026 the stable Compose for TV versions were `androidx.tv:tv-material:1.1.0` and `tv-foundation:1.0.0`. The `TvLazy*` layouts are deprecated, so use the normal Compose lazy layouts. Check for newer versions at setup. At setup (15 December 2026) the build used Gradle 9.9.4 and Android Gradle plugin 9.5.3, which compiles Kotlin itself. Gradle runs on Android Studio's bundled JDK (`~/android-studio/jbr`). The launcher uses Kotlin 2.5.0 and the Compose BOM 2026.12.00, which needs compiling against SDK 37.2; it still targets and requires SDK 34. It uses Compose foundation directly rather than `tv-material`, to match DESIGN.md exactly.

Decide the minimum Android version after Phase 0. One box means we can target exactly what it runs.

## References

Checked on 15 December 2026.

- Box specs: https://www.mi.com/uk/product/xiaomi-tv-box-s-3rd-gen/
- Home button on Google TV, including the Xiaomi key code: https://mustafa.net/2026/11/01/replace-google-tv-launcher-without-root/
- Small open-source key remapper to learn from: https://github.com/Forger7/tv-key
- Open-source TV launcher with a Home key service: https://github.com/Gathin23/cleanyourtv
- Volume hold problem with key filtering: https://github.com/Gathin23/cleanyourtv/pull/770
- Why audio continues under an overlay: https://applass.com/blog/play-video-with-screen-off-android
- YouTube background play is mobile only: https://support.google.com/youtubemusic/answer/6308244
- Google doesn't allow media picture-in-picture on TV: https://developer.android.com/training/tv/get-started/multitasking
- YouTube song info read on a Google TV Streamer: https://github.com/Harrypulvirenti/Fire2MQTT/issues/41
- Google TV update and Projectivy: https://www.androidauthority.com/google-tv-update-blocks-projectivy-override-3649445
- Developer verification: https://www.heise.de/en/news/Starting-January-2027-Google-expands-Android-developer-verification-worldwide-11534186.html
- Compose for TV releases: https://developer.android.com/jetpack/androidx/releases/tv
- Weather: https://open-meteo.com/en/terms
