# Decisions

## Settled

| Decision | Why |
| --- | --- |
| Name: Sofakat. Package: `app.sofakat.launcher` | A made-up word, so it can be found on Google. The package name can't change after the first install without reinstalling. |
| Build from scratch, don't fork | Existing open-source launchers are built around app grids. We'd replace most of the UI and still have to merge their updates. Projectivy's source isn't public. |
| Kotlin with Compose for TV | Native, light enough for the box, and Material 3 is built in. |
| Match the mockup's look | Approved on the first version. |
| Big stacked clock stays | Better than empty space. |
| Dock: YouTube, YouTube Music, Crunchyroll, Prime Video, then All apps and settings | These are the apps in use. Wide pills keep a short dock from looking empty. They're the defaults: the apps and their order can be changed in settings. |
| Sofakat has its own screensaver, switched on in its settings | Emil's call. Android runs one screensaver at a time, so it replaces Google's Ambient mode; switching it off puts back what was there. Its layout is also the idle music screen (music mode). Not interactive: the first key press ends it, as with Google's. |
| Sofakat's settings set when the screensaver starts | That's Android's screen timeout, shared with any screensaver. Changing it, and choosing the screensaver, uses the secure-settings permission from INSTALL.md step 6. |
| Music on Home keeps the screen awake and shows music mode after a minute | Tested: Android's screensaver opens as a screen of its own, which sends YouTube to the background and pauses the music, and it ends up hidden behind the overlay. Music mode is drawn inside the home screen instead, so nothing changes underneath. Automatic rather than a button, Emil's call. |
| The screensaver can change wallpaper; the home screen doesn't | A home screen that changes colour under you feels unsettled. |
| The idle music screen is music mode, the screensaver's layout | Replaces the earlier plan for a larger card over the clock and wallpaper. Emil's call after trying it: one look for both. |
| Weather can use a town picked by name instead of the box's location | For when location is off or wrong. Open-Meteo's geocoding needs no key, like the forecast. |
| Which apps keep playing behind Home is a setting | YouTube Music, Spotify and YouTube by default. Any app can be added, for players that aren't on the list. |
| The dock holds at most 7 apps | With more, the dock wouldn't fit across the screen once a focused pill opens to show its name. |
| Day indicator under the clock by default | Emil's pick. Week strip and month grid are options in settings. They go under the clock because a month grid in the top-right would be too small to read. |
| Public holidays are dots on the week and month options | Built in, so there's no account to link. |
| Solid cards, no blur | Performance. |
| Launcher settings live in the launcher | Third-party apps can't add pages to Android's settings. Ours has one row that opens Android's settings. |
| No burn-in protection | The TV is a QLED Mini LED, which doesn't have OLED-style burn-in. |
| Google's launcher stays installed | It's the fallback if ours crashes. |
| Min and target SDK 34 (Android 14) | Phase 0 showed the box runs Android 14, and there's only one box. |
| Now playing follows any app's media session, not just YouTube Music | Spotify and others work for free. If an ordinary YouTube video shows up there, that's fine: desktop media widgets do the same. |
| One Settings icon in the dock, in place of the palette icon | It opens the full launcher settings screen; Wallpaper & style becomes part of it. The mockup still shows the palette icon and the smaller panel. |
| Selecting the Wi-Fi icon opens Android's network settings | Quicker than going through the settings screen. |
| The status pill shows real connections | Emil's call: two fixed icons for one Wi-Fi setting didn't make sense. Bluetooth only shows while sound goes to it, read from Android's sound outputs, which needs no permission. The box has no Bluetooth settings page apps can open. |
| An app's own themed icon wins over ours | Ours only fill in for apps without one. In December 2026 none of the four dock apps had one. |
| App icons are the real logos in one colour | Emil's call: the placeholder symbols were hard to recognise. Taken from Simple Icons (CC0). It has no Amazon logos, so Prime Video's comes from the single-colour foreground of its own icon. |
| Install release builds on the box, not debug builds | Compose runs about 2.5 times slower in a debug build, which looked like lag. |
| Home over music shows the overlay only for YouTube Music, Spotify and YouTube | Apps on the box stop when they leave the screen, so the overlay keeps them playing. For films and series that makes no sense, so Prime Video, Netflix and the rest get the normal home screen. These three are defaults: settings will let you add others, such as VLC for podcasts. YouTube is a compromise, since it's often music videos: over YouTube the card adds a Stop button, which pauses it and goes to the normal home screen. YouTube Music plays under YouTube's name, so it gets Stop too. |
| The now-playing card shows the cassette, with the album cover tinted behind the card | Emil's pick from the mockups (cassette, tape deck, record and tinted cover). Real covers bring their own colours and clashed. Tinted in two close palette colours they stay recognisable, keep the text readable without blur, and match the screen. It can be turned off in settings. |
| Stop sits apart from Previous, Play and Next | It ends playback and leaves the overlay, unlike the others, so it shouldn't be one stray press of Right away. |
| Sofakat repairs its own Home service when it can | Force-closing it switches the service off. With WRITE_SECURE_SETTINGS, granted once over adb, it switches itself back on. Optional, see INSTALL.md. |
| Weather sits below the music card | Widgets never move, so the eye always finds them in the same place. With weather at the bottom, a lone weather card sits anchored near the dock instead of floating mid-screen, and music appears above it. |
| Custom wallpapers are picked from pictures already on the box | Getting a picture onto the box is up to the user (LocalSend, a USB stick, a file manager), like Projectivy. Sofakat lists the box's pictures in its own D-pad grid, since this Google TV has no working file picker. Asks once for access to pictures. |
| Custom wallpapers get colour schemes made on the box | The same method as palettes.json (Material colour utilities, dark tonal spot, standard contrast), using MaterialKolor's Kotlin port of Google's library (MIT, upstream Apache 2.0). |
| Date has an Off option | Every widget can be hidden the same way. |
| Sofakat asks for location once, on first launch | The weather works straight away with the box's own location. After a no it doesn't ask again; settings will offer a town search instead. |
| Weather location is chosen in settings, never hardcoded | Find it automatically if the box can give a location (Phase 1 checks this), otherwise search for a town by name. Either way it can be changed. |

## Rejected

| Idea | Why |
| --- | --- |
| Continue watching | Apps lose the position anyway |
| New episodes widget | Needs a list kept by hand; release days are already memorised |
| Sleep timer | Wouldn't be used |
| Idea card, photo frame | Mocked up, not picked |
| Desk cat | Dropped for now. Could return as an off-by-default option. Art is in `assets/later/` |

## Open questions for Emil

1. Public or private GitHub repo? A public repo makes the updater simpler, because it needs no access token on the box.
