# Decisions

## Settled

| Decision | Why |
| --- | --- |
| Name: Sofakat. Package: `app.sofakat.launcher` | A made-up word, so it can be found on Google. The package name can't change after the first install without reinstalling. |
| Build from scratch, don't fork | Existing open-source launchers are built around app grids. We'd replace most of the UI and still have to merge their updates. Projectivy's source isn't public. |
| Kotlin with Compose for TV | Native, light enough for the box, and Material 3 is built in. |
| Match the mockup's look | Approved on the first version. |
| Big stacked clock stays | Better than empty space. |
| Dock: YouTube, YouTube Music, Crunchyroll, Prime Video, then All apps and settings | These are the apps in use. Wide pills keep a short dock from looking empty. |
| Day indicator under the clock by default | Emil's pick. Week strip and month grid are options in settings. They go under the clock because a month grid in the top-right would be too small to read. |
| Public holidays are dots on the week and month options | Built in, so there's no account to link. |
| Solid cards, no blur | Performance. |
| Launcher settings live in the launcher | Third-party apps can't add pages to Android's settings. Ours has one row that opens Android's settings. |
| No burn-in protection | The TV is a QLED Mini LED, which doesn't have OLED-style burn-in. |
| Google's launcher stays installed | It's the fallback if ours crashes. |
| Min and target SDK 34 (Android 14) | Phase 0 showed the box runs Android 14, and there's only one box. |

## Rejected

| Idea | Why |
| --- | --- |
| Continue watching | Apps lose the position anyway |
| New episodes widget | Needs a list kept by hand; release days are already memorised |
| Sleep timer | Wouldn't be used |
| Idea card, photo frame | Mocked up, not picked |
| Desk cat | Dropped for now. Could return as an off-by-default option. Art is in `assets/later/` |

## Proposed, not confirmed

1. **One Settings icon in the dock** in place of the palette icon, opening a full launcher settings screen. The mockup still shows the palette icon and the smaller Wallpaper & style panel.
2. **Wi-Fi icon opens network settings** when selected.

## Open questions for Emil

1. Public or private GitHub repo? A public repo makes the updater simpler, because it needs no access token on the box.
2. Which town to use for weather.
