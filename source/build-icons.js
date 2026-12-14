// Builds the Lanternfish icon set in the open VectorCraft document: one 24 x 24 artboard per icon
// (6 per row, 48 pt apart), every icon a single filled black shape on a 2 px keyline (content in 2..22).
// Strokes are drawn with round caps and joins, outlined and united, so corners and ends stay round.
// Brand logos come from Simple Icons (CC0), system icons follow Material's shapes (Apache 2.0),
// the rest are drawn here. Run with script.run {path}; artboard names are the file names the export uses.

var BLACK = '#000000';
var COLS = 6, STEP = 48;
var BRAND = { k: 20 / 24, dx: 2, dy: 2 };   // brand logos fill 24: scale them onto the 20 keyline

function origin(i) { return [(i % COLS) * STEP, Math.floor(i / COLS) * STEP]; }
function fmt(v) { return String(Math.round(v * 10000) / 10000); }

// Scale SVG path data by k, then move it by (tx, ty); arc flags and rotations stay as they are.
function transformPath(d, k, tx, ty) {
  var tokens = d.match(/[MmLlHhVvCcSsQqTtAaZz]|-?(?:\d+\.?\d*|\.\d+)(?:e-?\d+)?/g);
  var out = [], cmd = 'M', argi = 0, i = 0;
  while (i < tokens.length) {
    var t = tokens[i];
    if (/^[A-Za-z]$/.test(t)) { cmd = t; argi = 0; out.push(t); i++; continue; }
    var abs = cmd === cmd.toUpperCase(), C = cmd.toUpperCase(), v;
    if (C === 'A') {
      var pos = argi % 7;
      if (pos === 3 || pos === 4) {           // flags may be glued to what follows: "01-1"
        out.push(t.charAt(0));
        var rest = t.substring(1);
        argi++;
        if (rest.length) { tokens[i] = rest; } else { i++; }
        continue;
      }
      if (pos === 2) { out.push(t); argi++; i++; continue; }
      v = parseFloat(t) * k;
      if (abs && pos === 5) v += tx;
      if (abs && pos === 6) v += ty;
    } else {
      v = parseFloat(t) * k;
      if (abs) {
        if (C === 'H') v += tx;
        else if (C === 'V') v += ty;
        else v += (argi % 2 === 0) ? tx : ty;
      }
    }
    out.push(fmt(v)); argi++; i++;
  }
  return out.join(' ');
}

function rr(x, y, w, h, r) {
  return 'M' + (x + r) + ' ' + y + ' H' + (x + w - r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + w) + ' ' + (y + r) +
    ' V' + (y + h - r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + w - r) + ' ' + (y + h) + ' H' + (x + r) +
    ' A' + r + ' ' + r + ' 0 0 1 ' + x + ' ' + (y + h - r) + ' V' + (y + r) + ' A' + r + ' ' + r + ' 0 0 1 ' + (x + r) + ' ' + y + ' Z';
}
function circle(cx, cy, r) {
  return 'M' + (cx - r) + ' ' + cy + ' A' + r + ' ' + r + ' 0 1 0 ' + (cx + r) + ' ' + cy +
    ' A' + r + ' ' + r + ' 0 1 0 ' + (cx - r) + ' ' + cy + ' Z';
}
function fill(d, t) { return { d: d, k: t ? t.k : 1, dx: t ? t.dx : 0, dy: t ? t.dy : 0 }; }
function line(d, w) { return { d: d, stroke: w }; }
function rounded(d, w) { return { d: d, stroke: w, fill: true }; }   // a filled shape with round corners

function create(i, p) {
  var o = origin(i);
  var id = vc.run('path.create', { d: transformPath(p.d, p.k || 1, o[0] + (p.dx || 0), o[1] + (p.dy || 0)) }).id;
  if (p.stroke) {
    vc.run('paint.setFill', p.fill ? { ids: [id], objectOnly: true, color: BLACK } : { ids: [id], objectOnly: true, none: true });
    vc.run('paint.setStroke', { ids: [id], objectOnly: true, color: BLACK });
    vc.run('stroke.set', { ids: [id], objectOnly: true, weight: p.stroke, cap: 'round', join: 'round' });
  } else {
    vc.run('paint.setFill', { ids: [id], objectOnly: true, color: BLACK });
    vc.run('paint.setStroke', { ids: [id], objectOnly: true, none: true });
  }
  return { id: id, stroked: !!p.stroke };
}

