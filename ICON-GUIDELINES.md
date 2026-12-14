# Icon guidelines

How every icon of the pack is built, and the launcher's interface icons too (`ui_*` in the launcher's `design/icons`), so that a new icon looks like it belongs. The numbers come from measuring the 28 existing icons (the 16 here, `lanternfish` included, and the launcher's 12 `ui_*`) on 2026-12-14; the measurements are in the [appendix](#appendix-as-built-measurements). Where the set disagrees with itself, this guide says which rule new icons follow, and [Known exceptions](#known-exceptions) lists the existing icons that break it. Existing icons stay as they are until the owner decides.

Units are the artboard's: 1 unit is 1.25 px at 30 px (the launcher's toolbar), 2.3 px at 56 px (an app card at rest) and 4.3 px at 104 px (a focused card).

## 1. Canvas and keyline

- **Artboard:** 24 × 24, origin top left, exported with `viewBox="0 0 24 24"`. The centre is 12, 12.
- **Keyline:** content stays inside 2–22, a 20 × 20 live area with 2 of padding on every side. Round ends may overshoot it by up to 0.2, as round letters overshoot the baseline, so they look as tall as flat edges; flat edges stay on or inside it. The most a round end crosses it in the set is 0.2, at the pill ends of `button_mapper` (1.8–22.2).
- **Grid:** put edges, centres and widths on a 0.1 grid, so radii fall on 0.05. Place an edge on 0.05 only to centre an odd width on 12 (a 2.5 bar from 10.75 to 13.25). Points that come out of a construction, like a star's tips or a point on a tangent, keep their computed values.

`build_drawables.py` checks the viewBox and the keyline with its overshoot.

## 2. Keyline shapes

Shapes of different proportions get different sizes, so that they carry the same visual weight. The anchor is the Ø20 circle: a filled silhouette covers about 314 units² (its convex hull), and the solid shapes of the set land within a few percent of it.

| Shape | Size (w × h) | Hull | In the set |
|---|---|---|---|
| Circle | Ø 20, on the keyline | 314 | `ui_info`, `ui_remove`, `just_player`, `spotify`, `artemis`; the `ui_settings` gear is 18.7 × 19.2 to its tooth tips |
| Square | 18 × 18 (3–21), radius up to 3 | 316 | `lanternfish` 18; `ui_apps` 18.4 |
| Square, large radius | 18.5 × 18.5 when the radius is 5 or more, since the corners lose area | 321 | none yet: `xtra` is 19 with radius 5.5 (hull 335), see the exceptions |
| Portrait | 20 tall; 16 wide when solid, up to 18 when the outline narrows (a cone, a triangle, a bubble with a tail) | 176–274 | `twitch` 17.1, `vlc` 17.7, `play_store` 18.0, `ui_trash` 17 × 19.8; `button_mapper` 9.6 × 20.4 is as narrow as the remote it draws |
| Landscape | 19–20 wide, 14–17 tall | 221–314 | `ui_image` 19 × 17, `smarttube` 20 × 14 plus its stand (20 × 18), `youtube` 20 × 14.1, `geforce_now` 20 × 13.2, `analiti` 19.8 × 14.2 |
| Diagonal (diamond, star, sparkle) | tips on or near the keyline, 19–20 | 180–265 | `stremio` 20, `ui_star` 19.7 × 18.8, `ui_sparkle` 19 |
| Open line glyph | 17.6–19 | 173–253 | `ui_plus` 17.6, `ui_move` 18.8 × 18, `downloader` 17.6 × 19.1, `prime_video` 18.2 × 18.5 |

- Pick the shape by the object's outline, then size it from the table. A square never fills 20 × 20: it would look bigger than the circles.
- The longer side is at least 18. Below that an icon looks small next to the others, and `build_drawables.py` warns. Interface glyphs that only appear beside text, like `ui_chevron` (9.1 × 15.6), are the one exception.

## 3. Optical centring

