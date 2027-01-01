# Icon guidelines

How every icon of the pack is built, and the launcher's interface icons too (`ui_*` in the launcher's `design/icons`), so that a new icon looks like it belongs. The numbers come from measuring the 28 existing icons (the 16 here, `lanternfish` included, and the launcher's 12 `ui_*`) on 2026-12-14; the measurements are in the [appendix](#appendix-as-built-measurements). Where the set disagrees with itself, this guide says which rule new icons follow, and [Known exceptions](#known-exceptions) lists the existing icons that break it. Existing icons stay as they are until the owner decides.

Units are the artboard's: 1 unit is 1.25 px at 30 px (the launcher's toolbar), 2.3 px at 56 px (an app card at rest) and 4.3 px at 104 px (a focused card).

## 1. Canvas and keyline

- **Artboard:** 24 × 24, origin top left, exported with `viewBox="0 0 24 24"`. The centre is 12, 12.
- **Keyline:** content stays inside 2–22, a 20 × 20 live area with 2 of padding on every side. Round ends may overshoot it by up to 0.2, as round letters overshoot the baseline, so they look as tall as flat edges; flat edges stay on or inside it.
- **Grid:** put edges, centres and widths on a 0.1 grid, so radii fall on 0.05. Place an edge on 0.05 only to centre an odd width on 12 (a 2.5 bar from 10.75 to 13.25). Points that come out of a construction, like a star's tips or a point on a tangent, keep their computed values.

`build_drawables.py` checks the viewBox and the keyline with its overshoot.

## 2. Keyline shapes

Shapes of different proportions get different sizes, so that they carry the same visual weight. The anchor is the Ø20 circle: a filled silhouette covers about 314 units² (its convex hull), and the solid shapes of the set land within a few percent of it.

| Shape | Size (w × h) | Hull | In the set |
|---|---|---|---|
| Circle | Ø 20, on the keyline | 314 | `ui_info`, `ui_remove`, `spotify`, `xtra`, `artemis`, and `analiti` with its bars' square corner (hull 335); the `ui_settings` gear is 18.7 × 19.2 to its tooth tips |
| Square | 18 × 18 (3–21), radius up to 3 | 316 | `ui_apps` 18.4; `downloader`'s D 18.3 × 17.8 |
| Square, large radius | 18.5 × 18.5 when the radius is 5 or more, since the corners lose area | 321 | none yet |
| Portrait | 20 tall; 16 wide when solid, up to 18 when the outline narrows (a cone, a triangle, a bubble with a tail) | 176–274 | `twitch` 17.1, `vlc` 17.7, `play_store` 18.0, `ui_trash` 17 × 19.3, `button_mapper` 11 (the remote), `just_player`'s triangle 15.7 |
| Landscape | 19–20 wide, 14–17 tall | 221–314 | `ui_image` 19 × 17, `smarttube` 20 × 12.7 plus its stand (20 × 15.7), `youtube` 20 × 14.1, `geforce_now` 20 × 13.2 |
| Diagonal (diamond, star, sparkle) | tips on or near the keyline, 19–20 | 180–265 | `stremio` 20, `ui_star` 19.7 × 18.8, `ui_sparkle` 19 |
| Open line glyph | 18–19 on the longer side | 113–253 | `ui_plus` 18, `ui_chevron` 10.3 × 18, `ui_move` 18.8 × 18, `prime_video` 18.2 × 18.5 |

- Pick the shape by the object's outline, then size it from the table. A square never fills 20 × 20: it would look bigger than the circles.
- The longer side is at least 18. Below that an icon looks small next to the others, and `build_drawables.py` warns.

## 3. Optical centring

