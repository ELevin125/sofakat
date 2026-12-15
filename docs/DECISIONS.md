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
| An app's own themed icon wins over ours | Ours only fill in for apps without one. In December 2026 none of the four dock apps had one. |
| App icons are the real logos in one colour | Emil's call: the placeholder symbols were hard to recognise. Taken from Simple Icons (CC0). It has no Amazon logos, so Prime Video's comes from the single-colour foreground of its own icon. |
| Install release builds on the box, not debug builds | Compose runs about 2.5 times slower in a debug build, which looked like lag. |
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
2. Pressing Home while an ordinary YouTube video plays: show the overlay (the video's sound carries on underneath) or leave the app as usual? Decide after Phase 1.
