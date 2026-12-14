# Lanternfish Icon Pack

The app icons of the Lanternfish Launcher as a standalone Android icon pack: filled, monochrome, one shape per icon on a 24 × 24 grid. In Lanternfish the glyphs are tinted; in Nova, ADW and other launchers that read Nova/ADW icon packs they show as plain white glyphs, for the apps whose launch activities are listed (see below). Launchers find the pack by the Nova/ADW actions; it also has a screen of its own in the TV's app row, laid out like Lanternfish's settings. The launcher's own interface icons and its app icon are not here; they live in `design/icons` in the launcher repository.

- `svg/` — one file per icon.
- `packages.json` — which icon each app package uses, as `{"icon": name, "name": display name, "components": [...]}`; the name is what the pack screen shows, and `build_drawables.py` writes it to `values/icon_names.xml`. An app that isn't listed gets no icon from this pack: Lanternfish then draws the fallback chosen in its settings (the first letter of the app's name, or the app's own icon).
- `app/` — the Android app: manifest, `ThemeActivity` for the launchers, the generated drawables and `appfilter.xml`, and tests. `MainActivity`, `data/` and `ui/` are the pack's screen (Compose for TV): `data/` reads the pack's own names and `appfilter.xml`, lists the installed apps it has no icon for and builds the request link for the ones chosen, and `ui/` draws the sections, with the look, fonts and sidebar icons copied from Lanternfish's design system; its text is English in `values/` with the Italian translation in `values-it/`, and its banner and app icon are in `res/drawable-anydpi/`.
- `source/icons.vectorcraft` — the drawings, one artboard per icon, named like its SVG. The same file also holds the launcher's interface icons (`ui_*`, `launcher`); the artboards of the pack are the others.
- `source/build-icons.js` — the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py` — checks every SVG against the measurable rules and turns `svg/` into Android VectorDrawables and `appfilter.xml`, under `app/src/main/res/`.
- `tools/preview.py` — writes `preview.html` (git-ignored), every icon at 30, 56 and 104 px on dark tiles.
- `.github/ISSUE_TEMPLATE/icon-request.yml` — the icon request form. The pack's To draw section shows a QR code that opens it on GitHub with the chosen apps filled in.

## Rules

[ICON-GUIDELINES.md](ICON-GUIDELINES.md) holds the construction rules every icon follows: canvas and keyline, keyline shapes, centring, strokes, corners, minimum sizes, fill, brand logos, naming, the drawing process and a review checklist. `build_drawables.py` enforces the measurable ones.

## The `components` list

Each entry in `packages.json` lists the launch activities of the app, as fully qualified class names without the `package/` prefix (`com.example.app.MainActivity`). `build_drawables.py` rejects anything else, and duplicates. Other launchers match an icon by the exact activity, so these are filled for the apps installed on the Shield. Twitch and SmartTube (stable) have an empty list: that is written to `appfilter.xml` as `ComponentInfo{package/}`, a package-level entry that only Lanternfish understands, so other launchers show no icon for them.

## Marker

The manifest's `<application>` carries `<meta-data android:name="io.github.andrianleah.lanternfish.ICON_GLYPHS" android:value="true"/>`. It tells Lanternfish that this pack's drawables are white glyphs it may tint, and that its own system icons (the settings app) apply alongside them. A pack without the marker is drawn as pictures, untinted. Forks and other glyph packs can set it too.

## Building

From this folder, with JDK 21, the Android SDK (`sdk.dir` in a git-ignored `local.properties`) and Python 3.11 or later for the tools:

```
.\gradlew test assembleDebug     # Windows
./gradlew test assembleDebug      # Linux and macOS
```

The APK is `app/build/outputs/apk/debug/app-debug.apk`. It is signed with the debug key; install it with `adb install -r`.

## Adding an icon

1. Draw it as [ICON-GUIDELINES.md](ICON-GUIDELINES.md) says: add an `icon(index, name, …)` call to `build-icons.js` on a free artboard (add artboards if needed), and run it on `source/icons.vectorcraft` with `select.all`, `edit.clear` and `script.run`.
2. Export SVG with range `1-N` into `svg/`, drop the `icon-` prefix the export adds. Interface icons (`ui_*`) and the launcher icon go to the launcher's `design/icons` instead.
3. Map the app's package to the name in `packages.json`.
4. Run `python -I tools/build_drawables.py` from this folder. It stops at an SVG that breaks a rule, naming it, and warns about an icon that looks too small. Test with `python -I -m unittest discover -s tools`. The tool clears and rewrites `app/src/main/res/drawable/`, so keep hand-written resources out of that folder.
5. Run `python -I tools/preview.py`, adding the launcher's `design/icons` folder as an argument to see the interface icons too, and open `preview.html`. Check the icon beside the others at 30, 56 and 104 px, with and without the keyline, and go through the guidelines' review checklist. Then commit the drawings, the SVG and the generated files.
6. Build the app (see Building).

## Credits and licence

Brand logos come from [Simple Icons](https://simpleicons.org) (CC0 1.0). The logos remain the trademarks of their owners. The licence of this pack will be chosen before the repository is published.

Other sources: system icons follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0); the others are drawn here. The screen's fonts, Bricolage Grotesque and Rethink Sans, are under the SIL Open Font License 1.1, whose text ships in the app as `assets/licenses/OFL.txt`. The QR code of an icon request is drawn with Project Nayuki's QR Code generator library (MIT), whose notice ships as `assets/licenses/qrcodegen.txt`.
