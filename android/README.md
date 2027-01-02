# Kainchi for Android

A native Android version of Kainchi, written in Kotlin with Jetpack Compose and Material 3. It targets Android 17 (API 37) and runs on Android 10 and newer.

It has the same features as the web app: one long canvas cut into seamless slides, 48 templates that continue onto new slides, your own reusable templates, slides you can drag into a new order, a tutorial that teaches the app in seven moves, 18 collage layouts, photo filters and fine-tune sliders, photo shapes, 25 photo frames, person cutouts, torn transitions and single tears, a photo tray that fills every frame in one tap or by drag and drop, 17 fonts with highlight, outline, glow and offset styles, emoji stickers and doodles, solid, gradient, aurora and photo backgrounds with textures, undo and redo, an Instagram-style preview, and export as JPG or PNG slides, a .zip, or one panorama. Share sends every slide to Instagram in order.

What's different on Android:

- The same look and motion as the web app: pearl paper, pomegranate accents, Bodoni Moda for titles and Figtree for the rest. Appearance in the menu has the same colors, letterings and animation choices as the web app, and can also match the buttons to your wallpaper. Turning off animations on the phone turns them off here too.
- Photos come from the system photo picker, so the app needs no storage permission.
- Saved slides go to Pictures/Kainchi and zips to Download/Kainchi.
- Share photos to Kainchi from Google Photos or any gallery. A small card says they are in your bucket and closes, so you can keep browsing. The bucket waits on the home screen and in the Photos panel until you make a post.
- On tablets, foldables and desktop windows the tools float on the left and the panel stays open on the right.
- Projects are saved in the app's private storage on your phone.
- The app goes online for one thing only: counting how many people open it and save a post, with no photos, designs or IDs. See `data/Count.kt`. Debug builds never count. The account name there is also in `COUNT` in `app.js`.

## Build

You need JDK 17 or newer and the Android SDK with platform 37.2.

```
cd android
./gradlew :app:assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. Release builds are signed with the key named in `keystore.properties` (not in git) if it exists, and with the debug key otherwise. GitHub Actions builds the APK on every change under `android/` and attaches it to the run.

The web app offers the signed APK to Android phones from `../download/Kainchi.apk`. Replace that file when you release a new version.

Fonts in `app/src/main/assets/fonts` are from Google Fonts and are licensed under the SIL Open Font License, except Permanent Marker, which is under the Apache License 2.0. The sample trip photos on the home screen and in the templates are credited in [samples/CREDITS.md](../samples/CREDITS.md).

Person cutouts run on the phone with LiteRT. The model ships in the APK and comes from `../cutout/model`, which the web app uses too. `./gradlew :app:connectedDebugAndroidTest` checks it on a device or emulator.