// Draw the parts, outline their strokes and unite them into one shape.
function merge(i, parts) {
  var ids = [], stroked = false;
  for (var n = 0; n < parts.length; n++) {
    var m = create(i, parts[n]);
    if (m.stroked) {
      stroked = true;
      vc.run('select.set', { ids: [m.id] });
      ids = ids.concat(vc.run('object.path.outlineStroke', {}).ids);
    } else {
      ids.push(m.id);
    }
  }
  if (ids.length === 1 && !stroked) return ids[0];
  return vc.run('object.pathfinder.unite', { ids: ids }).ids[0];
}

var names = [];
function icon(i, name, add, cut, add2) {
  var shape = merge(i, add);
  if (cut) {
    var cutter = merge(i, cut);
    shape = vc.run('object.pathfinder.minusFront', { ids: [shape, cutter] }).ids[0];
  }
  if (add2) {
    var extra = merge(i, add2);
    shape = vc.run('object.pathfinder.unite', { ids: [shape, extra] }).ids[0];
  }
  names.push({ index: i, name: name });
  return shape;
}

function sel(ids) { vc.run('select.set', { ids: ids }); }
function one(ids) { return ids.length === 1 ? ids[0] : vc.run('object.pathfinder.unite', { ids: ids }).ids[0]; }
function offset(id, d) { sel([id]); return one(vc.run('object.path.offsetPath', { offset: d, joins: 'round' }).ids); }
// Rounds the outer corners of a finished shape to r (an opening: inset by r, then outset by r).
function roundCorners(id, r) { var a = offset(id, -r); sel([id]); vc.run('edit.clear', {}); var b = offset(a, r); sel([a]); vc.run('edit.clear', {}); return b; }

// ---------------------------------------------------------------------------------------- system
var apps = [];
[2.8, 9.4, 16].forEach(function (y) { [2.8, 9.4, 16].forEach(function (x) { apps.push(fill(rr(x, y, 5.2, 5.2, 1.6))); }); });
icon(0, 'ui_apps', apps);
icon(1, 'ui_settings', [fill('M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.49.49 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.48.48 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96a.49.49 0 0 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61zM12 15.6A3.6 3.6 0 1 1 12 8.4a3.6 3.6 0 0 1 0 7.2z')]);
var star = [];
for (var s = 0; s < 10; s++) {
  var a = (-90 + s * 36) * Math.PI / 180, rad = s % 2 === 0 ? 9.2 : 4.3;
  star.push(fmt(12 + rad * Math.cos(a)) + ' ' + fmt(12.6 + rad * Math.sin(a)));
}
icon(2, 'ui_star', [rounded('M' + star.join(' L') + ' Z', 2.2)]);
icon(3, 'ui_info', [fill(circle(12, 12, 10))], [fill(rr(10.75, 10.4, 2.5, 7.2, 1.25)), fill(circle(12, 7.3, 1.45))]);
icon(4, 'ui_trash', [fill(rr(3.5, 5.2, 17, 2.4, 1.2)), fill(rr(5.5, 8.8, 13, 12.7, 2.6)),
  line('M9.6 5.2 V4 A1.4 1.4 0 0 1 11 2.6 H13 A1.4 1.4 0 0 1 14.4 4 V5.2', 1.8)],
  [fill(rr(9.2, 11.6, 1.8, 7.2, 0.9)), fill(rr(13, 11.6, 1.8, 7.2, 0.9))]);
icon(5, 'ui_plus', [line('M12 4.5 V19.5 M4.5 12 H19.5', 2.6)]);
icon(6, 'ui_move', [line('M3.8 8 H19.6 M15.6 4.2 L19.6 8 L15.6 11.8', 2.4), line('M20.2 16 H4.4 M8.4 12.2 L4.4 16 L8.4 19.8', 2.4)]);
icon(7, 'ui_remove', [fill(circle(12, 12, 10))], [fill(rr(6.5, 10.75, 11, 2.5, 1.25))]);

