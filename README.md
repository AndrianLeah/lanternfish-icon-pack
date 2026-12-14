# Lanternfish Icon Pack

The app icons of the Lanternfish Launcher as a standalone Android icon pack: filled, monochrome, one shape per icon on a 24 × 24 grid. In Lanternfish the glyphs are tinted; in Nova, ADW and other launchers that read Nova/ADW icon packs they show as plain white glyphs, for the apps whose launch activities are listed (see below). Launchers find the pack by the Nova/ADW actions; it also has a screen of its own in the TV's app row, laid out like Lanternfish's settings. The launcher's own interface icons are not here; they live in `design/icons` in the launcher repository.

- `svg/` — one file per icon. `svg/lanternfish.svg` and the launcher's `design/icons/launcher.svg` are copies of one drawing: change them together.
- `packages.json` — which icon each app package uses, as `{"icon": name, "name": display name, "components": [...]}`; the name is what the pack screen shows, and `build_drawables.py` writes it to `values/icon_names.xml`. An app that isn't listed gets no icon from this pack: Lanternfish then draws the fallback chosen in its settings (the first letter of the app's name, or the app's own icon).
- `app/` — the Android app: manifest, `ThemeActivity` for the launchers, the generated drawables and `appfilter.xml`, and tests. `MainActivity`, `data/` and `ui/` are the pack's screen (Compose for TV): `data/` reads the pack's own names and `appfilter.xml`, lists the installed apps it has no icon for and builds the request link for the ones chosen, and `ui/` draws the sections, with the look, fonts and sidebar icons copied from Lanternfish's design system; its text is English in `values/` with the Italian translation in `values-it/`, and its banner and app icon are in `res/drawable-anydpi/`.
- `source/icons.vectorcraft` — the drawings, one artboard per icon, named like its SVG. The same file also holds the launcher's interface icons (`ui_*`); the artboards of the pack are the others, `lanternfish` (the launcher's own icon) included.
- `source/build-icons.js` — the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py` — checks every SVG against the measurable rules and turns `svg/` into Android VectorDrawables and `appfilter.xml`, under `app/src/main/res/`.
- `tools/preview.py` — writes `preview.html` (git-ignored), every icon at 30, 56 and 104 px on dark tiles.
- `.github/ISSUE_TEMPLATE/icon-request.yml` — the icon request form. The pack's To draw section shows a QR code that opens it on GitHub with the chosen apps filled in.

## The screen and requests

Open the pack from the TV's app row, or from Lanternfish's Settings › Icone (the "Apri" row; Lanternfish hides the pack from its own app grids). It has four sections, in English or Italian after the TV's language:

- **Icons**: every icon of the pack with its name.
- **To draw**: the installed apps that have no icon here. Check up to 10 of them and press Request: a side sheet shows a QR code. Scanning it with a phone opens a new issue on GitHub, built from the `icon-request.yml` form and already filled in with the apps (`Label — package/activity`, one per line). Sending it needs a GitHub account. The pack has no `INTERNET` permission and sees apps only through `<queries>` for launcher activities, with no `QUERY_ALL_PACKAGES`. Left out of the list: never-updated system apps, the pack itself and every package in `appfilter.xml`.
- **Updates**: the installed version; new versions come from the releases on GitHub.
- **About**: version, licence, credits and the repository.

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

To install the pack, build and install the release APK:

```
.\gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

The release build is shrunk with R8 (resource shrinking stays off: `appfilter.xml` names the drawables as plain strings) and signed with the debug key, so it installs over a debug build. Do not install the debug APK (`app/build/outputs/apk/debug/app-debug.apk`) on a TV: it exports an empty activity that only the screen's tests need.

## Adding an icon

1. Draw it as [ICON-GUIDELINES.md](ICON-GUIDELINES.md) says: add an `icon(index, name, …)` call to `build-icons.js` on a free artboard (add artboards if needed), and run it on `source/icons.vectorcraft` with `select.all`, `edit.clear` and `script.run`.
2. Export SVG with range `1-N` into `svg/`, drop the `icon-` prefix the export adds. Interface icons (`ui_*`) go to the launcher's `design/icons` instead.
3. Map the app's package to the name in `packages.json`.
4. Run `python -I tools/build_drawables.py` from this folder. It stops at an SVG that breaks a rule, naming it, and warns about an icon that looks too small. Test with `python -I -m unittest discover -s tools`. The tool clears and rewrites `app/src/main/res/drawable/`, so keep hand-written resources out of that folder.
5. Run `python -I tools/preview.py`, adding the launcher's `design/icons` folder as an argument to see the interface icons too, and open `preview.html`. Check the icon beside the others at 30, 56 and 104 px, with and without the keyline, and go through the guidelines' review checklist. Then commit the drawings, the SVG and the generated files.
6. Build the app (see Building).

## Credits and licence

Brand logos come from [Simple Icons](https://simpleicons.org) (CC0 1.0). The logos remain the trademarks of their owners. The pack is licensed under GPL-3.0; the `LICENSE` file is added when the repository is published.

Other sources: system icons follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0); the Xtra icon is the themed icon of [Xtra](https://github.com/crackededed/Xtra) (GNU AGPL-3.0); Downloader's uses the outline of its app's icon; the others are drawn here after their apps' icons. The screen's fonts, Bricolage Grotesque and Rethink Sans, are under the SIL Open Font License 1.1, whose text ships in the app as `assets/licenses/OFL.txt`. The QR code of an icon request is drawn with Project Nayuki's QR Code generator library (MIT), whose notice ships as `assets/licenses/qrcodegen.txt`.
