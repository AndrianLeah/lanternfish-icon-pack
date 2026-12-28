<p align="center">
  <img src="docs/images/social-preview.webp" alt="Lanternfish Icon Pack: every app’s own icon, in one colour. Nine of the pack's icons in rounded amber shapes.">
</p>

<p align="center">
  <strong>Every app’s own icon, in one colour, for your Android TV.</strong><br>
  The themed icons a Pixel phone shows, for the TV apps that never shipped one.
</p>

<p align="center">
  <a href="https://andrianleah.github.io/lanternfish-icon-pack/"><strong>See all the icons</strong></a> ·
  <a href="https://github.com/AndrianLeah/lanternfish-icon-pack/releases">Download</a> ·
  <a href="https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml">Request an icon</a>
</p>

## Install

1. Download the APK from [Releases](https://github.com/AndrianLeah/lanternfish-icon-pack/releases).
2. Install it on the TV, with adb (`adb install lanternfish-icon-pack.apk`) or any file manager.
3. Pick it in your launcher's icon pack setting. [Lanternfish Launcher](https://github.com/AndrianLeah/lanternfish-launcher) uses it by default and tints each icon with its app's colour; Nova, ADW and other launchers that read icon packs show the icons in white.

## Missing an app?

Open the pack on the TV, go to **To draw**, check up to 10 apps and press **Request**: a QR code opens the request on your phone, already filled in. No phone at hand? [Open the form](https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml) and add the app's name and package.

The pack goes online only to check GitHub for a new version and to download it; it sees your apps only through their launcher entries.

## Something wrong?

After a crash the pack shows a QR code when you open it again: scan it with your phone, read the report there and choose whether to send it. For anything else, use **About** › **Report a problem**. Nothing is sent by itself, and a report never names your apps.

## About

Each icon is the app's own icon in one colour; an app that has none gets one drawn after its icon, by [one set of rules](ICON-GUIDELINES.md). Logos remain the trademarks of their owners and are used only to show which app each icon is for; if you own one and want its icon taken out, [open an issue](https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new) and it will be removed. To build the pack or add an icon, see [CONTRIBUTING.md](CONTRIBUTING.md).

Free software under the [GNU GPL 3.0](LICENSE). The app ships the licences of its fonts (Bricolage Grotesque, Rethink Sans: SIL OFL 1.1) and of Project Nayuki's QR Code generator (MIT).
