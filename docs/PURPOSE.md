# Purpose

## The problem

The box is a Xiaomi TV Box, believed to be the TV Box S (3rd Gen), bought in 2025. Google TV's home screen is full of ads. Projectivy Launcher fixes that, but it looks like a cheap media box.

## What we're building

Sofakat is a launcher: an app that registers as a home screen, lists installed apps and opens them. It should look like Material You on a Pixel, with stylised wallpapers instead of stock nature photos.

It needs to:

1. Open when Home is pressed and when the box starts.
2. Show a large clock, the day, weather, now playing, and a dock with a few apps.
3. Take its colours from the wallpaper.
4. Let YouTube Music keep playing while the home screen is showing.
5. Update itself from GitHub builds with little effort.

Point 4 matters because music on the TV currently means putting on a background music video: the YouTube Music screen is dull, and leaving it stops the music.

## Who it's for

One person, one box. It's sideloaded, not published on the Play Store.

## Not doing

- Rows of tiles, recommendations or ads
- A "continue watching" row. The apps get the position wrong, so it's easier to open the app
- New-episode or sleep-timer widgets
- Managing or changing other apps
- Phone or tablet support
