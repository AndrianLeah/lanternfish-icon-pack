# Contributing

How the pack is built, so you can add an icon or change one. The rules every icon follows are in [ICON-GUIDELINES.md](ICON-GUIDELINES.md); `build_drawables.py` enforces the measurable ones. An icon is the app's own icon in one colour: a brand's logo from Simple Icons, or the monochrome layer the app ships, kept as drawn; an app that ships none gets one drawn here after its icon.

## The repository

- `svg/` — one file per icon. `svg/lanternfish.svg` and the launcher's `design/icons/launcher.svg` are copies of one drawing: change them together.
- `packages.json` — which icon each app package uses, as `{"icon": name, "name": display name, "category": …, "components": [...]}`; the name is what the pack screen shows, the category is where the landing page lists the icon (one of `Video`, `Players and servers`, `Music`, `Games`, `Tools`, the same for every package of an icon), and `build_drawables.py` writes it to `values/icon_names.xml`. An app that isn't listed gets no icon from this pack: Lanternfish then draws the fallback chosen in its settings (the first letter of the app's name, or the app's own icon).
- `app/` — the Android app: manifest, `ThemeActivity` for the launchers, the generated drawables and `appfilter.xml`, and tests. `MainActivity`, `data/` and `ui/` are the pack's screen (Compose for TV), and `report/` writes down how each run ended and makes the link of a crash report, which the next start shows first (`ui/BeforeAll.kt`): `data/` reads the pack's own names and `appfilter.xml`, lists the installed apps it has no icon for and builds the request link for the ones chosen, and `ui/` draws the sections, with the look, fonts and sidebar icons copied from Lanternfish's design system; its text is English in `values/` with the Italian translation in `values-it/`, and its banner and app icon are in `res/drawable-anydpi/`.
- `source/icons.vectorcraft` — the drawings, one artboard per icon, named like its SVG. The same file also holds the launcher's interface icons (`ui_*`); the artboards of the pack are the others, `lanternfish` (the launcher's own icon) included.
- `source/build-icons.js` — the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py` — checks every SVG against the measurable rules and turns `svg/` into Android VectorDrawables and `appfilter.xml`, under `app/src/main/res/`.
- `site/` and `tools/build_site.py` — the landing page, with every icon, a search and the categories, and `site/report/`, the page that shows a crash report and helps to send it. `build_site.py` fills the templates in `site/` from `svg/` and `packages.json` and writes the pages to `_site/` (git-ignored); `node --test "site/tests/*.test.mjs"` tests their scripts; `.github/workflows/pages.yml` builds it and deploys it to GitHub Pages on every push to `main` that touches them. To look at it, run `python -I tools/build_site.py` and `python -I -m http.server -d _site 8765`, then open http://localhost:8765. Its font is Inter 4.001, cut to Latin with weights 400–700 (`site/fonts/`, SIL OFL 1.1).
- `tools/read_report.py` — gives a crash report of a release its files and lines back: see [RELEASING.md](RELEASING.md).
- `design/landing.figcraft` — the site's design system and mockups (FigCraft): tokens in light and dark, the icon tile, chips, search field and buttons, the screens, the page `Report`, and the page `Social preview`. Export that page as PNG at 1280 × 640: the PNG goes to the repository's Settings › Social preview, and its WebP copy is `docs/images/social-preview.webp`, the README's banner and the page's link preview.
- `tools/preview.py` — writes `preview.html` (git-ignored), every icon at 30, 56 and 104 px on dark tiles.
- `.github/ISSUE_TEMPLATE/icon-request.yml` — the icon request form. The pack's To draw section shows a QR code that opens it on GitHub with the chosen apps filled in.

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

The release build is shrunk with R8 (resource shrinking stays off: `appfilter.xml` names the drawables as plain strings). It is signed with the release key when `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD` are set, as the release workflow does; without them it is signed with the debug key and the build warns that it is not for publishing, so a local release build installs over a debug build but not over a published one. `-Ppack.version=X.Y.Z` sets the version (default 1.0.0). How a version is published: [RELEASING.md](RELEASING.md). Do not install the debug APK (`app/build/outputs/apk/debug/app-debug.apk`) on a TV: it exports an empty activity that only the screen's tests need.

## Adding an icon

1. Draw it as [ICON-GUIDELINES.md](ICON-GUIDELINES.md) says: add an `icon(index, name, …)` call to `build-icons.js` on a free artboard (add artboards if needed), and run it on `source/icons.vectorcraft` with `select.all`, `edit.clear` and `script.run`.
2. Export SVG with range `1-N` into `svg/`, drop the `icon-` prefix the export adds. Interface icons (`ui_*`) go to the launcher's `design/icons` instead.
3. Map the app's package to the name and a category in `packages.json`.
4. Run `python -I tools/build_drawables.py` from this folder; the landing page follows on its next deploy. It stops at an SVG that breaks a rule, naming it, and warns about an icon that looks too small. Test with `python -I -m unittest discover -s tools`. The tool clears and rewrites `app/src/main/res/drawable/`, so keep hand-written resources out of that folder.
5. Run `python -I tools/preview.py`, adding the launcher's `design/icons` folder as an argument to see the interface icons too, and open `preview.html`. Check the icon beside the others at 30, 56 and 104 px, with and without the keyline, and go through the guidelines' review checklist. Then commit the drawings, the SVG and the generated files.
6. Build the app (see Building).
