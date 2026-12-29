# Wireless CarPlay on this stereo

Wireless CarPlay works on this Nippon stereo (Allwinner T3, Android 8.1) with no dongle and no root, using [CarLink](https://github.com/F-e-n-y-x/CarLink), an open-source app by F-e-n-y-x. CarLink is not part of this repository; get it from its own releases page.

![Spotify in CarPlay on the stereo](carplay-screenshots/2-carplay-spotify.png)

## Why other apps failed

The stereo has two Bluetooth systems. Android's own never finishes turning on. Phones pair with a separate module that the stereo maker controls.

| App | Result here |
|---|---|
| DiPlay (wireless) | Needs Android's own Bluetooth, so it can't reach the phone |
| ZLink | Opens, but reports that no Apple authentication (MFi) chip was found |
| CarLink 1.1.0 | Works: it talks to the phone through the maker's Bluetooth module |

## Setup

1. Uninstall ZLink if it is there; it can compete for the Bluetooth module. Install CarLink and allow location.
2. Deny the prompt to make the "tablet" visible for 300 seconds. It is for Android's own Bluetooth. Tap **Skip to Home**.
3. Check that CarLink shows **Bluetooth: Module**.
4. Under **Network**, choose **Car hotspot** and enter a name and password. Wi-Fi Direct doesn't work on this unit.
5. In the stereo's hotspot settings, enter the same name and password with WPA2, then turn the hotspot on.
6. Pair the iPhone in the stereo's own Bluetooth app, and turn the iPhone's Personal Hotspot off.
7. In CarLink, tap **Connect a new iPhone (through the stereo's Bluetooth)** and accept the prompt on the phone.

![CarLink connecting](carplay-screenshots/3-carlink-connecting.png)

## What was checked

- **Works:** wireless connection, picture, and the reverse camera taking over from CarPlay.
- **Not checked yet:** calls, Siri, steering wheel buttons in CarPlay, reconnecting after a restart, and Android Auto.

## Limits

- This is not Apple-certified CarPlay. An iOS update could break it.
- The stereo has no internet from the phone's hotspot while it runs its own. CarPlay apps use the phone's connection.
- It depends on this maker's Bluetooth module and firmware, so other T3 stereos may behave differently.