- Centre the bounding box on 12, 12. Most of the set is centred exactly, and every icon within 0.5.
- A shape whose mass sits at one end moves its box up to 0.5 the other way, so the mass comes nearer the centre without the box drifting far: `ui_trash` sits 0.35 high and `ui_star` 0.3 high, because their mass sits low in their box (the body, the star's centre at 12.6); `just_player`'s triangle sits 0.5 right, its mass being at its flat side.
- A play triangle inside a shape is centred on its centroid, not its box: so the box sits about a sixth of the triangle's width right of the container's centre.

## 4. Strokes

Lines are drawn as strokes with round caps and round joins, then outlined and united into the filled shape (`line()` and `merge()` in `build-icons.js`). No stroke reaches the SVG: the generator rejects stroke attributes.

| Weight | Use | In the set |
|---|---|---|
| 2.6 | The standard line | `ui_plus`, `ui_chevron` |
| 2.4 | Lines in pairs, or inside another shape | the two arrows of `ui_move`, the bands of `analiti` (2.38) |
| 2.2 | A detail line beside a filled mass | the smile and arrowhead of `prime_video` |
| 2.8 | A lone long arc, and a line cut out of a filled shape | none in the set now |
| 1.5–1.8 | Small inner details only | the handle of `ui_trash` (1.8), its slots (1.8, cut), the S of `smarttube` (1.6, cut) |

- A cut-out line is one step heavier than a drawn line, because on a dark TV the light glyph bleeds into a dark cut and it reads thinner than it is.
- Nothing is thinner than 1.4 (see §6).
- `rounded(d, w)` rounds a filled polygon by stroking it: the corners get a radius of w / 2 and the shape grows by w / 2 on every side, so draw the polygon w / 2 inside the outline you want.

## 5. Corners

**Outer radii**

- Squares: about 0.3 of the side. `ui_apps` tiles 1.6 on 5.2.
- Rectangles (screens, frames, bodies): 0.2–0.25 of the shorter side. `ui_image` 3.2 on 17, `ui_trash` body 2.6 on 12.1, `smarttube` 2.6 on 12.7, `button_mapper` 3.2 on 11.
- Bars and pills up to 3 thick, and long round bodies: fully round, the radius half the thickness. `ui_trash` lid 1.2 on 2.4, `smarttube` stand 0.7 on 1.4, the bars of `ui_info` and `ui_remove` 1.25 on 2.5.
- Polygons rounded with `rounded()`: 1.0–1.1 for a polygon 15 or more across (`ui_star` 1.1, `ui_home` and the `prime_video` triangle 1.0), 0.7–0.8 for a play triangle 5–8 tall, 0.6 for small details (the mountains of `ui_image`). A shape drawn as one outline can have its outer corners rounded afterwards with `roundCorners()`: 0.5 for `downloader`.
- Line ends and joins: half the stroke, 1.1–1.4.
- No sharp outer corners in drawn icons, except cusps that are the motif (`ui_sparkle`). Brand logos keep their own corners.

**Inner radii**

- Cut-outs follow the same rules as shapes: slots are pills (`ui_trash` slots 0.9 on 1.8, `button_mapper` keys 0.7 on 2.2), the `ui_home` door is 1.4 on 4.
- A bent wall is concentric: inner radius = outer radius − wall, down to 0. The `ui_trash` handle on 1.4, so 2.3 and 0.5.
- Where a round join turns, the inside corner stays sharp. That is expected: only the outside is rounded.
- A cut that opens through an edge, like a door, runs past that edge by at least its corner radius, so its rounded ends fall outside the shape and leave no spurs.

## 6. Minimum sizes

At 30 px one unit is 1.25 px. Anti-aliasing blurs about a pixel, and on a TV the light glyph glows into the dark around it, so a dark gap under about 1.75 px reads as a smudge and a light line under that thins to grey. Hence:

| What | Minimum | Measured in the drawn icons |
|---|---|---|
| Gap between separate parts | 1.4, better 1.6 | 1.4 `ui_apps`, 1.6 the `smarttube` stand, 1.8 `ui_move` |
| Cut-out (hole or slot), across its narrow side | 1.4 | 1.4 the opening under `ui_trash`'s handle, 1.5 the gap under `downloader`'s arrow, 1.6 the `smarttube` S, 1.8 `ui_trash` slots, 2.2 `button_mapper` keys, 2.5 `ui_info` bar, 2.5 the `lanternfish` eye |
| Line or wall | 1.4 | 1.8 `button_mapper` between its keys, 1.4 `downloader` under its arrow, 1.65 `ui_info` between its dot and bar, 1.8 `ui_trash` handle |
| Dot | Ø 2 | Ø 2.9 `ui_info`, Ø 3.4 `ui_image` sun |

A detail smaller than these drops out at 30 px: leave it out or make it bigger. These minimums are for the icons drawn here; an app's own logo keeps its details as its makers draw them (§8).

## 7. Fill

- One filled shape per icon: a single `<path>` (subpaths are fine) after `unite` and `minusFront`. The set has one path per file.
- Black (`#000000`) in the drawings and the SVGs. The generator writes the drawables white (`#FFFFFFFF`) and Lanternfish tints them. No second colour, opacity or gradient.
- Nonzero winding: the pathfinder gives holes the opposite direction, so they stay open. `fill-rule="evenodd"`, on the path or the `<svg>`, is carried into the drawable for a logo that needs it; nothing in the set uses it.
- Only filled paths: no `<circle>`, `<rect>`, `<use>`, `<image>`, `transform`, strokes, `fill="none"`, `opacity`, `fill-opacity`, `clip-path` or `mask`. The generator rejects each of them, since the drawable would drop them or draw them wrongly. It does not check the fill colour or the number of paths: those are for the review.

## 8. Brand logos

- **Source:** the brand's path from [Simple Icons](https://simpleicons.org) (CC0), pasted as `fill(d, BRAND)`. Simple Icons draws on a 24 box with the longer side 24; `BRAND` scales it by 20 / 24 and moves it by 2, 2, so the longer side lands on the keyline and the logo stays centred. Every brand logo in the set measures 20 on its longer side and is centred exactly.
- **Proportions:** keep them. Logos are not stretched to a keyline shape; the shorter side is whatever the logo gives (13.2 to 20 in the set).
- **Never simplify:** an app's icon in this pack is the app's own icon in one colour, as the themed icons on a Pixel are. Keep a logo as its makers draw it, even where a gap or a line is under the minimums of §6. Under them today: `spotify` (gaps 1.15–1.2), `play_store` (gaps 1.2, pieces that taper to tips), `geforce_now` (lines 0.95, gaps 0.86–1.1) and `xtra` (its ring, 0.97).
- **The app's own themed icon** is the model when the app ships one (the one-colour icon a Pixel shows): draw it here after it, on this keyline, never paste its path (`xtra`, `artemis`, `just_player`). Icons carry no credit: brand logos come from Simple Icons, which is CC0.
- **Wordmarks:** none. Letters at 20 units can't be read at 30 px. Use the brand's symbol; when the brand has only a wordmark, draw a symbol from its app icon with these rules, as `prime_video` does (play triangle and smile instead of the "prime video" lettering).
- Apps with neither a Simple Icons logo nor a themed icon are drawn here as their app icon in one colour (`smarttube`, `analiti`, `button_mapper`, `downloader`; `prime_video` draws a symbol, since its icon is a wordmark): the same motif and silhouette, not a new design, with every rule of this guide.
- The logos stay their owners' trademarks, used only to show which app each icon is for; an icon is removed when its owner asks (the README and the landing page say so).

## 9. System and interface icons

- System apps and interface icons follow the shapes of [Material Symbols](https://fonts.google.com/icons) (Apache 2.0), filled style: use its metaphor and silhouette, then rebuild it with the helpers on this keyline, stroke scale and radii. A Material path that already fits may be pasted as it is, as `ui_settings` is.
- The launcher's interface icons (`ui_*`) live in the launcher's `design/icons`; its own icon is in the pack as `lanternfish`, a copy of the launcher's `design/icons/launcher.svg`. Keep both copies of Marea in sync. The four tiles belong only to the pack's own app icon and TV banner. They are drawn in the same `build-icons.js` and follow this guide.

## 10. Naming

- **Files:** `svg/<name>.svg`, with `name` in lowercase snake_case (`a-z`, `0-9`, `_`, starting with a letter), as Android resource names require. App icons are named after the app (`prime_video`, `geforce_now`), not the package. Interface icons are `ui_<thing>`; the launcher's own icon is `lanternfish` here, `launcher` in the launcher's repository.
- **Artboards:** named exactly like the file. The export adds an `icon-` prefix; drop it.
- **`build-icons.js`:** `icon(index, 'name', …)`, with `index` the artboard number, in the section that fits (system, brand, drawn here, settings).
- **`packages.json`:** the key is the package, `"icon"` is the file name without `.svg`, `"name"` is the display name (one line; the first package using an icon names it), `"components"` lists the launch activities (see [CONTRIBUTING.md](CONTRIBUTING.md)). Several packages may share an icon (`org.smarttube.beta` and `org.smarttube.stable`).
- **Drawables:** the generator names them like the files.

## 11. Process

The commands are in [CONTRIBUTING.md](CONTRIBUTING.md)'s "Adding an icon"; this is what each step decides.

1. **Reference.** Simple Icons for a brand, Material Symbols for a system or interface icon, the app's own icon otherwise. Pick the keyline shape (§2).
2. **Draw** in `build-icons.js` with the helpers, never by hand in VectorCraft:
   - `rr(x, y, w, h, r)` rounded rectangle, `circle(cx, cy, r)` circle: path data for `fill()`.
   - `fill(d)` a filled part; `fill(d, BRAND)` a Simple Icons logo, scaled onto the keyline.
   - `line(d, w)` a stroked line with round caps and joins; `rounded(d, w)` a filled polygon with round corners (§4).
   - `icon(i, name, add, cut, add2)` unites `add`, subtracts `cut`, then unites `add2` (a dot inside a hole, as in `button_mapper`).
   Then run the script on `source/icons.vectorcraft`.
3. **Export** the SVG into `svg/` (or the launcher's `design/icons` for `ui_*`). VectorCraft writes a shape with only straight edges as a `<polygon>`, which the generator refuses: write it as a `<path>` (`M x y L … Z`), as `just_player` is.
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
- [ ] Drawn here: gaps, cut-outs and lines at least 1.4; dots at least Ø 2.
- [ ] Brand: the Simple Icons path through `BRAND`, or the app's own themed icon, kept as drawn (never simplified), no wordmark.
- [ ] File, artboard and `packages.json` names match, in snake_case.
- [ ] Reads at 30 px in the preview.
- [ ] Generated files committed; `unittest` and `gradlew test` pass.

## Known exceptions

Existing icons that break a rule above. They stay as drawn until the owner decides.

| Icon | Rule | As built |
|---|---|---|
| `ui_apps` | Square size (§2) | 18.4 × 18.4 (hull 336); a grid of nine tiles, so its ink (224) is still well below a solid 18 square's. |
| `xplore` | Minimum line (§6) | The two tree lines are 1.2 cuts, under the 1.4 minimum: at 1.4 they would outweigh the small folders they lead to. Every wall between cuts is still at least 1.4. |
| `xtra_tv` | Minimums (§6) | Its four parts touch at the corners of the crossing, with no wall or gap there: the two beams keep their edges unbroken, so the eye reads them whole across the negative space. |
| `cathode` | Kept as drawn (§8) | Andrian's own app. In one colour its mark, three beams cropped by a square, falls into shards, so it is redrawn: a circle crops the beams, each is kept only where it opens out from its side of the play triangle, and the triangle is larger. |
| `halation` | Kept as drawn (§8) | Andrian's own app. Its one-colour layer has a ring that would be 0.8 wide here and a second ring at 40 % opacity, which one solid ink can't show: the faint ring is left out and the ring is a 1.4 wall on the keyline, round a lamp Ø 8.8. |

## Appendix: as-built measurements

Measured on 2026-12-14 from the SVGs of the first 28 icons. The 16 logos added later the same day (`netflix`, `apple_tv`, `hbo_max`, `paramount_plus`, `crunchyroll`, `dazn`, `youtube_kids`, `plex`, `kodi`, `jellyfin`, `emby`, `youtube_music`, `deezer`, `tidal`, `steam_link`, `retroarch`) are Simple Icons logos placed by `BRAND`, so each measures 20 on its longer side and is centred. The apps Simple Icons lacks (`disney_plus`, `pluto_tv`, `raiplay`, `mediaset_infinity`, `now`, `tv_bro`, and `hbo_max`'s two-line icon) are traced from the app's icon in one colour, small lettering and hairlines left out, and fitted the same way; `prime_video` stacks Simple Icons' letters in two lines as its app icon does, and `plex`, `moonlight`, `discovery_plus` (its D and globe), `send_files_to_tv` (its broken double arrow) and `xplore` (after Andrian's sketch: one folder 20 × 15.5 with, in negative, two small folders whose tree lines run out through its left wall and an open-end wrench on the diagonal whose handle runs out through its bottom edge) are drawn here, keeping their icons' key elements. A third batch, also on 2026-12-14: Simple Icons logos placed by `BRAND` (`tubi`, `mubi`, `ted`, `pandora`, `anydesk`, `nordvpn`, `surfshark`, `expressvpn`, `protonvpn`, `tailscale`) and `iheartradio` (its heart only, the lettering left out, fitted to 20); traced and fitted as above (`hulu`, `peacock`, `rakuten_tv`, `timvision`, `la7`, `red_bull_tv`, `tivimate`, `amazon_music`, `tunein`, `raiplay_sound`, `parsec`, `airconsole` its A only, `airscreen`). Where one shape stands in front of another of the same ink, a 1.4 gap is cut around the front one so they don't merge: `la7` (the 7 before its band), `red_bull_tv` (the bull before the sun, drawn as a disc where the icon's brushed sun is) and `parsec` (two cards, the back one moved further out so its edge stays 1.4 wide after the gap). Drawn here: `xtra_tv` (redrawn on 2026-12-15 after the app's new mark: two beams of light crossing in an X, 20 × 20, their ends cut straight by the tile, the crossing left out as negative space where the app makes it lighter), `youtube_tv` (SmartTube's screen and stand with the play triangle cut out) and `teamviewer_qs` (TeamViewer's Ø 20 circle with its double arrow cut out; the small person badge is under the minimums and left out). A fourth batch, also on 2026-12-14: Simple Icons logos placed by `BRAND` (`dolphin`, `fubo`, `itvx`, `localsend`, `viaplay`, `wireguard`, `zdf`); traced and fitted as above (`ard_mediathek` its ARD and 1, `arte`, `bbc_iplayer` the BBC blocks over its play mark, `boosteroid`, `canal_plus` its plus, `chili` the disc with the chili cut out, `france_tv`, `joyn`, `lemuroid` its two buttons and mouth, `mx_player`, `ppsspp`, `projectivy` the projector with its gear, `rtve_play` its "rtve" only, since "play" is set in a hairline font, `skyshowtime`, `smarters_pro`, `viki`). Box: the exact bounds of the path, curves included. Offset: the box centre minus 12, 12. Hull: the area of the convex hull, a proxy for visual weight. Thinnest line and narrowest gap: the diameter of the smallest inscribed circle that touches the outline at two nearly opposite points, so strokes, walls, slots and the gaps between parts count, while the taper into a corner and a triangle's incircle do not; "–" means none under 8. Construction: from `build-icons.js`; brand logos are Simple Icons × 20/24.

| Icon | Set | x | y | w × h | Offset | Hull | Thinnest line | Narrowest gap | Construction |
|---|---|---|---|---|---|---|---|---|---|
| `analiti` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 335 | 2.38 | 2.38 | bands 2.38 around a Ø 5.7 hole, 2.38 apart: bars from the left, rings round the hole |
| `artemis` | pack | 2.01–21.99 | 2.01–21.99 | 19.98 × 19.98 | +0.00, +0.00 | 314 | – | 0.85 | circle Ø 20; its monochrome layer's dividers 0.85, cut |
| `button_mapper` | pack | 6.50–17.50 | 2.00–22.00 | 11.00 × 20.00 | +0.00, +0.00 | 211 | 1.80 | 1.80 | remote 11 × 20, r 3.2; d-pad ring (hole Ø 7.2 round an OK button Ø 3.6); four keys 2.2, r 0.7, cut |
| `downloader` | pack | 3.24–21.50 | 3.12–20.88 | 18.26 × 17.76 | +0.37, +0.00 | 272 | 1.40 | 1.50 | D 16.3 × 17.8 with its counter cut; arrowhead 10.8 wide, 0.35 above the app's; gap under it 1.5, cut; corners r 0.5 |
| `geforce_now` | pack | 2.00–22.00 | 5.39–18.61 | 20.00 × 13.23 | +0.00, +0.00 | 221 | 0.95 | 0.86 | Simple Icons |
| `just_player` | pack | 4.64–20.36 | 2.00–22.00 | 15.71 × 20.00 | +0.50, +0.00 | 157 | – | – | Material's play triangle, its monochrome layer, 20 tall |
| `lanternfish` | pack | 1.89–22.02 | 1.99–21.90 | 20.12 × 19.91 | -0.04, -0.05 | 321 | 2.00 | 1.60 | Original anglerfish, replaced on 2026-12-18 by Marea (20 × 17.15, centred, with a Ø 2.49 eye). Original construction: the body one outline (belly r 8.8, head flat at 8.1, mouth's back at 15.1, jaw at slope -0.56; corners r 0.9, mouth 0.7); tail rounded 1.7 (tips 0.85); lure a 2.0 line arched r 5.1 to a light Ø 5.2; eye a 1.6 ring cut round a pupil Ø 2.2; only round ends pass the keyline, by 0.11 at most |
| `play_store` | pack | 3.02–20.98 | 2.00–22.00 | 17.96 × 20.00 | +0.00, +0.00 | 206 | 0.24 at its tips, 1.0 elsewhere | 1.22 | Simple Icons |
| `prime_video` | pack | 2.70–20.90 | 2.60–21.08 | 18.20 × 18.48 | -0.20, -0.16 | 222 | 2.19 | 0.52 where the arrowhead meets the smile | triangle rounded 2 (r 1); smile and arrowhead 2.2 |
| `smarttube` | pack | 2.00–22.00 | 4.15–19.85 | 20.00 × 15.70 | +0.00, +0.00 | 293 | 1.40 | 1.60 | screen 20 × 12.7, r 2.6; S 1.6, cut; stand 12.9 × 1.4, 1.6 below |
| `spotify` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 1.55 | 1.20 | Simple Icons |
| `stremio` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 216 | 3.79 | – | Simple Icons |
| `twitch` | pack | 3.43–20.57 | 2.00–22.00 | 17.14 × 20.00 | +0.00, +0.00 | 274 | 1.43 | 1.83 | Simple Icons |
| `vlc` | pack | 3.17–20.83 | 2.00–22.00 | 17.65 × 20.00 | +0.00, +0.00 | 213 | 1.85 | 2.63 | Simple Icons |
| `xtra` | pack | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 0.97 | – | Xtra's monochrome layer × 10/257.5: ring r 9.52, stroke 0.97, and its mark |
| `youtube` | pack | 2.00–22.00 | 4.95–19.05 | 20.00 × 14.09 | +0.00, +0.00 | 265 | 4.12 | – | Simple Icons |
| `ui_apps` | launcher | 2.80–21.20 | 2.80–21.20 | 18.40 × 18.40 | +0.00, +0.00 | 336 | 5.20 | 1.45 | nine squares 5.2, r 1.6; gaps 1.4 |
| `ui_chevron` | launcher | 6.85–17.15 | 3.00–21.00 | 10.30 × 18.00 | +0.00, +0.00 | 113 | 2.60 | – | line 2.6 |
| `ui_home` | launcher | 2.20–21.80 | 2.20–21.80 | 19.60 × 19.60 | +0.00, +0.00 | 311 | 7.80 | 4.00 | pentagon rounded 2 (r 1); door 4 × 9.2, r 1.4, cut through the house's foot |
| `ui_image` | launcher | 2.50–21.50 | 3.50–20.50 | 19.00 × 17.00 | +0.00, +0.00 | 314 | 2.60 | 3.34 | frame 19 × 17, r 3.2; mountains rounded 1.2 (r 0.6) and sun Ø 3.4, cut |
| `ui_info` | launcher | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 1.71 | 2.48 | circle Ø 20; bar 2.5 × 7.2, r 1.25, and dot Ø 2.9, cut |
| `ui_move` | launcher | 2.60–21.40 | 3.00–21.00 | 18.80 × 18.00 | +0.00, +0.00 | 253 | 2.40 | 1.79 | two arrows 2.4 |
| `ui_plus` | launcher | 3.00–21.00 | 3.00–21.00 | 18.00 × 18.00 | +0.00, +0.00 | 181 | 2.60 | – | lines 2.6 |
| `ui_remove` | launcher | 2.00–22.00 | 2.00–22.00 | 20.00 × 20.00 | +0.00, +0.00 | 314 | 4.52 | 2.50 | circle Ø 20; bar 11 × 2.5, r 1.25, cut |
| `ui_settings` | launcher | 2.66–21.34 | 2.40–21.60 | 18.68 × 19.20 | +0.00, +0.00 | 287 | 3.59 | 7.20 | Material gear |
| `ui_sparkle` | launcher | 2.50–21.50 | 2.50–21.50 | 19.00 × 19.00 | +0.00, +0.00 | 180 | 0.25 at its cusps | – | four cusps, filled |
| `ui_star` | launcher | 2.15–21.85 | 2.30–21.15 | 19.70 × 18.84 | +0.00, -0.28 | 265 | 6.55 | – | star radii 9.2 and 4.3 on 12, 12.6, rounded 2.2 (r 1.1) |
| `ui_trash` | launcher | 3.50–20.50 | 2.00–21.30 | 17.00 × 19.30 | +0.00, -0.35 | 265 | 1.80 | 1.40 under the handle | lid 17 × 2.4, r 1.2; body 13 × 12.1, r 2.6, 1.6 below the lid; handle 1.8, its top on the keyline; slots 1.8 × 7.2, r 0.9, cut |
