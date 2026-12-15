# Installing Sofakat

Sofakat sits on top of Google TV rather than replacing it. Google TV's own home stays installed as the fallback.

Steps 1 to 3 need only the remote. Step 4 needs a computer once, and is optional. The first-run setup screen (Phase 3) will open each settings screen for you and check it worked. Until then, use the menus below. The screens exist on the Xiaomi box, but the menu names are Google TV's usual ones and haven't been checked by hand yet. Other boxes may name them slightly differently.

## 1. Install the APK

Download `Sofakat.apk` on the TV with an app that can install files, such as Downloader, a file manager or LocalSend. The first time, Android asks to allow installs from that app (Settings → Apps → Security & restrictions → Unknown sources). Allow it, then open the APK.

## 2. Switch on the Home service

Settings → System → Accessibility → Sofakat → On.

This is what makes the Home button open Sofakat. Android warns that the app can see what you do on screen. Sofakat only uses it to see the Home button and to notice Google TV's home appearing. It reads nothing else.

## 3. Allow notification access

Settings → Privacy → Special app access → Notification access → Sofakat → Allow.

Android only lets apps with notification access see what's playing, for the now-playing card. Sofakat ignores the notifications themselves.

## 4. Allow location, for the weather

The first time Sofakat opens, Android asks whether it may use the TV's location. Choose Allow. Sofakat sends only a rough position, to about a kilometre, to Open-Meteo for the weather.

If you said no, it won't ask again. Allow it later in Settings → Apps → Sofakat → Permissions → Location. Without it the weather card stays empty.

## 5. Your own wallpapers

Send a picture to the TV (LocalSend works well) or plug in a USB stick with pictures on it. Then Settings → Wallpaper & style → From this box. The first time, Android asks whether Sofakat may see the pictures on the box: choose Allow.

## 6. Optional: let Sofakat repair itself, and use its screensaver

If Sofakat is force-closed, Android switches its Home service off, and Home goes to Google TV until step 2 is done again. With this permission Sofakat switches it back on by itself within a few seconds. The same permission lets Settings → Screensaver make Sofakat the screensaver and set when it starts. Google TV's own settings may not list other apps' screensavers.

Android only grants this permission to system apps or over adb, so it needs a computer once. Turn on developer options and wireless debugging on the TV, connect with `adb`, then run:

```
adb shell pm grant app.sofakat.launcher android.permission.WRITE_SECURE_SETTINGS
```

## Going back to Google TV or Projectivy

Switch off Sofakat in step 2's menu, or uninstall it. To use Projectivy again, switch on its accessibility service the same way.

## For testing over adb

Steps 2 and 3 can also be done from a computer:

```
adb shell settings put secure enabled_accessibility_services app.sofakat.launcher/.HomeKeyService
adb shell cmd notification allow_listener app.sofakat.launcher/app.sofakat.launcher.media.MediaListener
```

Writing `enabled_accessibility_services` replaces the whole list, so other apps' services in it are switched off.
