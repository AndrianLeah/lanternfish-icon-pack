# Lanternfish Icon Pack

![Eight of the pack's icons on dark tiles, one of them lit](docs/images/banner.webp)

One-colour app icons for Android TV. Each icon is the app's own icon in one colour, like the themed icons a Pixel phone shows. On a TV most apps ship no one-colour icon, so the pack provides them.

It was made for [Lanternfish Launcher](https://github.com/AndrianLeah/lanternfish-launcher), which tints the icons. Nova, ADW and other launchers that read Nova/ADW icon packs show them as white glyphs.

## Icons

Analiti, Artemis, Button Mapper, Downloader, GeForce NOW, Just Player, Play Store, Prime Video, SmartTube, Spotify, Stremio, Twitch, VLC, Xtra and YouTube, plus Lanternfish's own.

Where an icon comes from:

- **Brand logos** come from [Simple Icons](https://simpleicons.org).
- **The app's own one-colour icon:** used as the app draws it, for Xtra, Artemis and Just Player.
- **Drawn here:** apps that ship no one-colour icon get one drawn after their app icon, by the rules in [ICON-GUIDELINES.md](ICON-GUIDELINES.md).

Your app isn't there? Request it (see below).

## Install

1. Download the APK from [Releases](https://github.com/AndrianLeah/lanternfish-icon-pack/releases).
2. Install it on the TV, with adb (`adb install lanternfish-icon-pack.apk`) or any file manager.
3. Choose it in your launcher's icon pack setting. In Lanternfish it is the default: Settings › Icons.

To build it yourself, see [CONTRIBUTING.md](CONTRIBUTING.md).

## The pack on the TV

![The Icons section: a grid of the pack's icons, each with its app's name](docs/images/icons.webp)

The pack has a screen of its own. Open it from the TV's app row, or in Lanternfish from Settings › Icons. The screen follows the TV's language, English or Italian, and has four sections:

- **Icons:** every icon in the pack, with its app's name.
- **To draw:** the apps on your TV that have no icon yet.
- **Updates:** the installed version.
- **About:** the licence and credits.

![The About section: version, licence, brand icons credit and the repository](docs/images/about.webp)

## Request an icon

1. In **To draw**, check up to 10 apps.
2. Press **Request**. A QR code appears.
3. Scan it with your phone. GitHub opens a new issue with the apps already filled in; sending it needs a GitHub account.

You can also [open the request form](https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml) yourself and add the app's name and package.

The pack has no internet permission. It sees the apps on the TV only through their launcher entries.

## Credits and licence

- **Brand logos:** from [Simple Icons](https://simpleicons.org) (CC0 1.0). The logos remain the trademarks of their owners.
- **Xtra icon:** the themed icon of [Xtra](https://github.com/crackededed/Xtra) (GNU AGPL-3.0).
- **System icons:** they follow [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).
- **Other icons:** drawn here after their apps' icons.
- **Fonts:** Bricolage Grotesque and Rethink Sans (SIL Open Font License 1.1), whose text ships in the app as `assets/licenses/OFL.txt`.
- **QR codes:** drawn with Project Nayuki's QR Code generator library (MIT), whose notice ships as `assets/licenses/qrcodegen.txt`.

The pack is licensed under the [GNU GPL 3.0](LICENSE).
