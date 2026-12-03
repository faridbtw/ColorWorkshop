<p align="center">
  <img src="docs/assets/turtle-icon.svg" alt="ColorWorkshop turtle icon" width="112" height="112">
</p>

<h1 align="center">ColorWorkshop</h1>

<p align="center">
  Create, save, and apply animated emoji wallpapers on Android.
</p>

<p align="center">
  <a href="https://github.com/faridbtw/ColorWorkshop/releases/latest/download/ColorWorkshop.apk"><img src="docs/assets/download.svg" alt="Download ColorWorkshop.apk" width="200" height="48"></a>
</p>

<p align="center">
  Android 16+ &nbsp;·&nbsp;
  <a href="https://github.com/faridbtw/ColorWorkshop/releases">Release notes</a> &nbsp;·&nbsp;
  <a href="#get-started">Get started</a> &nbsp;·&nbsp;
  <a href="https://github.com/faridbtw/ColorWorkshop/issues">Issues</a>
</p>

## Features

| Create and apply | ColorOS and appearance |
| --- | --- |
| **Design library**<br>Create designs in Google Emoji Workshop and save them separately from the wallpaper currently in use. | **Flux theme export**<br>Save a still image to Photos to use in a separate ColorOS Flux theme. |
| **Original live animation**<br>Apply a saved design to your home screen, lock screen, or both using Google Emoji Workshop’s original motion. | **Adaptive turtle icon**<br>The launcher icon takes its colors from the current home-screen wallpaper. |

## Get started

ColorWorkshop was developed for a rooted OnePlus 13 running ColorOS 16. It requires Android 16 or later, root access, and the separately installed Google Emoji Workshop Wallpaper app (`com.google.android.apps.emojiwallpaper`).

1. Install the signed APK and grant ColorWorkshop root access through your root manager.
2. Tap **New design**, customize it in Google Emoji Workshop, and tap the checkmark to add it to your library.
3. Tap **Preview and use**, then choose **Home screen**, **Lock screen**, or **Home and lock screens**.
4. To use a design in a Flux theme, open its **⋮** menu and tap **Save image for Flux themes**. Select the saved image from Photos when creating the theme in ColorOS.

## Build

Use JDK 17 or newer, Android SDK platform 37, and Android SDK Build Tools 36.0.0. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` and run:

```sh
./build-apk.sh
```

For a signed APK, set `COLORWORKSHOP_KEYSTORE`, `COLORWORKSHOP_STOREPASS_FILE`, and `COLORWORKSHOP_KEY_ALIAS`. Updates to an installed APK must use the same signing key.

## Credits

Maintained by [faridbtw](https://github.com/faridbtw). The turtle outline is from Noto Emoji and is distributed under the [SIL Open Font License 1.1](assets/noto-emoji-OFL.txt).
