# Kainchi

Kainchi is a web app for making Instagram carousels, collages, posts and stories. You design on one long canvas, Kainchi cuts it into seamless slides, and the swipe looks like one continuous picture.

Open it at https://cddharthsingh.github.io/Kainchi/

## Features

- A tutorial for new people: seven moves on the real app, from picking a design to cutting the slides. Each move done cuts one more slide off a strip. Start it again any time with "Learn Kainchi" in the menu
- Carousels of 1 to 20 slides in square (1:1), portrait (4:5), story (9:16) or landscape (1.91:1) size
- Photos, text and stickers can cross slide edges, with snapping guides at each seam
- Rearrange slides by dragging them into a new order. A photo that ran across two slides stays joined while they are side by side, and each slide keeps its part when they are not
- 12 single-slide collage layouts and 6 layouts that span all slides (panorama, bridge, stagger, hero spill, ribbon, steps)
- 12 photo filters plus sliders for brightness, contrast, saturation, warmth, fade, vignette and grain
- Photo shapes (circle, arch, heart, star, blob, hex), borders and shadows, and 25 frames you try on your own photo: hairline, gilt, mat, instant, deckle, stamp, film strip, slide mount and more
- Person cutouts: remove the background behind people, or lift them in front of the photo so they stand over tears and slide edges. Add a sticker outline or a shadow. It runs on your device
- A photo tray: bring in all your photos first, then fill every frame with one tap, or drag them in yourself
- Zoom and move a photo inside its frame: pinch it, or tap "Zoom and move photo". The frame keeps its size
- A photo bucket: share photos to Kainchi from Google Photos or any gallery while you browse, and make the post later
- 17 fonts and 14 text styles, including highlight, outline, neon glow and retro offset
- Emoji stickers, doodles and washi tape
- Transitions that join slides with torn paper, ripped layers, deckle, pinking, wave, scallop or brush edges, plus single tears you can place anywhere, and torn and cut edges for photos
- Solid, gradient and aurora backgrounds, a photo stretched across every slide, and grain or pattern textures
- 48 templates for news, memes, stories, guides and photos, each shown in full before you use it, undo and redo, and automatic saving on your device
- Your own templates: design one from scratch or save a project as one, choose which pictures stay (such as a logo), and start every post from it
- Appearance: choose the app's own colors (six sets, light and dark), lettering (three pairs of fonts) and animation from the menu. It is kept on your device and never changes your designs
- Instagram-style preview, then export as JPG or PNG slides, a .zip, or one panorama image. On phones, Share sends every slide to Instagram in order.

## Install on your phone

Open the site on your phone and it offers the right way in.

- **Android:** a banner downloads the Android app, [download/Kainchi.apk](https://cddharthsingh.github.io/Kainchi/download/Kainchi.apk), then shows how to install it. It needs Android 10 or newer.
- **iPhone and iPad:** a banner opens the steps for **Add to Home Screen** in Safari, Chrome and other browsers.

Closing the banner hides it for two weeks. The same steps stay in the menu. Inside Instagram and other apps with their own browser, it first shows how to open the page in a real one.

When you release a new Android version, replace `download/Kainchi.apk` with the signed APK, keep the name, and update the size in `APK` in `app.js`.

## Run it locally

There's no build step. Serve the folder with any static web server:

```
python3 -m http.server 8000
```

Then open http://localhost:8000.

Cutouts use a model in `cutout/`, which the browser downloads the first time you use it (about 20 MB). See `cutout/README.md`.

Projects are stored in the browser's IndexedDB and never leave the device.

The live site and the Android app count how many people open Kainchi and save a post, and how many download the Android app. The counts are at https://kainchi.goatcounter.com. No photos, designs or IDs are sent. The account name is in `COUNT` in `app.js` and in `android/app/src/main/java/app/kainchi/data/Count.kt`. Copies of the site on another address and debug builds never count.

The sample trip photos are credited in [samples/CREDITS.md](samples/CREDITS.md).

The app is set in Bodoni Moda and Figtree, with notes in Nothing You Could Do. The other letterings use Marcellus with Jost, and Hanken Grotesk. All of them are served from `fonts/` and licensed under the SIL Open Font License.

To add a set of colors or a lettering, add it to `LOOKS` in `app.js` and to the top of `style.css`, then to `android/app/src/main/java/app/kainchi/ui/Look.kt` with the same values.

The tutorial lives in `tour.js` and `tour.css`, and in `android/app/src/main/java/app/kainchi/ui/Tour.kt` with the same steps and words. Change both together.