- Centre the bounding box on 12, 12. Most of the set is centred exactly, and every icon within 0.5 except `ui_chevron`.
- A shape whose mass sits at one end moves its box up to 0.5 the other way, so the mass comes nearer the centre without the box drifting far: `smarttube` sits 0.5 low because its stand is lighter than its screen; `ui_trash` sits 0.4 high, `ui_star` 0.3 high and `downloader` 0.25 high, because their mass sits low in their box (the body, the star's centre at 12.6, the tray).
- A play triangle inside a shape is centred on its centroid, not its box: the centroid sits within 0.35 of the container's centre (`just_player`, `smarttube`), so the box sits about a sixth of the triangle's width to the right.

## 4. Strokes

Lines are drawn as strokes with round caps and round joins, then outlined and united into the filled shape (`line()` and `merge()` in `build-icons.js`). No stroke reaches the SVG: the generator rejects stroke attributes.

| Weight | Use | In the set |
|---|---|---|
| 2.6 | The standard line | `ui_plus`, `ui_chevron`, the arrow and tray of `downloader` |
| 2.4 | Lines in pairs, or inside another shape | the two arrows of `ui_move`, the needle of `analiti` |
| 2.2 | A detail line beside a filled mass | the smile and arrowhead of `prime_video` |
| 2.8 | A lone long arc, and a line cut out of a filled shape | the gauge of `analiti`, the X of `xtra` |
| 1.5–1.8 | Small inner details only | the handle of `ui_trash` (1.8), its slots (1.8, cut), the dividers of `artemis` (1.5, cut) |

- A cut-out line is one step heavier than a drawn line, because on a dark TV the light glyph bleeds into a dark cut and it reads thinner than it is.
- Nothing is thinner than 1.4 (see §6).
- `rounded(d, w)` rounds a filled polygon by stroking it: the corners get a radius of w / 2 and the shape grows by w / 2 on every side, so draw the polygon w / 2 inside the outline you want.

## 5. Corners

**Outer radii**

- Squares: about 0.3 of the side. `ui_apps` tiles 1.6 on 5.2, `lanternfish` tiles 2.6 on 8.2, `xtra` 5.5 on 19.
- Rectangles (screens, frames, bodies): 0.2–0.25 of the shorter side. `ui_image` 3.2 on 17, `ui_trash` body 2.6 on 12.7, `smarttube` 3.5 on 14.
- Bars and pills up to 3 thick, and long round bodies: fully round, the radius half the thickness. `ui_trash` lid 1.2 on 2.4, `smarttube` stand 1.1 on 2.2, the bars of `ui_info` and `ui_remove` 1.25 on 2.5, `button_mapper` 4.8 on 9.6.
- Polygons rounded with `rounded()`: 1.0–1.1 for a polygon 15 or more across (`ui_star` 1.1, `ui_home` and the `prime_video` triangle 1.0), 0.7–0.8 for a play triangle 5–8 tall (`just_player` 0.8, `smarttube` 0.7), 0.6 for small details (the mountains of `ui_image`).
- Line ends and joins: half the stroke, 1.1–1.4.
- No sharp outer corners in drawn icons, except cusps that are the motif (`ui_sparkle`). Brand logos keep their own corners.

**Inner radii**

- Cut-outs follow the same rules as shapes: slots are pills (`ui_trash` slots 0.9 on 1.8, `button_mapper` buttons 0.85 on 1.7), the `ui_home` door is 1.4 on 4.
- A bent wall is concentric: inner radius = outer radius − wall, down to 0. The `downloader` tray bends on a 2 centreline, so 3.3 outside and 0.7 inside; the `ui_trash` handle on 1.4, so 2.3 and 0.5.
- Where a round join turns, the inside corner stays sharp. That is expected: only the outside is rounded.
- A cut that opens through an edge, like a door, runs past that edge by at least its corner radius, so its rounded ends fall outside the shape and leave no spurs.

## 6. Minimum sizes

At 30 px one unit is 1.25 px. Anti-aliasing blurs about a pixel, and on a TV the light glyph glows into the dark around it, so a dark gap under about 1.75 px reads as a smudge and a light line under that thins to grey. Hence:

| What | Minimum | Measured in the drawn icons |
|---|---|---|
| Gap between separate parts | 1.4, better 1.6 | 1.4 `ui_apps`, 1.6 `lanternfish`, 1.8 `ui_move` and the `smarttube` stand |
| Cut-out (hole or slot), across its narrow side | 1.4 | 1.5 `artemis` dividers, 1.7 `button_mapper` buttons, 1.8 `ui_trash` slots, 2.5 `ui_info` bar, 2.8 `xtra` X |
| Line or wall | 1.4 | 1.5 `button_mapper` between its buttons, 1.65 `ui_info` between its dot and bar, 1.8 `ui_trash` handle |
| Dot | Ø 2 | Ø 2.1 `button_mapper`, Ø 2.9 `ui_info`, Ø 3.4 `ui_image` sun |

A detail smaller than these drops out at 30 px: leave it out or make it bigger.

## 7. Fill

- One filled shape per icon: a single `<path>` (subpaths are fine) after `unite` and `minusFront`. The set has one path per file.
- Black (`#000000`) in the drawings and the SVGs. The generator writes the drawables white (`#FFFFFFFF`) and Lanternfish tints them. No second colour, opacity or gradient.
- Nonzero winding: the pathfinder gives holes the opposite direction, so they stay open. `fill-rule="evenodd"`, on the path or the `<svg>`, is carried into the drawable for a logo that needs it; nothing in the set uses it.
- Only filled paths: no `<circle>`, `<rect>`, `<use>`, `<image>`, `transform`, strokes, `fill="none"`, `opacity`, `fill-opacity`, `clip-path` or `mask`. The generator rejects each of them, since the drawable would drop them or draw them wrongly. It does not check the fill colour or the number of paths: those are for the review.

## 8. Brand logos

- **Source:** the brand's path from [Simple Icons](https://simpleicons.org) (CC0), pasted as `fill(d, BRAND)`. Simple Icons draws on a 24 box with the longer side 24; `BRAND` scales it by 20 / 24 and moves it by 2, 2, so the longer side lands on the keyline and the logo stays centred. Every brand logo in the set measures 20 on its longer side and is centred exactly.
- **Proportions:** keep them. Logos are not stretched to a keyline shape; the shorter side is whatever the logo gives (13.2 to 20 in the set).
- **When to simplify:** when a part that makes the logo recognisable falls under the minimums of §6 and disappears at 30 px in the preview. Widen the gap by moving the parts apart, thicken the line from its centre, or drop a hairline that carries nothing, and keep the silhouette. Note what changed in a comment next to the `icon()` call. Three logos in the set are under the minimums today (see [Known exceptions](#known-exceptions)).
- **Wordmarks:** none. Letters at 20 units can't be read at 30 px. Use the brand's symbol; when the brand has only a wordmark, draw a symbol from its app icon with these rules, as `prime_video` does (play triangle and smile instead of the "prime video" lettering).
- Apps with no Simple Icons logo are drawn here from their app icon's motif (`artemis`, `smarttube`, `xtra`, `analiti`, `button_mapper`, `downloader`, `just_player`), with every rule of this guide.
- The logos stay their owners' trademarks (see the README's credits).

## 9. System and interface icons

- System apps and interface icons follow the shapes of [Material Symbols](https://fonts.google.com/icons) (Apache 2.0), filled style: use its metaphor and silhouette, then rebuild it with the helpers on this keyline, stroke scale and radii. A Material path that already fits may be pasted as it is, as `ui_settings` is.
- The launcher's interface icons (`ui_*`) live in the launcher's `design/icons`; its own icon is in the pack as `lanternfish`, copied from the launcher's `design/icons/launcher.svg` with only the title changed: the two files are one drawing, so change them together. They are drawn in the same `build-icons.js` and follow this guide.

## 10. Naming

- **Files:** `svg/<name>.svg`, with `name` in lowercase snake_case (`a-z`, `0-9`, `_`, starting with a letter), as Android resource names require. App icons are named after the app (`prime_video`, `geforce_now`), not the package. Interface icons are `ui_<thing>`; the launcher's own icon is `lanternfish` here, `launcher` in the launcher's repository.
- **Artboards:** named exactly like the file. The export adds an `icon-` prefix; drop it.
- **`build-icons.js`:** `icon(index, 'name', …)`, with `index` the artboard number, in the section that fits (system, brand, drawn here, settings).
- **`packages.json`:** the key is the package, `"icon"` is the file name without `.svg`, `"name"` is the display name (one line; the first package using an icon names it), `"components"` lists the launch activities (see the README). Several packages may share an icon (`org.smarttube.beta` and `org.smarttube.stable`).
- **Drawables:** the generator names them like the files.

## 11. Process

The commands are in the README's "Adding an icon"; this is what each step decides.

1. **Reference.** Simple Icons for a brand, Material Symbols for a system or interface icon, the app's own icon otherwise. Pick the keyline shape (§2).
2. **Draw** in `build-icons.js` with the helpers, never by hand in VectorCraft:
   - `rr(x, y, w, h, r)` rounded rectangle, `circle(cx, cy, r)` circle: path data for `fill()`.
   - `fill(d)` a filled part; `fill(d, BRAND)` a Simple Icons logo, scaled onto the keyline.
   - `line(d, w)` a stroked line with round caps and joins; `rounded(d, w)` a filled polygon with round corners (§4).
   - `icon(i, name, add, cut, add2)` unites `add`, subtracts `cut`, then unites `add2` (a dot inside a hole, as in `button_mapper`).
   Then run the script on `source/icons.vectorcraft`.
3. **Export** the SVG into `svg/` (or the launcher's `design/icons` for `ui_*`).
4. **Map** the app's packages and launch activities in `packages.json`.
5. **Generate** with `tools/build_drawables.py`. It stops at an icon that breaks a measurable rule and names it, and warns when one looks small.
6. **Preview** with `tools/preview.py` and open `preview.html`. At 30 px, every gap is open and every detail is still there. At 56 px, the icon weighs the same as its neighbours. At 104 px, curves and corners are clean. Turn on the keyline to check the size against §2.
7. **Review** with the checklist, then commit the drawings, the SVG and the generated files.

## 12. Review checklist

- [ ] 24 × 24 artboard; no strokes, transforms, opacity, clip paths, masks, `fill="none"` or elements other than paths (all checked); one filled black path (not checked).
- [ ] Inside 2–22, with only round ends overshooting, by 0.2 at most (checked).
- [ ] Sized as its keyline shape; longer side 18 or more (warned); as heavy as its neighbours in the preview.
- [ ] Box centred within 0.5; a lopsided shape balanced as in §3.
- [ ] Strokes from the scale: 2.6, 2.4 in pairs, 2.2 for details, 2.8 for cut lines and lone arcs; round caps and joins.
- [ ] Corner radii from §5.
- [ ] Gaps, cut-outs and lines at least 1.4; dots at least Ø 2.
- [ ] Brand: the Simple Icons path through `BRAND`, proportions kept, simplified only as §8 allows, no wordmark.
- [ ] File, artboard and `packages.json` names match, in snake_case.
- [ ] Reads at 30 px in the preview.
- [ ] Generated files committed; `unittest` and `gradlew test` pass.

## Known exceptions

Existing icons that break a rule above. They stay as drawn until the owner decides.

| Icon | Rule | As built |
|---|---|---|
| `ui_trash` (launcher) | Keyline (§1) | The flat top of the handle is at 1.7, 0.3 past the keyline and not a round overshoot. |
| `ui_trash` (launcher) | Gap 1.4 (§6) | The gap between the lid and the body is 1.2. |
| `ui_chevron` (launcher) | Centring (§3), size (§2) | Its box sits 0.75 right of centre and its longer side is 15.6; it is an interface glyph used beside text. |
| `ui_plus` (launcher) | Size (§2) | Longer side 17.6, just under 18. |
| `ui_home` (launcher) | Cuts through an edge (§5) | The door's rounded lower corners end inside the house, so two sharp lips stick 0.4 into the doorway at its foot. |
| `analiti` | Centring (§3) | Its box sits 0.3 high and so does its mass (0.6 high); §3 would move it down about 0.3. |
| `xtra` | Square size (§2) | 19 × 19 with radius 5.5: hull 335, the heaviest solid silhouette of the set, 7% over the circle; 18.5 would match. |
| `ui_apps` | Square size (§2) | 18.4 × 18.4 (hull 336); a grid of nine tiles, so its ink (224) is still below the `lanternfish` square's (237). |
| `spotify` | Gap 1.4 (§6) | The gaps between its arcs are 1.15–1.2 (Simple Icons). |
| `play_store` | Gap and line 1.4 (§6) | The gaps between its four pieces are 1.2, and the pieces taper to sharp tips, 1.0 wide a unit from the end (Simple Icons). |
| `geforce_now` | Line and gap 1.4 (§6) | Its eye is drawn in lines 0.95 wide with gaps of 0.86–1.1 between them (Simple Icons). It is the first candidate for simplifying. |

## Appendix: as-built measurements

Measured on 2026-12-14 from the SVGs. Box: the exact bounds of the path, curves included. Offset: the box centre minus 12, 12. Hull: the area of the convex hull, a proxy for visual weight. Thinnest line and narrowest gap: the diameter of the smallest inscribed circle that touches the outline at two nearly opposite points, so strokes, walls, slots and the gaps between parts count, while the taper into a corner and a triangle's incircle do not; "–" means none under 8. Construction: from `build-icons.js`; brand logos are Simple Icons × 20/24.

| Icon | Set | x | y | w × h | Offset | Hull | Thinnest line | Narrowest gap | Construction |
|---|---|---|---|---|---|---|---|---|---|
| `analiti` | pack | 2.10–21.90 | 4.61–18.81 | 19.80 × 14.20 | +0.00, -0.29 | 236 | 2.38 | 4.50 | gauge arc r 8.5, stroke 2.8; needle 2.4; hub Ø 5.2 |
| `artemis` | pack | 2.03–21.97 | 2.03–21.97 | 19.94 × 19.94 | +0.00, +0.00 | 314 | – | 1.50 | circle Ø 20; dividers 1.5, cut |
| `button_mapper` | pack | 7.20–16.80 | 1.80–22.20 | 9.60 × 20.40 | +0.00, +0.00 | 176 | 1.55 | 1.70 | pill 9.6 × 20.4, r 4.8; ring Ø 6.2 cut with a Ø 2.1 dot; buttons 3.6 × 1.7, r 0.85, cut |
| `downloader` | pack | 3.20–20.80 | 2.20–21.30 | 17.60 × 19.10 | +0.00, -0.25 | 237 | 2.60 | 2.87 | arrow 2.6; tray 2.6, bend r 2 |
| `geforce_now` | pack | 2.00–22.00 | 5.39–18.61 | 20.00 × 13.23 | +0.00, +0.00 | 221 | 0.95 | 0.86 | Simple Icons |
| `just_player` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 4.62 | – | circle Ø 20; triangle cut, rounded 1.6 (r 0.8) |
| `lanternfish` | pack | 3.00–21.00 | 3.00–21.00 | 18.00 × 18.00 | +0.00, +0.00 | 316 | – | 1.60 | three squares 8.2, r 2.6, and a circle Ø 8.2; gaps 1.6 |
| `play_store` | pack | 3.02–20.98 | 2.00–22.00 | 17.96 × 20.00 | +0.00, +0.00 | 206 | 0.24 at its tips, 1.0 elsewhere | 1.22 | Simple Icons |
| `prime_video` | pack | 2.70–20.90 | 2.60–21.08 | 18.20 × 18.48 | -0.20, -0.16 | 222 | 2.19 | 0.52 where the arrowhead meets the smile | triangle rounded 2 (r 1); smile and arrowhead 2.2 |
| `smarttube` | pack | 2.00–22.00 | 3.50–21.50 | 20.00 × 18.00 | +0.00, +0.50 | 314 | 2.20 | 1.80 | screen 20 × 14, r 3.5; triangle cut, rounded 1.4 (r 0.7); stand 8 × 2.2, r 1.1 |
| `spotify` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 1.55 | 1.20 | Simple Icons |
| `stremio` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 216 | 3.79 | – | Simple Icons |
| `twitch` | pack | 3.43–20.57 | 2.00–22.00 | 17.14 × 20.00 | +0.00, +0.00 | 274 | 1.43 | 1.83 | Simple Icons |
| `vlc` | pack | 3.17–20.83 | 2.00–22.00 | 17.65 × 20.00 | +0.00, +0.00 | 213 | 1.85 | 2.63 | Simple Icons |
| `xtra` | pack | 2.50–21.50 | 2.50–21.50 | 19.00 × 19.00 | +0.00, +0.00 | 335 | 4.31 | 2.70 | square 19, r 5.5; X 2.8, cut |
| `youtube` | pack | 2.00–22.00 | 4.95–19.05 | 20.00 × 14.09 | +0.00, +0.00 | 265 | 4.12 | – | Simple Icons |
| `ui_apps` | launcher | 2.80–21.20 | 2.80–21.20 | 18.40 × 18.40 | +0.00, +0.00 | 336 | 5.20 | 1.45 | nine squares 5.2, r 1.6; gaps 1.4 |
| `ui_chevron` | launcher | 8.20–17.30 | 4.20–19.80 | 9.10 × 15.60 | +0.75, +0.00 | 88 | 2.60 | – | line 2.6 |
| `ui_home` | launcher | 2.20–21.80 | 2.20–21.80 | 19.60 × 19.60 | +0.00, +0.00 | 311 | 7.80 | 3.22 | pentagon rounded 2 (r 1); door 4 × 8, r 1.4, cut |
| `ui_image` | launcher | 2.50–21.50 | 3.50–20.50 | 19.00 × 17.00 | +0.00, +0.00 | 314 | 2.60 | 3.34 | frame 19 × 17, r 3.2; mountains rounded 1.2 (r 0.6) and sun Ø 3.4, cut |
| `ui_info` | launcher | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 1.71 | 2.48 | circle Ø 20; bar 2.5 × 7.2, r 1.25, and dot Ø 2.9, cut |
| `ui_move` | launcher | 2.60–21.40 | 3.00–21.00 | 18.80 × 18.00 | +0.00, +0.00 | 253 | 2.40 | 1.79 | two arrows 2.4 |
| `ui_plus` | launcher | 3.20–20.80 | 3.20–20.80 | 17.60 × 17.60 | +0.00, +0.00 | 173 | 2.60 | – | lines 2.6 |
| `ui_remove` | launcher | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 4.52 | 2.50 | circle Ø 20; bar 11 × 2.5, r 1.25, cut |
| `ui_settings` | launcher | 2.66–21.34 | 2.40–21.60 | 18.68 × 19.20 | +0.00, +0.00 | 287 | 3.59 | 7.20 | Material gear |
| `ui_sparkle` | launcher | 2.50–21.50 | 2.50–21.50 | 19.00 × 19.00 | +0.00, +0.00 | 180 | 0.25 at its cusps | – | four cusps, filled |
| `ui_star` | launcher | 2.15–21.85 | 2.30–21.15 | 19.70 × 18.84 | +0.00, -0.28 | 265 | 6.55 | – | star radii 9.2 and 4.3 on 12, 12.6, rounded 2.2 (r 1.1) |
| `ui_trash` | launcher | 3.50–20.50 | 1.70–21.50 | 17.00 × 19.80 | +0.00, -0.40 | 271 | 1.80 | 1.20 | lid 17 × 2.4, r 1.2; body 13 × 12.7, r 2.6; handle 1.8; slots 1.8 × 7.2, r 0.9, cut |
