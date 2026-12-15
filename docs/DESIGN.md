# Design

Screenshots are in `../screenshots`. The clickable version is `../mockup/index.html`.

## Units

The mockup is 1920 x 1080 px. Android TV normally lays out a 1080p UI at 960 x 540 dp, so **divide every px value here by 2 to get dp or sp**. Check the box's real density in Phase 0. Everything stays at least 96 px from the sides and 54 px from the top and bottom.

## Home screen

| Element | Position and size (px) | Details |
| --- | --- | --- |
| Wallpaper | Full screen, crop to fill | No scrim |
| Clock | Left 96, top 68 | Hours over minutes. 248 px, weight 800, line height 0.82, letter spacing -0.04 em. Colour `onPrimaryContainer` |
| Date | Centred under the clock, 30 below it | Day indicator by default, with week and month as options. See below |
| Status pill | Right 96, top 68, height 60 | How the box is online: Wi-Fi, a cable, or Wi-Fi crossed out when offline. Bluetooth joins it only while headphones or a speaker play the sound. Radius 30. Focusable as one item; opens Android's network settings |
| Weather | Left 1424, top 626, 400 x 244 | Radius 48, padding 26 top, 24 right and bottom, 32 left. The town in 25 px medium (from Android's geocoder; the line stays when it's unknown), temperature 88 px bold, two 25 px lines (condition, then "14° to 27°"), an 84 px icon on a 132 px scallop. Hidden with no location or no reading in the last 3 hours |
| Now playing | Left 1424, top 336, 400 x 270 | Radius 48. 92 px art with radius 28, title 30 px bold, artist 25 px, wavy progress, three controls. YouTube adds Stop, set apart at the right end after a 3 x 40 px divider at 30%, with its icon at 70% until focused. Then all three small buttons are 80 px wide, with 8 px between buttons, and the row reaches 12 px into the card's padding on each side to fit. The art is always the cassette on `tertiary`. Stop hides the card at once, before the normal home screen has taken over. The card fades and shrinks slightly in and out (220 ms in, 180 ms out). The album cover, when there is one, fills the card behind everything, turned grey then painted from `secondaryContainer` (darkest) to 18% of the way to `onSecondaryContainer` (lightest) |
| Dock | Centred, bottom 54, height 136 | Radius 68, side padding 22, gap 18 |

If a widget is off or has nothing to show, leave its space empty. Don't move the others. Weather sits at the bottom, 20 above the dock, so on its own it's anchored rather than floating; now playing appears above it. The screenshots still show the old order, with music at the bottom.

### Date

- **Day indicator (default):** a pill, height 60, radius 30, `surfaceContainer`. A 46 px `primary` circle with the date in 24 px bold, then the day name in 28 px medium. Padding 8 left, 28 right, gap 14.
- **Week strip (option):** 356 wide, radius 44, padding 14 top, 24 sides, 18 bottom. Monday first. A row of day letters, then dates.
- **Month (option):** 356 wide, radius 48, padding 22 top, 24 sides, 20 bottom. Month name and year, day letters, then five or six rows.
- Week and month use 44 px cells and 24 px text. Today is a filled `primary` square with radius 16. Past days use `onSurfaceVariant`.
- South African public holidays get an 8 px `tertiary` dot. When a holiday falls on a Sunday, the Monday is also a holiday. Good Friday and Family Day move with Easter, so calculate them.
- Six-row months must still clear the dock.

### Dock

- App pills are 132 x 96 with radius 48. The focused pill grows to fit its name (32 px bold, 50 px icon, 18 px gap), its radius drops to 34, and it turns `primary`.
- A 3 x 56 px divider separates apps from the two tool buttons, which are 96 x 96: All apps, then Settings (`settings` icon). The mockup's palette icon is out of date.
- On load, focus starts on the last app used, or YouTube Music the first time.

## Other screens

**All apps.** Wallpaper dims under a 62% `surfaceContainer` layer. The sheet is inset 96 at the sides and 54 at the bottom, with radius 72 and padding 52 top, 64 elsewhere. Seven columns of 148 px circles with 28 px labels, 56 px between rows. The focused circle becomes a rounded square (radius 46), scales to 1.14 and turns `primary`.

**App menu.** Holding OK on an app in All apps opens a card in the middle of the screen, over a 55% black layer. Same style as the settings panel (860 wide, radius 72): the app's name, then rows for App info (Android's page with force stop, clear cache and permissions) and Uninstall. Uninstall only shows for apps the user installed. Pin to dock joins it when the dock can be changed. Back or a choice closes it, and focus goes back to the app. The OK press that opened it is ignored until OK is pressed again, so letting go doesn't pick App info.