// --------------------------------------------------------------------------------- brand (CC0)
icon(8, 'stremio', [fill('M12 0a1.2 1.2 0 0 0-.85.354L.353 11.15c-.47.47-.47 1.227 0 1.697L11.15 23.647a1.2 1.2 0 0 0 1.7 0l10.797-10.8c.47-.47.47-1.226 0-1.696L12.85.354A1.2 1.2 0 0 0 12 0zm-1.674 7.586a.2.2 0 0 1 .002 0 .2.2 0 0 1 .129.04l5.729 4.214a.2.2 0 0 1 0 .323l-5.73 4.213a.2.2 0 0 1-.317-.16v-8.43a.2.2 0 0 1 .187-.2z', BRAND)]);
icon(9, 'twitch', [fill('M11.571 4.714h1.715v5.143H11.57zm4.715 0H18v5.143h-1.714zM6 0L1.714 4.286v15.428h5.143V24l4.286-4.286h3.428L22.286 12V0zm14.571 11.143l-3.428 3.428h-3.429l-3 3v-3H6.857V1.714h13.714Z', BRAND)]);
icon(10, 'youtube', [fill('M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z', BRAND)]);
icon(11, 'spotify', [fill('M12 0C5.4 0 0 5.4 0 12s5.4 12 12 12 12-5.4 12-12S18.66 0 12 0zm5.521 17.34c-.24.359-.66.48-1.021.24-2.82-1.74-6.36-2.101-10.561-1.141-.418.122-.779-.179-.899-.539-.12-.421.18-.78.54-.9 4.56-1.021 8.52-.6 11.64 1.32.42.18.479.659.301 1.02zm1.44-3.3c-.301.42-.841.6-1.262.3-3.239-1.98-8.159-2.58-11.939-1.38-.479.12-1.02-.12-1.14-.6-.12-.48.12-1.021.6-1.141C9.6 9.9 15 10.561 18.72 12.84c.361.181.54.78.241 1.2zm.12-3.36C15.24 8.4 8.82 8.16 5.16 9.301c-.6.179-1.2-.181-1.38-.721-.18-.601.18-1.2.72-1.381 4.26-1.26 11.28-1.02 15.721 1.621.539.3.719 1.02.419 1.56-.299.421-1.02.599-1.559.3z', BRAND)]);
icon(12, 'vlc', [fill('M12.0319 0c-.8823 0-1.0545.136-1.0545.136-.1738.056-.3556.255-.4105.43L9.683 3.3808c.4729.1729 1.3222.4266 2.2337.4266 1.0987 0 2.017-.3494 2.3763-.5075L13.4352.566c-.055-.1755-.237-.3707-.4067-.4374 0 0-.1142-.1286-.9966-.1286zm3.5645 7.455c-.3601.34-1.3276.9373-3.6797.9373-2.2929 0-3.189-.5678-3.5213-.9113l-1.3887 4.4227c.2272.3614 1.2539 1.5594 4.8847 1.5594 3.7569 0 4.8539-1.3467 5.0649-1.6737zm-8.5897 4.4487l-1.0025 3.1922H4.3428c-.2486 0-.5097.1932-.5826.4315l-2.334 7.6317a.3962.3962 0 0 0-.0169.1537c-.0008.0053-.002.0099-.002.016 0 .0839.0233.226.0233.226.0322.2456.2612.4452.5098.4452h20.1192c.2487 0 .4768-.1994.5098-.4453 0 0 .0234-.142.0234-.226a.0245.0245 0 0 0-.0025-.01.3201.3201 0 0 0 .0024-.0313.4096.4096 0 0 0-.019-.1282l-2.3339-7.6318c-.0729-.2383-.334-.4314-.5826-.4314h-1.6636l.2005.6391c-.2407.4854-1.4886 2.38-6.3027 2.38-4.6003 0-5.8288-1.73-6.1107-2.3072z', BRAND)]);
icon(13, 'play_store', [fill('M22.018 13.298l-3.919 2.218-3.515-3.493 3.543-3.521 3.891 2.202a1.49 1.49 0 0 1 0 2.594zM1.337.924a1.486 1.486 0 0 0-.112.568v21.017c0 .217.045.419.124.6l11.155-11.087L1.337.924zm12.207 10.065l3.258-3.238L3.45.195a1.466 1.466 0 0 0-.946-.179l11.04 10.973zm0 2.067l-11 10.933c.298.036.612-.016.906-.183l13.324-7.54-3.23-3.21z', BRAND)]);
icon(14, 'geforce_now', [fill('M8.948 8.798v-1.43a6.7 6.7 0 0 1 .424-.018c3.922-.124 6.493 3.374 6.493 3.374s-2.774 3.851-5.75 3.851c-.398 0-.787-.062-1.158-.185v-4.346c1.528.185 1.837.857 2.747 2.385l2.04-1.714s-1.492-1.952-4-1.952a6.016 6.016 0 0 0-.796.035m0-4.735v2.138l.424-.027c5.45-.185 9.01 4.47 9.01 4.47s-4.08 4.964-8.33 4.964c-.37 0-.733-.035-1.095-.097v1.325c.3.035.61.062.91.062 3.957 0 6.82-2.023 9.593-4.408.459.371 2.34 1.263 2.73 1.652-2.633 2.208-8.772 3.984-12.253 3.984-.335 0-.653-.018-.971-.053v1.864H24V4.063zm0 10.326v1.131c-3.657-.654-4.673-4.46-4.673-4.46s1.758-1.944 4.673-2.262v1.237H8.94c-1.528-.186-2.73 1.245-2.73 1.245s.68 2.412 2.739 3.11M2.456 10.9s2.164-3.197 6.5-3.533V6.201C4.153 6.59 0 10.653 0 10.653s2.35 6.802 8.948 7.42v-1.237c-4.84-.6-6.492-5.936-6.492-5.936z', BRAND)]);

