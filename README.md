# Minimal

A small, no-nonsense home launcher for GrapheneOS on Pixel (Android 15/16). OLED black, optional Web Apps, no Google Play Services, no analytics.

Package ID: `io.github.pocketkitapps.minimal`

## Features

- Registers as a Home app (`HOME` + `DEFAULT`)
- **Home**: live clock, date, battery, a scrollable pinned-apps list, and an optional vertical-swipe productivity tile anchored at the bottom
- Landscape dock mode with a two-column Home layout
- **Apps**: alphabetical tray, search, pin / App Info / Uninstall
- **Web Apps** (optional): alphabetical list of hub-synced and manually added apps; add any web app by name and URL, or import a hub page
- Long-press a web app to hide it; restore hidden apps from Settings
- Swipe left or right between the visible tabs, or tap the bottom tab bar
- Web app icons are fetched from each app's own site, cached locally, and shown in monochrome
- Opens web apps full-screen in their own Recents window by default, with an Open in browser fallback
- Optional on-device notification badges on Home and Apps after Notification Access is granted
- Settings: show or hide the Web Apps tab, open web apps full-screen, back up hub web app data, hide the system status bar, toggle the Home clock header and battery, allow landscape, keep the screen on while charging in landscape, enable and reorder Home tiles, choose notification badges, set an optional hub URL, and unhide hidden web apps

## GrapheneOS setup

1. Copy `minimal-launcher.apk` to the phone.
2. Install it (allow installs from the file manager or browser you use).
3. Open **Settings → Apps → Default apps → Home app** and choose **Minimal**.

Back on Home does nothing. Back on Web Apps, Apps, or Settings returns to Home.

## Optional Web Apps tab

The Web Apps tab starts in manual mode: the hub URL is empty, and you can add any individual web apps you want.

To import a list:

1. Open the gear icon on the right end of the bottom bar.
2. Leave **Show Web Apps tab** on, or turn it off to keep only **Home** and **Apps**.
3. Paste any hub URL, or tap **Use Pocket Kit Apps hub** to fill `https://pocket-kit-apps.github.io/`. The preset is optional and never applied automatically.
4. Save, then refresh the Web Apps tab.

Minimal can read both common hub formats:

- links such as `<a class="app" href="/notes/"><b>Notes</b><span>Quick notes</span></a>`
- card pages that pair an app link with a separate **Source code** link (those source links are skipped)

The imported list is cached so the tab opens instantly and still works offline.

## Permissions

- `INTERNET` — refresh an optional hub URL, fetch web app icons, and open web apps full-screen
- Optional Notification Access — only if you turn on Dot or Count badges; everything stays on-device
- Optional timer notifications and vibration — only when a Pomodoro or Quick timer finishes
- `RECEIVE_BOOT_COMPLETED` — reschedule a running timer after reboot
- `<queries>` for launchable apps and https links

## Build from source

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew test assembleRelease
```

The release APK is `app/build/outputs/apk/release/app-release.apk`. Sign it with your own keystore before sideloading a build you distribute.

## License

MIT. See [LICENSE](LICENSE). Copyright (c) 2026 Pocket Kit Apps contributors.
