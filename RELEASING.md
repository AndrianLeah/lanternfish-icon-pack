# Releasing Lanternfish Icon Pack

A release is a version tag. GitHub Actions tests it, builds the APK signed with the release key and publishes it as a
GitHub release; the pack finds it the next time its screen opens (or with Updates → Check for updates) and installs it.

## Cut a release

1. `main` is green on CI.
2. Write the notes as short lines starting with `- ` (Updates shows up to six), for example in `notes.txt`:

   ```
   - New icons for Hulu and Max
   - Spotify redrawn, easier to read from the sofa
   ```

3. Tag and push: `git tag -a v1.1.0 -F notes.txt`, then `git push origin v1.1.0`.
4. The **Release** workflow publishes `lanternfish-icon-pack.apk` and `lanternfish-icon-pack-mapping.txt.gz` under
   Releases. Check the page and its notes;
   `https://github.com/AndrianLeah/lanternfish-icon-pack/releases/latest/download/lanternfish-icon-pack.apk`, the
   landing page's download, now gets it.

Versions are plain `vX.Y.Z` with minor and patch below 100. The version code is `X*10000 + Y*100 + Z`, so every
release must be newer than the last; pre-release tags (`v1.1.0-rc1`) never trigger the workflow and are never offered.

## Read a crash report

A release's report names places in the shrunk code (`at y2.c0.x:214`). `lanternfish-icon-pack-mapping.txt.gz`, which each
release carries, turns them into those of the source: save the report's text in a file and run

```
python -I tools/read_report.py report.txt
```

The first time it reads a version it says how to download that version's mapping. `--mapping <file>` reads the report of a
build that isn't a release, with its own `app/build/outputs/mapping/release/mapping.txt`.

What a report says and how it is packed into the code's link is in the app's `report/`; the page the link opens is
`site/report`. Both pack with `site/report/words/words-1.txt`: a TV with an old version goes on writing with the list it was
built with, so a list that was released never changes. Better words are a new file with a new number, beside the old one.

## The release key

Every release is signed with the same key, or Android refuses to install it over the previous version. The key is a
PKCS12 file, alias `lanternfish-icon-pack`, whose key shares the store password. It lives outside this repository,
with a second copy kept apart from it. GitHub holds it in two Actions secrets:

- `RELEASE_KEYSTORE_BASE64`: the file, in Base64;
- `RELEASE_STORE_PASSWORD`: its password.

The workflow decodes the key into the runner's temporary folder, passes it to Gradle as `LANTERNFISH_KEYSTORE` and
`LANTERNFISH_STORE_PASSWORD`, and deletes it as soon as the APK is built. Without those two variables a release build is signed with the
debug key and Gradle warns that it is not for publishing.

If the key is ever lost, no update can install over the versions already out: users would have to uninstall the pack
and install it again.