**Settings panel.** The dock's Settings button opens it in the dock's place. Panel 860 wide, left 480, bottom 54, radius 72, `surfaceContainer`, padding 40 top, 36 sides and bottom. A title in 46 px bold `onPrimaryContainer` and a Done pill on every page. The first page lists rows, scrolling with focus once they pass 744 px: Wallpaper & style, Dock, Screensaver, Weather, Music, Hidden apps, Android settings, then About ("Sofakat 1.0 · Weather data by Open-Meteo.com", which Open-Meteo's free use asks for). Back goes up a page, then closes. Focus can't leave the panel.

Everything selectable keeps an 8 px gap around it for a 6 px ring: `onSurface` when focused, `primary` when selected and not focused.

**Wallpaper & style.** A page of the settings panel. Wallpaper thumbnails (362 x 204, radius 36, a tick on the one in use) scroll sideways: the two built-in ones, the user's own pictures, then a "From this box" tile. Four colour options from the wallpaper (primary on top, `secondaryContainer` and `tertiary` below). Then a tile per widget, 2 x 2: Clock, Weather and Now playing switch On and Off; Date steps through Day, Week, Month and Off. On tiles are `primary`, off ones `surfaceContainerHighest`. Changes apply immediately behind the panel. Clock off keeps its space, so the date doesn't move.

**From this box.** Pictures already on the box, including a USB stick's, newest first, three across. Choosing one crops it to fill the screen, keeps a copy, makes four colour schemes from it the way the built-in ones were made, and goes back to Wallpaper & style. Holding OK on one of the user's pictures there offers to remove it; the original stays on the box.

**Dock page.** A row in the settings panel's first page ("Dock", with how many apps) opens it. The dock's apps as tiles (192 x 204, radius 36, `surfaceContainerHighest`) in dock order, scrolling sideways, then an "Add an app" tile. OK picks an app up (it turns `primary`), Left and Right move it, OK puts it down. Holding OK offers to take it off the dock. A line under the row says which keys do what. At most 7 apps, so the dock still fits with one open; when full, the Add tile goes. "Add an app" opens a page of the installed apps not on the dock, four across, and picking one adds it to the end. In All apps, the hold menu also has Pin to dock or Unpin from dock; with the dock full, Pin to dock opens the dock page instead.

**Screensaver.** Sofakat's own screensaver, used in place of Google's Ambient mode when switched on. The wallpaper starts exactly as Home shows it and zooms in over four seconds, then keeps slowly zooming (1.07 to 1.12) and panning 80 px back and forth over six minutes, under a shade that darkens the bottom 600 px. Bottom left: the time on one line (232 px, weight 800, `onPrimaryContainer`), then the date ("Tuesday 15 December", 44 px) and the weather (icon in `tertiary`, temperature and condition). Bottom right, only while music plays: a card like the home now-playing card, without controls. It has the album cover in duotone behind the cassette tile, title and artist, on `secondaryContainer`, and the cover crossfades when the song changes. Both float up 80 px into place as they fade in, then step a little every three minutes, so nothing stays on the same pixels. The song stays up through the gap between songs, and goes ten seconds after the music stops. If wallpaper changing is on, it crossfades to the next wallpaper over two seconds; the chosen wallpaper keeps the chosen colour, the others use their default. Nothing can be selected: any key ends it.

**Music mode.** The same screen, drawn over the home screen while music plays there (the overlay or the home activity), after one minute with no key pressed. Everything on the home screen but the wallpaper sinks 120 px and fades out (0.7 s), then the screensaver takes over the same picture and zooms in. It always shows the song, whatever the Now playing switch says. Any key fades it out while the home screen rises back, does nothing else, and leaves focus where it was. If the music stops for more than ten seconds it goes back to the home screen.

**Screensaver page.** A row in the settings panel's first page ("Screensaver", "On, after 10 min" or "Off"). Six tiles, two per row, like Wallpaper & style: Sofakat screensaver (On/Off), Starts after (1, 5, 10, 15 or 30 min, or 1 hour), Change wallpaper (Off, or every 1, 5, 15 or 30 min or 1 hour), Clock, Weather and Now playing. Underneath: a Preview button, which shows the screensaver over Home until a key is pressed (the same way as music mode, since Android doesn't let apps start a screensaver), and a line that explains anything that didn't work.