// ------------------------------------------------------------------------------- drawn here
// Smile arrow: the head sits on the curve's end tangent, arms at 40 degrees either side.
icon(15, 'prime_video', [rounded('M8.6 3.6 L8.6 13 L16.6 8.3 Z', 2),
  line('M3.8 16.2 Q11.5 21.5 19.4 17.2', 2.2), line('M16.66 16.36 L19.8 17 L18.63 19.98', 2.2)]);
// Artemis ships a monochrome layer (its white wheel): drawn as it is, the dividers 0.85 on the Ø 20 disc.
icon(16, 'artemis', [fill(circle(12, 12, 10))],
  [{ d: 'M12 1 V23 M1 12 H23 M4.2 4.2 L19.8 19.8 M19.8 4.2 L4.2 19.8', stroke: 0.85 }]);
// SmartTube ships no monochrome layer: its TV with the S, drawn by this guide (screen r 2.6, a whole S cut 1.6 wide, the stand 1.4
// thick and 1.6 below). The beta build's "beta" label, which hides the S's lower half, is left out: the stable build shares the icon.
icon(17, 'smarttube', [fill(rr(2, 4.15, 20, 12.7, 2.6)), fill(rr(5.55, 18.45, 12.9, 1.4, 0.7))],
  [line('M14.1 8.1 C13.4 7.2 11.6 6.9 10.7 7.7 C9.8 8.5 10.2 9.7 11.2 10.2 L12.8 10.8 C13.8 11.3 14.2 12.5 13.3 13.3 C12.4 14.1 10.6 13.8 9.9 12.9', 1.6)]);
// Xtra's own themed icon: the monochrome layer of its adaptive icon (Xtra, GNU AGPL-3.0), a ring Ø 510 with a 25 stroke
// around its mark, scaled so the ring's outer edge is the Ø 20 keyline. Kept as drawn, like a brand logo (§8).
var XTRA = { k: 10 / 257.5, dx: 12 - 255 * 10 / 257.5, dy: 12 - 255 * 10 / 257.5 };
icon(18, 'xtra', [fill('M162 18l118 103l193 0l19 37l-162 7l173 154l-61 112l-213 -262l-216 9l25 -56l151 0l-66 -83l39 -21z', XTRA),
  line(circle(12, 12, 245 * 10 / 257.5), 25 * 10 / 257.5)]);
// Analiti ships no monochrome layer. Its icon is four bands (grey, pink, blue, green), each a bar from the top left that
// wraps round the hole; in one colour the bands alternate ink and paper: the green and pink bands, 2.38 wide, around a
// Ø 5.7 hole, with the blue band's 2.38 gap between them. The pink band's outer edge is the Ø 20 keyline.
icon(19, 'analiti', [line('M3.19 7.95 H12', 2.38), line(circle(12, 12, 4.05), 2.38), line('M3.19 3.19 H12 A8.81 8.81 0 1 1 3.87 8.61', 2.38)]);
// Button Mapper ships no monochrome layer: its remote on a book, drawn by this guide (walls, keys and gaps 1.4, body r 2.9):
// six keys, the d-pad, three colour keys, the book's spine and edge (1.4) and its ribbon.
icon(20, 'button_mapper', [fill(rr(4.9, 2, 14.3, 15.6, 2.9)), line('M5.6 16.5 V18.3 A1.4 1.4 0 0 0 7 19.7 H18', 1.4),
  fill('M7.7 17 H10.2 V22 L8.95 21 L7.7 22 Z')],
  [fill(rr(7.3, 3.4, 2.1, 1.4, 0.5)), fill(rr(10.95, 3.4, 2.1, 1.4, 0.5)), fill(rr(14.6, 3.4, 2.1, 1.4, 0.5)),
   fill(rr(7.3, 6.2, 2.1, 1.4, 0.5)), fill(rr(10.95, 6.2, 2.1, 1.4, 0.5)), fill(rr(14.6, 6.2, 2.1, 1.4, 0.5)),
   fill(circle(12.05, 11.2, 2.2)),
   fill(rr(6.83, 14.8, 2, 1.4, 0.7)), fill(rr(11, 14.8, 2, 1.4, 0.7)), fill(rr(15.1, 14.8, 2, 1.4, 0.7))]);
