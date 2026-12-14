<p align="center">
  <img src="docs/images/banner.webp" alt="A tilted wall of the pack's icons, each glowing in its app's colour">
</p>

<h1 align="center">Lanternfish Icon Pack</h1>

<p align="center">
  <strong>Every app's own icon, in one colour, for your Android TV.</strong><br>
  The themed icons a Pixel phone shows, for the TV apps that never shipped one.
</p>

<p align="center">
  <a href="https://github.com/AndrianLeah/lanternfish-icon-pack/releases">Download</a> ·
  <a href="#the-icons">The icons</a> ·
  <a href="https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml">Request an icon</a> ·
  <a href="https://github.com/AndrianLeah/lanternfish-launcher">Lanternfish Launcher</a>
</p>

## Why

On a phone, Android can show every icon in one colour, and the home screen suddenly looks calm and tidy. On a TV almost no app ships that one-colour icon, so you get a wall of logos in every colour and shape.

This pack fills the gap:

- **The original, not a redesign.** Each icon is the app's own icon in one colour: the brand's logo, or the one-colour icon the app ships.
- **Drawn here when it's missing.** An app that has none gets one drawn after its icon, by [one set of rules](ICON-GUIDELINES.md), so every icon looks like part of the same family.
- **Colour comes back on focus.** In [Lanternfish Launcher](https://github.com/AndrianLeah/lanternfish-launcher) the icons are tinted with each app's colour. Nova, ADW and other launchers that read Nova/ADW packs show them in white.

## The icons

<p align="center">
  <img src="docs/images/icons-grid.webp" alt="The pack's 16 icons in two rows, each in its app's colour">
</p>

| YouTube | Twitch | Spotify | Stremio | Xtra | SmartTube | Prime Video | Play Store |
|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| GeForce NOW | VLC | Just Player | Artemis | Downloader | Analiti | Button Mapper | Lanternfish |

Missing an app you use? [Ask for it](#missing-an-app). The pack grows with every request.

## Install

1. Download the APK from [Releases](https://github.com/AndrianLeah/lanternfish-icon-pack/releases).
2. Install it on the TV, with adb (`adb install lanternfish-icon-pack.apk`) or any file manager.
3. Pick it in your launcher's icon pack setting. In Lanternfish it is already the default.

Rather build it yourself? See [CONTRIBUTING.md](CONTRIBUTING.md).

## On your TV

The pack has a screen of its own, in English or Italian after the TV's language. Open it from the TV's app row, or in Lanternfish from Settings › Icons.

<table>
  <tr>
    <td><img src="docs/images/icons.webp" alt="The Icons section: a grid of the pack's icons with their names"></td>
    <td><img src="docs/images/about.webp" alt="The About section: version, licence and credits"></td>
  </tr>
</table>

- **Icons:** everything in the pack.
- **To draw:** the apps on your TV that have no icon yet.
- **Updates:** the installed version.
- **About:** the licence and the credits.

## Missing an app?

1. Open the pack and go to **To draw**.
2. Check up to 10 apps, then press **Request**.
3. Scan the QR code with your phone. GitHub opens an issue with the apps already filled in; you only press Submit.

No phone at hand? [Open the request form](https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml) and add the app's name and package.

The pack never goes online: it has no internet permission and sees your apps only through their launcher entries.

## Credits and licence

- **Brand logos:** from [Simple Icons](https://simpleicons.org) (CC0 1.0). The logos remain the trademarks of their owners.
- **Xtra icon:** the themed icon of [Xtra](https://github.com/crackededed/Xtra) (GNU AGPL-3.0).
- **System icons:** they follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).
- **Other icons:** drawn here after their apps' icons.
- **Fonts:** Bricolage Grotesque and Rethink Sans (SIL Open Font License 1.1), whose text ships in the app as `assets/licenses/OFL.txt`.
- **QR codes:** drawn with Project Nayuki's QR Code generator library (MIT), whose notice ships as `assets/licenses/qrcodegen.txt`.

Lanternfish Icon Pack is free software under the [GNU GPL 3.0](LICENSE).