**Weather page.** Two tiles: Box's location (On, or "Off, using a town") and Show town (the town's name, or Off, which leaves the card's town line empty). Under them a search box ("Search for a town") with a Search pill. Moving onto the box doesn't bring up the keyboard; OK does, and its search key searches. Open-Meteo's geocoding gives up to five towns as rows (name, then province and country), three visible at a time; picking one uses it for the weather straight away. Turning Box's location back on drops the town, if location access is allowed.

**Music page.** An Album cover tile ("Behind the card" or Off), for the home card and the screensaver's. Then "Keep playing behind Home (picked apps)" and every app four across, as in Add to the dock; picked apps turn `primary`. Picking YouTube Music also keeps YouTube playing, since it plays under YouTube's name.

**Hidden apps page.** "Picked apps are hidden from All apps", then the same grid. Hidden apps still open from the dock.

**Still to come in settings:** check for updates (Phase 5).

## Colour

Dark Material 3 only. `assets/colors/palettes.json` has four ready-made schemes per wallpaper and marks the default.

| Use | Role |
| --- | --- |
| Dock, date, weather, sheets | `surfaceContainer` |
| Pills, music card, app circles | `secondaryContainer`, with `onSecondaryContainer` on top |
| Focus, today, play button, progress | `primary`, with `onPrimary` on top |
| Clock, temperature, headings | `onPrimaryContainer` |
| Album art placeholder, holiday dots | `tertiary`, with `onTertiary` on top |
| Weather scallop | `tertiaryContainer`, icon in `tertiary` |
| Off toggles, divider | `surfaceContainerHighest` |
| Secondary text | `onSurfaceVariant` |

For wallpapers added later, generate schemes on the box with a Material colour library (tonal spot, dark, standard contrast). Quantize a small copy, about 128 px wide. The supplied palettes were extracted just before a last touch-up of the rainy desk art, so a fresh extraction may differ slightly. Use the JSON values for the two supplied wallpapers.

## Type

Google Sans Flex, in `assets/fonts` (Latin characters, weights 1 to 1000, OFL licence). Use the full version from Google Fonts if song titles need other scripts, or let Android fall back to its own font. Song titles often will, so test with Japanese text.

## Shapes and motion

- **Scallop:** nine lobes. In a 100-unit box centred on zero, radius = 45 + 3.6 x cos(9 x angle). Used for weather, play button and large album art.
- **Wavy progress:** 6 px stroke, amplitude 6 px, wavelength about 35 px. The wave travels while playing and goes flat when paused. A 28 px tall playhead marks the position, with a small gap on each side. The bar can be selected: the playhead shrinks into a 20 px knob, the gaps either side widen to clear it, and Left and Right jump 10 seconds. Remaining time is a straight line at 30% opacity. Newer Material 3 versions include a wavy progress indicator, so check before drawing one.
- **Focus changes:** width and corner radius over 260 ms, colour and scale over 220 ms. Never move the layout around a focused item apart from the dock pill.
- **Respect Android's "remove animations" setting.**

## Icons

`assets/icons/android` has vector drawables and `assets/icons/svg` the same set as SVG. App icons are the brands' own logos in one colour, from Simple Icons (see `assets/icons/LOGOS.md`). Everything else is our own symbols. The weather icons are filled, with the second shape (sun, moon, back cloud, rain) at 55% opacity: clear and partly cloudy by day and by night, cloudy, fog, drizzle, rain, snow and storm.

Most TV apps ship a wide banner instead of a themed icon. Use the app's monochrome icon if it has one. Failing that, use the foreground layer of its adaptive icon if that's a single colour, as Prime Video's is. Then one of ours, then its normal icon inside the circle, then its first letter.

**Planned: tinted icons.** A normal full-colour icon stands out against the themed ones. Turn it grey, flatten it to a few tones, then colour it with the palette so it blends in, as Pixel phones do for apps without a themed icon. Try it on the real icons before deciding how strongly to flatten.

## App icon

A cat on a couch in front of the setting sun, in `assets/app-icon`. The `res/` folder can be copied straight into the Android project. It has an adaptive icon with a themed (monochrome) version, and the 320 x 180 banner that Android TV shows in app rows. Set the banner with `android:banner` in the manifest.

## Wallpapers

Two original scenes at 2560 x 1440, drawn for this project: `dusk-coast.jpg` and `rainy-desk.jpg`. The SVGs and scripts that made them are in `source/`. For new ones, keep the left 25%, the right 25% and the bottom 20% calm, because the UI sits there.
