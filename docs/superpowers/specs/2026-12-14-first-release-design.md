# First release (1.0.0) with the in-app updater

2026-12-14 · short design (small change: it mirrors what Xtra TV already ships) · approved by Andrian

## Intent

Publish the pack's first version on GitHub Releases, so anyone can install it on an Android TV from the landing page or the README. The pack grows with every icon request, so new versions must reach the people who installed it: 1.0.0 already carries the updater, which reads the same releases.

- **Goals:** a signed 1.0.0 APK on GitHub Releases; every later version published by pushing a tag; the pack's Updates section finds a newer version, shows its notes and installs it through Android's installer.
- **Non-goals:** the Play Store; checks in the background (the pack runs no service and no job); installing without the user's confirmation; delta updates.
- **Anti-goals:** any traffic other than the GitHub check and the APK download; a token or key in the APK; a release signed with the debug key.

## Approaches

- **A. The updater in 1.0.0 (chosen by Andrian: "Yes, include it").** Costs two permissions (internet, install apps) and changes the README's privacy line; every later icon reaches every user.
- **B. Release now, the updater in 1.1.** Faster, but 1.0 users never hear about 1.1 or any later version.

For the network part, the pack uses Android's own `HttpURLConnection` and `org.json` instead of Xtra TV's OkHttp and kotlinx.serialization: one request and one small JSON don't justify new dependencies in an icon pack (builder's call, stated here).

## Design

1. **Release key.** The pack gets its own key (not Xtra TV's): `F:\Progetti\secrets\lanternfish-icon-pack-release.jks`, outside the repo. Andrian types its password; Claude never sees it. The keystore (base64) and the password become the GitHub secrets `RELEASE_KEYSTORE_BASE64` and `RELEASE_STORE_PASSWORD`. Gradle signs `release` with it when `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD` are set; without them a local release build keeps the debug key and the build log warns that it is not for publishing.
2. **Versions.** A tag `vX.Y.Z` sets `versionName` X.Y.Z and `versionCode` X·10000 + Y·100 + Z (1.0.0 → 10000), passed to Gradle by the release workflow. Local builds default to 1.0.0.
3. **Workflows.**
   - `ci.yml`: on every push and pull request, the Python tests and `gradlew test`.
   - `release.yml`: on a `vX.Y.Z` tag, test, decode the key, build the signed release, publish the GitHub release `Lanternfish Icon Pack X.Y.Z` with the asset `lanternfish-icon-pack.apk` (the same name every time, so `/releases/latest/download/lanternfish-icon-pack.apk` always gets the newest) and the annotated tag's message as notes, then delete the key file.
   - `RELEASING.md` lists the steps.
4. **Updater in the app.**
   - Permissions `INTERNET` and `REQUEST_INSTALL_PACKAGES`.
   - It asks `api.github.com/repos/AndrianLeah/lanternfish-icon-pack/releases/latest`, without a token, when the pack's screen opens (once per opening) and when the user presses **Check for updates**. A newer version puts a dot on Updates in the sidebar.
   - Updates shows, in the mockup's status card: Checking; Up to date; *X.Y.Z available* with the release notes and **Install**; Couldn't reach GitHub (with Try again); Downloading (progress); Allow installs (a button that opens Android's "Install unknown apps" for the pack); Install failed. Android's installer asks the user to confirm and checks that the APK is signed with the same key.
   - Ported from Xtra TV's `core/update` (checker, version compare, downloader, PackageInstaller session, result receiver), cut to what the pack needs.
   - After a self-update Android closes the app; the user opens it again (seen on Xtra TV).
5. **Mockup first.** The missing Updates states are drawn in `design/lanternfish-icon-pack.figcraft` before the code, as the UI rules require.
6. **Public text.** The README's privacy line becomes: the pack goes online only to check GitHub for a new version and to download it. The landing's **Download the APK** points to `/releases/latest/download/lanternfish-icon-pack.apk`. Updates' strings in English and Italian.
7. **Release.** Tag `v1.0.0` with notes (42 icons, the pack's screen, requests by QR code, updates). After it is published, the pack on the TV, signed with the debug key, has to be uninstalled once before installing 1.0.0 (any step on the Shield only with Andrian's OK).

## Left to the builder

The code's structure and tests; how the download shows progress; the exact wording of the states, within the mockup.
