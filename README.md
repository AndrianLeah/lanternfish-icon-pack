# Lanternfish Icon Pack

The app icons of the Lanternfish Launcher, as the start of a standalone icon pack: filled, monochrome, one shape per icon on a 24 × 24 grid. The launcher tints them, so the colour in the files doesn't matter. The launcher's own interface icons and its app icon are not here; they live in `design/icons` in the launcher repository.

- `svg/` — one file per icon.
- `packages.json` — which icon each app package uses. An app that isn't listed gets an icon from an installed icon pack, otherwise the first letter of its name in a disc.
- `source/icons.vectorcraft` — the drawings, one artboard per icon, named like its SVG. The same file also holds the launcher's interface icons (`ui_*`, `launcher`); the artboards of the pack are the others.
- `source/build-icons.js` — the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py` — turns `svg/` into Android VectorDrawables, an icon list and a copy of `packages.json`.

## Rules

- Content inside 2–22 (a 2 px keyline). Brand logos are scaled from 24 to 20 to fit it.
- Round caps and joins; strokes 2.2–2.8 are outlined and united, so every icon is one filled shape.
- Cut-outs at least 1.4 wide, so they stay open at 30 px on the TV.

## Adding an icon

1. Add an `icon(index, name, …)` call to `build-icons.js` on a free artboard (add artboards if needed), run it on `source/icons.vectorcraft` with `select.all`, `edit.clear` and `script.run`, and look at it at 30, 56 and 104 px.
2. Export SVG with range `1-N` into `svg/`, drop the `icon-` prefix the export adds. Interface icons (`ui_*`) and the launcher icon go to the launcher's `design/icons` instead.
3. Map the app's package to the name in `packages.json`.
4. Run `python -I tools/build_drawables.py RES_DIR ASSETS_DIR` from this folder, then commit the generated files where they are used. Test with `python -I -m unittest discover -s tools`.

Sources: brand logos from [Simple Icons](https://simpleicons.org) (CC0; trademarks stay their owners'), system icons follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0); the others are drawn here.
