# ColorWorkshop

ColorWorkshop is an Android wallpaper library for creating and saving emoji designs. It opens the installed Google Emoji Workshop editor, saves designs separately from the active wallpaper, and lets you choose the home screen, lock screen, or both when applying a design.

- **New design** opens the editor. Tap its checkmark to save the design in ColorWorkshop.
- **Preview and use** applies the selected design with Google Emoji Workshop’s original animation.
- **Save image for Flux themes** exports a still image to Photos for use in a separate ColorOS Flux theme.
- The turtle launcher icon takes its colors from the home-screen wallpaper.

This build targets Android 16 and was developed for a rooted OnePlus 13 running ColorOS 16. The design workflow requires the installed Google Emoji Workshop Wallpaper app and root access granted to ColorWorkshop. The Google app is a separate dependency.

## Build

Use JDK 17 or newer, Android SDK platform 37, and Android SDK Build Tools 36.0.0. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT` and run:

```sh
./build-apk.sh
```

For a signed APK, set `COLORWORKSHOP_KEYSTORE`, `COLORWORKSHOP_STOREPASS_FILE`, and `COLORWORKSHOP_KEY_ALIAS`. Updates to an installed APK must use the same signing key.

The turtle outline is from Noto Emoji and is distributed under the [SIL Open Font License 1.1](assets/noto-emoji-OFL.txt).
