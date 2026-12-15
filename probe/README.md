# Sofakat probe (Phase 1 test app)

A throwaway app that answers the nine questions in `docs/PLAN.md`, Phase 1. Package `app.sofakat.probe`, so it never touches the launcher's package name.

- **Key service:** an accessibility service. It logs every remote key and shows the test screen on Home (`KEYCODE_HOME` or `KEYCODE_ALL_APPS`).
- **Test screen:** a full-screen accessibility overlay. It has buttons for the input mode, background, music controls, opening apps and opening settings pages, plus now playing and a live log. Back or **Hide** closes it.
- **Notification listener:** only there so Android lets us read the active media session.

Everything is logged to logcat (tag `SofakatProbe`) and to `files/probe.log` on the box.

## Install and switch on

```
export JAVA_HOME=~/android-studio/jbr   # the system Java has no compiler
./gradlew :probe:installDebug
```

Projectivy's accessibility service is currently the only one on. Writing the setting replaces the whole list, so this turns Projectivy's Home override off while we test:

```
adb shell settings put secure enabled_accessibility_services app.sofakat.probe/.ProbeAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell cmd notification allow_listener app.sofakat.probe/.ProbeNotificationListener
```

Open "Sofakat Probe" from the apps list to check both show as on.

## Undo (also the way out if Home misbehaves)

```
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell cmd notification disallow_listener app.sofakat.probe/.ProbeNotificationListener
```

Google TV's own launcher is never touched.

## Running the tests

| # | How |
| --- | --- |
| 1 | Press Home on the real remote from a few apps. The log shows the key code, and Google TV's home shouldn't appear |
| 2 | Play music in YouTube Music, press Home, leave the screen up for 30 minutes. "Screen up for" counts the time |
| 3 | With music playing, move around with the D-pad in both input modes (the **Input** button switches) |
| 4 | Check title, artist and time update. Try Previous, Play / pause and Next |
| 5 | **Crunchyroll** should open it and close our screen |
| 6 | Watch the focus animation with a video playing underneath, in both background modes |
| 7 | Restart the box, then press Home without opening the probe |
| 8 | Try each **Open settings** button. The log says what opened or why it failed |
| 9 | On the probe's own screen, press **Check location** and allow it. The log says whether a location came back, how accurate and how old, but never the coordinates |

Also hold volume up and down: the log should show `repeat` counts and the volume should keep changing.

## Reading the log

```
adb shell run-as app.sofakat.probe cat files/probe.log > probe.log
adb logcat -s SofakatProbe
```
