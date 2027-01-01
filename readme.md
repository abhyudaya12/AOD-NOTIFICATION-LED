# AOD-NOTIFICATION-LED: AOD DOT

**AOD Dot** brings back the old-school notification LED on Samsung phones: a small round dot that blinks when a selected app has a notification waiting.

## Features

- Choose which apps trigger the dot
- A color for each app (green, red, blue, yellow, cyan, magenta, orange, white)
- Takes turns through colors when several apps have notifications
- Pulse on or off, adjustable size, position top left / center / right
- Small position drift to reduce burn-in risk
- Test button
- No internet permission

## Display modes

| Mode | What you see | Trade-off |
|---|---|---|
| **Black screen** (default) | A black screen with only the dot | Continuous blink, uses more battery |
| **Overlay** (Black screen mode unticked) | The dot drawn on top of Samsung's AOD | Less battery, but the blink can freeze after a few seconds |

In black screen mode, **double tap** to exit to the lock screen. Press **power** to turn the screen off until a new notification arrives or you next wake the phone.

## Requirements

- Android 8.0 (API 26) or newer
- Made for Samsung phones with One UI; behavior can vary by model and version

## Install

1. Install the APK. If Samsung blocks it, turn off **Auto Blocker** (Settings > Security and privacy) for the install, then turn it back on.
2. Open **AOD Dot** and tap **1. Allow notification access**.
3. Tap **2. Allow overlay (Accessibility)** and enable AOD Dot. If the toggle is greyed out, go to Settings > Apps > AOD Dot > ⋮ > **Allow restricted settings**.
4. Tap **3. Let it run in background** and choose Allow.
5. For overlay mode, set Always On Display to show always, not "tap to show".
6. Tick your apps and pick their colors.
7. Tap **Test**, then lock the phone. The test lasts 30 seconds.

## Build

No Gradle or Android Studio needed.

### macOS

Install the tools (needs [Homebrew](https://brew.sh)):

```bash
brew install --cask temurin android-commandlinetools
export ANDROID_HOME="$(brew --prefix)/share/android-commandlinetools"
sdkmanager --sdk_root="$ANDROID_HOME" "platform-tools" "build-tools;35.0.0" "platforms;android-34"
```

Create the signing key in the repo root (once). `build.sh` expects this file name and password:

```bash
keytool -genkeypair -keystore k.jks -storepass android -keypass android -alias aoddot -keyalg RSA -validity 10000 -dname CN=aoddot
```

Build:

```bash
bash build.sh
```

This creates `AODDot.apk` in the repo root. Warnings about obsolete or deprecated options are harmless.

If `d8` crashes, build with JDK 17:

```bash
brew install --cask temurin@17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
PATH="$JAVA_HOME/bin:$PATH" bash build.sh
```

### Linux (Ubuntu 24.04)

Install the tools:

```bash
sudo apt-get update
sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 default-jdk-headless zip
```

Create a signing key (once):

```bash
keytool -genkeypair -keystore release.jks -alias aoddot -keyalg RSA -validity 10000 -dname CN=aoddot
```

Build from the repo root:

```bash
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj base.apk && mkdir obj
aapt package -f -M AndroidManifest.xml -S res -I $J -F base.apk --min-sdk-version 26 --target-sdk-version 34
javac -source 8 -target 8 -cp $J -d obj src/com/abhy/aoddot/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=classes.dex obj
zip -qj base.apk classes.dex
zipalign -f 4 base.apk aligned.apk
apksigner sign --ks release.jks --out AODDot.apk aligned.apk
```

Install over USB (needs `adb`):

```bash
adb install -r AODDot.apk
```

An update must be signed with the same key as the installed app. Otherwise, uninstall the old one first.

## Project layout

```
AndroidManifest.xml
res/xml/acc.xml          accessibility service config
src/com/abhy/aoddot/
  Main.java              settings screen
  Listener.java          reads notifications
  Overlay.java           accessibility service, overlay dot
  Night.java             black screen mode
```

## Permissions

| Permission | Why |
|---|---|
| Notification access | To know when a selected app has a notification |
| Accessibility | To draw over the AOD and open the black screen. It does not read screen content |
| Wake lock, turn screen on | To keep the dot blinking |
| Ignore battery optimizations | To stop the system pausing the app |

## Known limitations

- No pocket detection yet, so black screen mode keeps running in a pocket
- Ongoing notifications (music, navigation, calls in progress) don't light the dot
