# Lanternfish Icon Pack

The app icons of the Lanternfish Launcher as a standalone Android icon pack: filled, monochrome, one shape per icon on a 24 × 24 grid. In Lanternfish the glyphs are tinted; in Nova, ADW and other launchers that read Nova/ADW icon packs they show as plain white glyphs, for the apps whose launch activities are listed (see below). The pack has no launcher entry of its own: it installs, and the launchers find it. The launcher's own interface icons and its app icon are not here; they live in `design/icons` in the launcher repository.

- `svg/` — one file per icon.
- `packages.json` — which icon each app package uses, as `{"icon": name, "components": [...]}`. An app that isn't listed gets no icon from this pack: Lanternfish then draws the fallback chosen in its settings (the first letter of the app's name, or the app's own icon).
- `app/` — the Android app: manifest, `ThemeActivity`, the generated drawables and `appfilter.xml`, and a test of the pack's contents.
- `source/icons.vectorcraft` — the drawings, one artboard per icon, named like its SVG. The same file also holds the launcher's interface icons (`ui_*`, `launcher`); the artboards of the pack are the others.
- `source/build-icons.js` — the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py` — turns `svg/` into Android VectorDrawables and `appfilter.xml`, under `app/src/main/res/`.

## Rules

- Content inside 2–22 (a 2 px keyline). Brand logos are scaled from 24 to 20 to fit it.
- Round caps and joins; strokes 2.2–2.8 are outlined and united, so every icon is one filled shape.
- Cut-outs at least 1.4 wide, so they stay open at 30 px on the TV.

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

1. Add an `icon(index, name, …)` call to `build-icons.js` on a free artboard (add artboards if needed), run it on `source/icons.vectorcraft` with `select.all`, `edit.clear` and `script.run`, and look at it at 30, 56 and 104 px.
2. Export SVG with range `1-N` into `svg/`, drop the `icon-` prefix the export adds. Interface icons (`ui_*`) and the launcher icon go to the launcher's `design/icons` instead.
3. Map the app's package to the name in `packages.json`.
4. Run `python -I tools/build_drawables.py` from this folder, then commit the generated files. Test with `python -I -m unittest discover -s tools`. The tool clears and rewrites `app/src/main/res/drawable/`, so keep hand-written resources out of that folder.
5. Build the app (see Building).

## Credits and licence

Brand logos come from [Simple Icons](https://simpleicons.org) (CC0 1.0). The logos remain the trademarks of their owners. The licence of this pack will be chosen before the repository is published.

Other sources: system icons follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0); the others are drawn here.