// Downloader ships no monochrome layer: its own foreground path (a D whose stem is a down arrow), 19 wide; the gap under
// the arrowhead is widened to 1.5 (it is 1.28) into the arrow, the D's bottom under the arrow's tip lowered 0.05 to
// 1.41 thick, and the corners rounded to 0.5, by this guide.
var DL = { k: 19 / 710.1, dx: 12 - 501.05 * 19 / 710.1, dy: 12 - 500 * 19 / 710.1 };
roundCorners(icon(21, 'downloader', [fill('M246 168v354h-100l201 193l204 -193h-100v-204h49c53.1 0 93.5 13.1 116.5 39.1c22.9 26 33.5 72.5 33.5 142.9c0 53.2 -4.3 93.3 -14.5 117c-10.3 23.7 -24.5 40.3 -42.6 49.9c-18.1 9.5 -50 15.1 -92.9 15.1h-49v-0.4l-104 99.4l-101 -98h0v149h305c36.5 0 77.4 -6.2 122.4 -18.3c32.9 -8.8 63.7 -26.4 92.4 -52.8c28.7 -26.4 51.1 -59.2 67.3 -98.3c16.1 -39.1 23 -91.6 23 -162.6c0 -45.3 -4.2 -90.8 -15.1 -131.3c-10.9 -40.5 -28.4 -76 -52.5 -106.5c-24.2 -30.5 -54.7 -53.9 -91.7 -70.2c-37 -16.3 -85.6 -23.9 -145.7 -23.9z', DL)],
  [{ d: 'M236 634.7 L347 742.4 L461 633.4', stroke: 1.5, k: DL.k, dx: DL.dx, dy: DL.dy }],
  [fill('M5.18 20.8 H13.34 V20.93 H5.18 Z')]), 0.5);
// Just Player ships a monochrome layer: its play triangle (Material's play_arrow), 20 tall, its box 0.5 right of centre (§3).
var JP = { k: 20 / 14, dx: 12.5 - 13.5 * 20 / 14, dy: 2 - 5 * 20 / 14 };
icon(22, 'just_player', [fill('M8 5 v14 l11 -7 z', JP)]);
// The launcher's own icon (the launcher keeps a copy as design/icons/launcher.svg): three rounded squares and one circle, the focus morph of the home screen
icon(23, 'lanternfish', [fill(rr(3, 3, 8.2, 8.2, 2.6)), fill(circle(16.9, 7.1, 4.1)), fill(rr(3, 12.8, 8.2, 8.2, 2.6)),
  fill(rr(12.8, 12.8, 8.2, 8.2, 2.6))]);

// ------------------------------------------------------------------------------ settings
icon(24, 'ui_chevron', [line('M9.5 5.5 L16 12 L9.5 18.5', 2.6)]);
icon(25, 'ui_home', [rounded('M12 3.2 L20.8 10.4 L20.8 20.8 L3.2 20.8 L3.2 10.4 Z', 2)], [fill(rr(10, 14.2, 4, 8, 1.4))]);
icon(26, 'ui_image', [fill(rr(2.5, 3.5, 19, 17, 3.2))],
  [rounded('M6.2 16.8 L10 11.6 L12.9 15 L14.9 12.8 L17.8 16.8 Z', 1.2), fill(circle(15.8, 8, 1.7))]);
icon(27, 'ui_sparkle', [fill('M12 2.5 C12.9 7.6 16.4 11.1 21.5 12 C16.4 12.9 12.9 16.4 12 21.5 C11.1 16.4 7.6 12.9 2.5 12 C7.6 11.1 11.1 7.6 12 2.5 Z')]);

vc.run('artboard.setProps', { artboards: names });
vc.log(names.length + ' icons');
