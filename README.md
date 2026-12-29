# Glass Home + Wireless CarPlay

A Nippon Android car stereo (Allwinner T3, Android 8.1, 1024×600) with a new home screen, wireless CarPlay, and its preinstalled cloud service and bloatware turned off. No dongle and no root.

| Glass Home | Wireless CarPlay |
|---|---|
| ![Glass Home with the radio playing](screenshots/home-radio-playing.png) | ![Spotify in CarPlay on the stereo](carplay-screenshots/2-carplay-spotify.png) |

- **Wireless CarPlay:** runs through [CarLink](https://github.com/F-e-n-y-x/CarLink), an open-source app, after DiPlay and ZLink failed on this stereo. See [how it was set up](CARPLAY.md).
- **Android Auto:** CarLink supports it too, but it has not been tried on this stereo.
- **Glass Home:** a light home screen built for this stereo, with a CarPlay button that opens CarLink.
- **Privacy:** found and turned off a preinstalled cloud service that kept an unencrypted connection to an outside server. See [what was found](#privacy-and-bloatware).
- **Less bloatware:** nine preinstalled apps disabled, all reversible. Available memory went from about 1.15 GB to 1.4 GB.

## Glass Home

- **Home:** speed, radio / Bluetooth / music controls, CarPlay (opens CarLink), and shortcuts to Apps, YouTube, Sound and Settings.
- **Radio buttons:** tap previous or next for saved stations; press and hold to seek.
- **Apps page:** press and hold an app for its info or to uninstall it.
- **Permissions:** location only, for the speed display. No internet access.

The audio controls use the stereo maker's own interfaces, so they only work on this kind of unit.

## Privacy and bloatware

### The preinstalled cloud service

The stereo came with `com.tw.core`, a system app that starts with the stereo and connects to DoFun / Cardoor, the company behind the original home screen.

**Seen on this stereo**

- An open, unencrypted MQTT connection to port 1883 on an Alibaba Cloud address, matching `mqtt.car.dofuncar.com` in the app. It closed when the app was turned off.
- Code that can upload GPS tracks, the list of installed apps and logs, and install apps.
- The original home screen (`com.dofun.variety`) read GPS every second and is set to use DoFun's theme server over plain HTTP.

**Not known**

- What was actually sent. The traffic was not captured, so the upload code is a capability, not proof that data was uploaded. System apps together sent only about 0.01 MB on the day it was checked.
- Which country the server is in.
- Whether `com.tw.coreservice`, a related app that is still running, contacts DoFun. Its code includes their server addresses.

The service was turned off and stayed off after a restart. Glass Home has no internet access.

### What was disabled

Nothing was deleted. `undo-debloat.sh` turns all nine back on.

| App | Why |
|---|---|
| `com.tw.core` | The cloud service above |
| `com.dofun.variety` | Original home screen, replaced by Glass Home |
| `com.abupdate.fota_demo_iot` | Firmware updater, always running. You stop getting updates through it |
| `com.alensw.PicFolder` | QuickPic photo viewer, about 20 MB in the background |
| `com.android.printspooler`, `com.android.printservice.recommendation` | Printing, not needed in a car |
| `com.google.android.ims`, `com.google.android.partnersetup` | Carrier Services and Google Partner Setup |
| `com.android.dreams.basic` | Basic screensaver |

Most of the gain appeared after replacing the home screen and restarting; disabling the seven smaller apps alone barely changed the memory. The figures were taken while parked and vary with what is open.

Don't copy this list blindly to another stereo. The other `com.tw.*` apps were left alone because they run the radio, Bluetooth, steering wheel keys and reverse camera.

## Screenshots

| Home | Apps |
|---|---|
| ![Home screen](screenshots/home.png) | ![Apps page](carplay-screenshots/4-stereo-apps-screen.png) |

| CarPlay home | CarLink connecting |
|---|---|
| ![CarPlay home screen, map blurred](carplay-screenshots/1-carplay-home-map-blurred.png) | ![CarLink connecting](carplay-screenshots/3-carlink-connecting.png) |

## Folders

| Path | What it is |
|---|---|
| `CARPLAY.md` | How wireless CarPlay was set up |
| `launcher/` | The app's source and build script |
| `design/` | Design mock-ups; `glass.html` is the one that was built |
| `screenshots/` | Glass Home on the stereo |
| `carplay-screenshots/` | CarPlay, CarLink and the Apps page on the stereo |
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

The signing key and its password are in `launcher/.private/`, so a build from this repository installs as an update over the current app. They are public, so a matching signature does not prove who built an app: only install versions you built yourself or got from `release/` here.

## Undo

Both scripts need adb and take the stereo's address as an optional first argument. They have not been run yet.

Turn the original home screen back on before uninstalling Glass Home, or the stereo will have no home screen.
