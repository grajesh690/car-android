# Glass Home

A light home screen for a Nippon Android car stereo (Allwinner T3, Android 8.1, 1024×600), plus scripts to undo the clean-up done on it.

- **Home:** speed, radio / Bluetooth / music controls, CarPlay (opens CarLink), and shortcuts to Apps, YouTube, Sound and Settings.
- **Radio buttons:** tap previous or next for saved stations; press and hold to seek.
- **Apps page:** press and hold an app for its info or to uninstall it.
- **Permissions:** location only, for the speed display. No internet access.

The audio controls use the stereo maker's own interfaces, so they only work on this kind of unit.

## Folders

| Path | What it is |
|---|---|
| `launcher/` | The app's source and build script |
| `design/` | Design mock-ups; `glass.html` is the one that was built |
| `carplay-screenshots/` | Pictures from the stereo |
| `release/` | The built app, ready to install |
| `audit/` | App and process lists from the stereo before and after each change |
| `restore-old-home.sh` | Turns the original home screen back on and makes it the default |
| `undo-debloat.sh` | Turns every disabled app back on, including the cloud service |

## Build and install

Needs a JDK and the Android SDK (build-tools 34.0.0, platform android-27) in `~/Library/Android/sdk`.

```bash
cd launcher && ./build.sh
adb connect <stereo-ip>:5555
adb -s <stereo-ip>:5555 install -r build/glass-home.apk
```

`./build.sh trial` builds a version that can't be set as the home screen.

The signing key is in `launcher/.private/`, which is not in this repository. Without it the build script makes a new key, and an app signed with a new key can't be installed as an update over the current one.

## Undo

Both scripts need adb and take the stereo's address as an optional first argument. They have not been run yet.

Turn the original home screen back on before uninstalling Glass Home, or the stereo will have no home screen.
