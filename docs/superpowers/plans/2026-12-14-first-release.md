# First Release (1.0.0) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Publish a signed 1.0.0 of the pack on GitHub Releases from a tag, with an in-app updater that finds, downloads and installs later releases.

**Architecture:** Gradle takes the version from the tag and signs with the release key from two environment variables. A new `update` package ports Xtra TV's `core/update` (version, release source, downloader, PackageInstaller session) without OkHttp or kotlinx.serialization, and an `Updater` state holder drives the Updates section. Two workflows: tests on every push, and a release on every `vX.Y.Z` tag.

**Tech Stack:** Kotlin, Compose for TV, `HttpURLConnection`, `org.json`, `PackageInstaller`, coroutines; Robolectric tests; GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-14-first-release-design.md`

## Global Constraints

- No new runtime dependency: HTTP with `HttpURLConnection`, JSON with `org.json`. Test-only: `kotlinx-coroutines-test` (same version as `coroutines`).
- Permissions added: exactly `android.permission.INTERNET` and `android.permission.REQUEST_INSTALL_PACKAGES`; `QUERY_ALL_PACKAGES` stays absent.
- No background work: no service, job, alarm or worker. The check runs when the pack's screen opens and on **Check for updates**.
- Release source: `https://api.github.com/repos/AndrianLeah/lanternfish-icon-pack/releases/latest`, no token; 404 means no release yet.
- Versions: tag `vX.Y.Z`, minor and patch below 100; `versionCode = X*10000 + Y*100 + Z`; local default `1.0.0`.
- Release key: env `LANTERNFISH_KEYSTORE`, `LANTERNFISH_STORE_PASSWORD`; PKCS12, alias `lanternfish-icon-pack`, key password = store password. Secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`. Without the env vars a release build uses the debug key and logs a warning.
- Release asset: `lanternfish-icon-pack.apk`, every release; title `Lanternfish Icon Pack X.Y.Z`; notes = the annotated tag's message.
- Every user-facing string in `values/strings.xml` and `values-it/strings.xml` (`PackContentsTest` enforces it).
- Commits carry no AI attribution.

## Review Focus

- GitHub unreachable or rate-limited (403, 60 requests an hour): Updates shows "Couldn't reach GitHub" with Try again, never a crash or a spinner left on. → Task 4 `checkFailureIsAStateNotACrash`.
- A release without an APK asset, or a tag like `v1.1.0-beta`: not offered, the pack stays "Up to date". → Task 2 `releaseWithoutApkOrPlainTagIsNotOffered`.
- A download cut short or larger/smaller than the asset's size: "Download failed" with Try again, and no partial file left in the cache. → Task 3 `shortDownloadFailsAndLeavesNoFile`.
- "Install unknown apps" not allowed yet: nothing is downloaded; Allow opens the system setting; coming back with it allowed starts the download by itself, coming back without it stays on Allow. → Task 4 `permissionAllowedOnReturnStartsTheDownload`, `permissionStillMissingOnReturnStays`.
- The system install dialog cancelled: back to the offer, not "Install failed". → Task 4 `cancelledInstallReturnsToTheOffer`.

---

### Task 1: Updates states in the mockup

**Files:**
- Modify: `design/lanternfish-icon-pack.figcraft` (page `Icon Pack`)

The page has `Icon Pack · updates` (up to date) and `Icon Pack · updates · available`. Add one frame per missing state, made from the same components, named `Icon Pack · updates · <state>`, beside the existing two. The status card's first line is always "Installed version 1.0"; the second line and what follows:

| Frame | Second line | Below it | Focus |
|---|---|---|---|
| `checking` | "Checking GitHub…" | – | Check for updates (disabled look) |
| `no connection` | "Couldn't reach GitHub" | – | Check for updates, label "Try again" |
| `downloading` | "Downloading 1.1 · 0.8 of 1.5 MB" | a progress bar, 1080 wide, 8 tall, full radius, track `SurfaceContainerHigh`, fill `ContentPrimary` | – |
| `allow installs` | "Allow the pack to install apps" | the line "Android asks once. The update starts when you come back." and the button **Allow** | Allow |
| `install failed` | "The update didn't install" | the button **Try again** | Try again |

Also, in `available`, a 10 × 10 dot in `ContentPrimary` after the sidebar's Updates label, 12 from its end.

- [ ] **Step 1:** Draw the five frames and the dot (FigCraft rules: name the document on every call, save after every batch).
- [ ] **Step 2:** Export each frame at 0.5 with `figcraft-cli export` and check it against the two existing frames: same card width, padding and type.
- [ ] **Step 3:** Commit: `git add design/lanternfish-icon-pack.figcraft` · "Draw the Updates states the updater needs".

### Task 2: Versions and releases

**Files:**
- Create: `app/src/main/kotlin/io/github/andrianleah/lanternfish/iconpack/update/Version.kt`, `.../update/Release.kt`, `.../update/GitHubReleases.kt`
- Test: `app/src/test/kotlin/io/github/andrianleah/lanternfish/iconpack/update/VersionTest.kt`, `.../update/GitHubReleasesTest.kt`

**Interfaces:**
- Produces: `data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version>` with `val code: Long`, `toString()` = `"X.Y.Z"`, `companion fun parse(text: String): Version?`; `data class Release(val version: Version, val notes: List<String>, val apkUrl: String, val apkSize: Long)`; `fun interface ReleaseSource { suspend fun latest(): Release? }`; `fun releaseNotes(body: String?): List<String>`; `class GitHubReleases(private val userAgent: String, private val url: String = LATEST_URL) : ReleaseSource` with `internal fun parseLatest(code: Int, body: String): Release?`.

- [ ] **Step 1: Write the failing tests** (both under `@RunWith(AndroidJUnit4::class)`, so `org.json` is real)

```kotlin
@Test fun parsesPlainTagsOnly() {
    assertEquals(Version(1, 0, 0), Version.parse("v1.0.0"))
    assertEquals(Version(1, 2, 3), Version.parse("1.2.3"))
    listOf("1.0", "v1.1.0-beta", "1.100.0", "1.0.100", "").forEach { assertNull(it, Version.parse(it)) }
}
@Test fun codeOrdersVersions() {
    assertEquals(10_000L, Version(1, 0, 0).code)
    assertTrue(Version(1, 0, 10) < Version(1, 1, 0))
}
@Test fun notesAreShortLinesAtMostSix() {
    assertEquals(listOf("New icons for Kodi", "Spotify redrawn"), releaseNotes("## 1.1\n\n- New icons for Kodi\n* Spotify redrawn\n"))
    assertEquals(6, releaseNotes((1..9).joinToString("\n") { "- line $it" }).size)
}
@Test fun latestReleaseWithItsApk() {
    val json = """{"tag_name":"v1.1.0","body":"- New icons","assets":[{"name":"lanternfish-icon-pack.apk","size":1500000,"browser_download_url":"https://x/a.apk"}]}"""
    assertEquals(Release(Version(1, 1, 0), listOf("New icons"), "https://x/a.apk", 1_500_000), GitHubReleases("t").parseLatest(200, json))
}
@Test fun noReleaseYetIsNull() = assertNull(GitHubReleases("t").parseLatest(404, ""))
@Test fun releaseWithoutApkOrPlainTagIsNotOffered() {
    assertNull(GitHubReleases("t").parseLatest(200, """{"tag_name":"v1.1.0","assets":[]}"""))
    assertNull(GitHubReleases("t").parseLatest(200, """{"tag_name":"v1.1.0-beta","assets":[{"name":"a.apk","size":1,"browser_download_url":"u"}]}"""))
}
@Test(expected = IOException::class) fun otherAnswersThrow() { GitHubReleases("t").parseLatest(403, "{}") }
```

- [ ] **Step 2:** Run `.\gradlew testDebugUnitTest --tests "*.update.*"`. Expected: FAIL, unresolved references.
- [ ] **Step 3:** Implement. `Version` and `releaseNotes` as Xtra TV's `core/update` (`Version.kt`, `Release.kt`). `GitHubReleases.latest()` runs on `Dispatchers.IO`: `HttpURLConnection` GET with headers `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2022-11-28`, `User-Agent: <userAgent>`, 15 s connect and read timeouts; reads the body (error stream for non-2xx) and returns `parseLatest(code, body)`. `parseLatest`: 404 → null; not 2xx → `IOException`; else the first asset whose name ends in `.apk`.
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5:** Commit: "Read the pack's releases from GitHub".

### Task 3: Version from the tag, release key, download and install

**Files:**
- Modify: `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`, `CONTRIBUTING.md` (Building)
- Create: `.../update/UpdateParts.kt`, `.../update/ApkDownloader.kt`, `.../update/UpdateInstaller.kt`, `.../update/UpdateInstallReceiver.kt`
- Modify tests: `ApkPermissionsTest.kt`, `PackContentsTest.kt` (`manifestRequestsNoPermissions` → `manifestRequestsOnlyTheUpdatersPermissions`)
- Test: `.../update/ApkDownloaderTest.kt`, `.../InstalledVersionTest.kt`

**Interfaces:**
- Consumes: `Version`, `Release` (Task 2).
- Produces: `sealed interface Download { Progress(bytes: Long, total: Long); Done(file: File); Failed(bytes: Long, total: Long) }`; `interface ReleaseDownloader { fun download(release: Release): Flow<Download>; fun clean() }`; `sealed interface InstallResult { Started; NeedsPermission; Failed(reason: String) }`; `interface ApkInstaller { val outcomes: Flow<Int>; fun canInstall(): Boolean; suspend fun install(apk: File): InstallResult; fun permissionSettings(): Intent? }`; `class ApkDownloader(private val dir: File) : ReleaseDownloader`; `class UpdateInstaller(private val context: Context) : ApkInstaller`; `class UpdateInstallReceiver : BroadcastReceiver` with `ACTION = "io.github.andrianleah.lanternfish.iconpack.update.INSTALL_STATUS"`.

- [ ] **Step 1: Write the failing tests.** `ApkDownloaderTest` serves bytes from a JDK `com.sun.net.httpserver.HttpServer` on `127.0.0.1:0`:

```kotlin
@Test fun wholeFileIsDone()      // serves 600_000 bytes for apkSize 600_000: Progress steps, then Done with a file of 600_000 bytes
@Test fun shortDownloadFailsAndLeavesNoFile()  // serves 1_000 bytes for apkSize 600_000: last is Failed(1_000, 600_000); dir has no .apk
@Test fun serverErrorFails()     // answers 500: Failed(0, 600_000); dir has no .apk
@Test fun cleanDeletesLeftoverApks()  // a stray "x.apk" in dir is gone after clean(); a non-apk file stays
```

`ApkPermissionsTest.apkRequestsOnlyWhatTheUpdaterNeeds`: requested = `{INTERNET, REQUEST_INSTALL_PACKAGES, "<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}`, `QUERY_ALL_PACKAGES` absent. `PackContentsTest.manifestRequestsOnlyTheUpdatersPermissions`: the manifest's `uses-permission` names are exactly `INTERNET` and `REQUEST_INSTALL_PACKAGES`; the receiver `.update.UpdateInstallReceiver` is declared with `exported="false"`. `InstalledVersionTest.installedVersionIsAPlainRelease`: `Version.parse(context.installedVersion())` is `Version(1, 0, 0)` and the package's `longVersionCode` is `10000`.

- [ ] **Step 2:** Run `.\gradlew testDebugUnitTest`. Expected: the new tests FAIL.
- [ ] **Step 3: Gradle.** In `app/build.gradle.kts`: `val packVersion = providers.gradleProperty("pack.version").getOrElse("1.0.0")`; `fun versionCodeOf(name: String): Int` (X.Y.Z, minor and patch below 100, else `error(...)`, as Xtra TV's `XtraTvRelease.kt`); `versionCode = versionCodeOf(packVersion)`, `versionName = packVersion`. A `release` signing config only when both `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD` are set (alias `lanternfish-icon-pack`, key password = store password); otherwise the release build type keeps `debug` and `logger.warn("Lanternfish Icon Pack release signed with the debug key: not for publishing (no LANTERNFISH_KEYSTORE)")`. Replace the "Sideloaded only…" comment. Add `coroutines-test` to the catalog and `testImplementation`.
- [ ] **Step 4: Manifest.** Add the two `uses-permission` with a comment ("The updater: GitHub's latest release, then Android's installer, which asks the user."), and the receiver, `exported="false"`.
- [ ] **Step 5: Code.** Port `ApkDownloader` (file name `lanternfish-icon-pack-<version>.apk` in `dir`, 64 KB buffer, Progress every 256 KB, `HttpURLConnection` with the same timeouts as Task 2, Done only when `bytes == release.apkSize`, any `IOException` or cancellation deletes the file), `UpdateInstaller` and `UpdateInstallReceiver` as Xtra TV's, with the pack's `ACTION`.
- [ ] **Step 6: CONTRIBUTING.** Building: the release build is signed with the release key when `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD` are set, else with the debug key (local tests only); `-Ppack.version=X.Y.Z` sets the version; see `RELEASING.md`.
- [ ] **Step 7:** Run `.\gradlew test assembleRelease`. Expected: PASS, and the warning in the log.
- [ ] **Step 8:** Commit: "Version the pack from its tag, sign releases with the release key, download and install updates".

### Task 4: The updater's states

**Files:**
- Create: `.../update/Updater.kt`
- Test: `.../update/UpdaterTest.kt`

**Interfaces:**
- Consumes: Tasks 2 and 3.
- Produces:

```kotlin
sealed interface UpdateState {
    data object NotChecked : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object CheckFailed : UpdateState
    data class Available(val release: Release) : UpdateState
    data class Downloading(val release: Release, val bytes: Long, val total: Long) : UpdateState
    data class DownloadFailed(val release: Release) : UpdateState
    data class NeedsPermission(val release: Release) : UpdateState
    data class Installing(val release: Release) : UpdateState
    data class InstallFailed(val release: Release) : UpdateState
}
class Updater(source: ReleaseSource, installed: Version, downloader: ReleaseDownloader, installer: ApkInstaller, scope: CoroutineScope) {
    val state: StateFlow<UpdateState>
    fun check()                    // ignored while Checking, Downloading or Installing; calls downloader.clean() first
    fun install()                  // from Available, DownloadFailed, NeedsPermission, InstallFailed
    fun onResume()                 // NeedsPermission + canInstall() → install(); Installing → Available; NotChecked/UpToDate/CheckFailed → check() when the last check is 30 min old (final review)
    fun permissionSettings(): Intent?
}
```

- [ ] **Step 1: Write the failing tests** with `runTest`, a `TestScope`, and fakes for the four parts (`FakeInstaller.outcomes` a `MutableSharedFlow<Int>`):

```kotlin
@Test fun newerReleaseIsAvailable()            // latest 1.1.0, installed 1.0.0 → Available(release)
@Test fun sameOrOlderIsUpToDate()              // latest 1.0.0 → UpToDate; latest null → UpToDate
@Test fun checkFailureIsAStateNotACrash()      // source throws IOException → CheckFailed; check() again → Checking → Available
@Test fun installDownloadsThenHandsToAndroid() // canInstall: Downloading(…, 0, size), Downloading(…, 262_144, size), Installing; installer got the Done file
@Test fun nothingDownloadsWithoutPermission()  // canInstall false → NeedsPermission; downloader never called
@Test fun permissionAllowedOnReturnStartsTheDownload()  // NeedsPermission, canInstall becomes true, onResume() → Downloading
@Test fun permissionStillMissingOnReturnStays()         // canInstall still false → NeedsPermission
@Test fun failedDownloadOffersTryAgain()       // Download.Failed → DownloadFailed; install() → Downloading
@Test fun cancelledInstallReturnsToTheOffer()  // Installing, outcome STATUS_FAILURE_ABORTED → Available(release)
@Test fun refusedInstallFails()                // Installing, outcome STATUS_FAILURE → InstallFailed(release)
```

- [ ] **Step 2:** Run `.\gradlew testDebugUnitTest --tests "*.UpdaterTest"`. Expected: FAIL.
- [ ] **Step 3:** Implement `Updater` in `Updater.kt`: one `Job` for the download, cancelled by a new `install()`; outcomes collected in `scope` and applied only while `Installing` (`STATUS_SUCCESS` leaves it: Android restarts the app).
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5:** Commit: "Drive updates through one state holder".

### Task 5: The Updates section

**Files:**
- Modify: `.../ui/SectionUpdates.kt`, `.../ui/PackScreen.kt` (sidebar dot), `.../MainActivity.kt`, `res/values/strings.xml`, `res/values-it/strings.xml`
- Test: `.../ui/SectionUpdatesTest.kt`, `.../ui/PackScreenTest.kt`

**Interfaces:**
- Consumes: `UpdateState`, `Updater` (Task 4).
- Produces: `internal fun SectionUpdates(version: String, state: UpdateState, onCheck: () -> Unit, onInstall: () -> Unit, onAllow: () -> Unit)`; `PackScreen(..., badges: Set<PackSection> = emptySet(), ...)`; `PackApp(version: String, updater: Updater? = null, installedApps: ... = InstalledApps::query)` (`null` in tests that don't need updates); test tags `PackTags.CHECK`, `PackTags.UPDATE_ACTION`, `PackTags.PROGRESS`, `PackTags.badge(section)`.

Strings (English; Italian in brackets): `updates_up_to_date` "Up to date" [Aggiornato]; `updates_checking` "Checking GitHub…" [Controllo su GitHub…]; `updates_check_failed` "Couldn't reach GitHub" [GitHub non risponde]; `updates_available` "%1$s available" [%1$s disponibile]; `updates_downloading` "Downloading %1$s · %2$s of %3$s" [Download di %1$s · %2$s di %3$s]; `updates_allow` "Allow the pack to install apps" [Consenti al pacchetto di installare app]; `updates_allow_hint` "Android asks once. The update starts when you come back." [Android lo chiede una volta. L'aggiornamento parte quando torni qui.]; `updates_install_failed` "The update didn't install" [L'aggiornamento non è stato installato]; `updates_check` "Check for updates" [Controlla aggiornamenti]; `updates_try_again` "Try again" [Riprova]; `updates_install` "Install" [Installa]; `updates_allow_button` "Allow" [Consenti]. Sizes with `Formatter.formatShortFileSize`.

- [ ] **Step 1: Write the failing tests** (`@Config(qualifiers = "w960dp-h540dp-xhdpi")`, as `PackScreenTest`):

```kotlin
@Test fun upToDateShowsTheVersionAndCheck()   // "Installed version 1.0.0", "Up to date", CHECK labelled "Check for updates"
@Test fun availableShowsNotesAndInstall()     // "1.1.0 available", each note line, UPDATE_ACTION "Install" → onInstall once
@Test fun checkFailedOffersTryAgain()         // "Couldn't reach GitHub", CHECK labelled "Try again" → onCheck once
@Test fun downloadingShowsProgress()          // PROGRESS node exists; no UPDATE_ACTION
@Test fun needsPermissionOffersAllow()        // "Allow the pack to install apps", UPDATE_ACTION "Allow" → onAllow once
@Test fun installFailedOffersTryAgain()       // UPDATE_ACTION "Try again" → onInstall once
// PackScreenTest:
@Test fun availableUpdatePutsADotOnUpdates()  // badges = {UPDATES}: badge(UPDATES) shown, badge(ICONS) absent
```

- [ ] **Step 2:** Run `.\gradlew testDebugUnitTest --tests "*.ui.*"`. Expected: the new tests FAIL.
- [ ] **Step 3:** Implement, following the mockup frames of Task 1: the status card (1080 wide, as today), then the action button (`PillButton`) inside the card where the state has one, then the **Check for updates** row (a `FlatSurface` row like the mockup's, with the chevron), focusable in every state but `Checking` and `Downloading`. `NotChecked` (and a null updater) shows the version line and the Check row only. The sidebar dot per Task 1.
- [ ] **Step 4: Wire it.** `MainActivity.onCreate`: `Updater(GitHubReleases("LanternfishIconPack/$version"), Version.parse(version) ?: Version(0, 0, 0), ApkDownloader(File(cacheDir, "updates")), UpdateInstaller(this), lifecycleScope)`. `PackApp` collects `updater.state`, passes `badges = setOf(UPDATES)` when `Available`, calls `onResume()` on every `ON_RESUME` (which also makes the first check), and `onAllow` starts `permissionSettings()` when non-null.
- [ ] **Step 5:** Run `.\gradlew test assembleRelease`. Expected: PASS.
- [ ] **Step 6:** On the emulator `ShieldLauncherTV` only: install the debug build, open Updates; with no release published yet it shows "Up to date". Screenshot it beside the mockup's frame.
- [ ] **Step 7:** Commit: "Show updates in the pack's Updates section".

### Task 6: Workflows

**Files:**
- Create: `.github/workflows/ci.yml`, `.github/workflows/release.yml`, `RELEASING.md`

- [ ] **Step 1:** `ci.yml`, on every push and pull request: checkout v7, setup-python v7 (3.13) → `python -I -m unittest discover -s tools`; setup-java v5 (temurin 21), `gradle/actions/setup-gradle`, `android-actions/setup-android` with `platforms;android-37.1 build-tools;37.0.0` → `./gradlew test assembleRelease --console=plain`. Latest major of each action, checked with `gh api repos/<owner>/<action>/releases/latest`.
- [ ] **Step 2:** `release.yml` on tags `v[0-9]+.[0-9]+.[0-9]+`, `permissions: contents: write`: the same setup and tests; decode `RELEASE_KEYSTORE_BASE64` to `$RUNNER_TEMP/release.jks` (fail with an error naming the two secrets when either is empty); `./gradlew :app:assembleRelease -Ppack.version="${GITHUB_REF_NAME#v}"` with `LANTERNFISH_KEYSTORE` and `LANTERNFISH_STORE_PASSWORD`; copy to `lanternfish-icon-pack.apk`; notes from the annotated tag (`git fetch --force origin "refs/tags/$GITHUB_REF_NAME:refs/tags/$GITHUB_REF_NAME"`, `git for-each-ref … --format='%(contents)'`); `gh release create "$GITHUB_REF_NAME" lanternfish-icon-pack.apk --title "Lanternfish Icon Pack $VERSION" --notes-file notes.md`; delete the key file `if: always()`. As Xtra TV's `release.yml`.
- [ ] **Step 3:** `RELEASING.md`, as Xtra TV's: green `main`, notes as `- ` lines (Updates shows up to six), `git tag -a vX.Y.Z -F notes.txt`, push the tag, check the release; the key (where it lives, alias, the two secrets, keep a second copy apart).
- [ ] **Step 4:** Validate both files parse: `python -I -c "import yaml,sys; [yaml.safe_load(open(f)) for f in sys.argv[1:]]" .github/workflows/ci.yml .github/workflows/release.yml` (or `actionlint` if present). Expected: no error.
- [ ] **Step 5:** Commit: "Test every push and publish a release for every version tag".

### Task 7: Public text

**Files:**
- Modify: `README.md`, `site/index.html`, `tools/test_build_site.py`

- [ ] **Step 1: Write the failing test** in `tools/test_build_site.py`: `test_download_button_gets_the_latest_apk` — the page holds `href="https://github.com/AndrianLeah/lanternfish-icon-pack/releases/latest/download/lanternfish-icon-pack.apk"`.
- [ ] **Step 2:** Run `python -I -m unittest discover -s tools -p "test_build_site.py"`. Expected: FAIL.
- [ ] **Step 3:** In `site/index.html`, the Download button's `href` becomes `$repo/releases/latest/download/lanternfish-icon-pack.apk`. In `README.md`, the privacy line becomes: "The pack goes online only to check GitHub for a new version and to download it; it sees your apps only through their launcher entries." and Install step 2 keeps `adb install lanternfish-icon-pack.apk`.
- [ ] **Step 4:** Run all Python tests. Expected: PASS.
- [ ] **Step 5:** Commit: "Point the download straight at the latest APK and say when the pack goes online".

### Task 8: Release 1.0.0

- [ ] **Step 1:** Full check: `python -I -m unittest discover -s tools`, `.\gradlew test assembleRelease`. Expected: PASS.
- [ ] **Step 2:** Ask Andrian to push `main`; after his OK, push and wait for `ci.yml` to pass.
- [ ] **Step 3:** Write `notes.txt` (42 icons for Android TV apps; the pack's screen with Icons, To draw, Updates and About; icon requests by QR code; updates from GitHub, in English and Italian) and show it to Andrian with the tag `v1.0.0`; after his OK, `git tag -a v1.0.0 -F notes.txt` and push the tag.
- [ ] **Step 4:** Watch `release.yml` (`gh run watch --exit-status`). Expected: green; the release page has `lanternfish-icon-pack.apk` and the notes; `curl -sIL https://github.com/AndrianLeah/lanternfish-icon-pack/releases/latest/download/lanternfish-icon-pack.apk` ends in 200; `apksigner verify --print-certs` on the downloaded APK shows `CN=Lanternfish Icon Pack`.
- [ ] **Step 5:** Tell Andrian what's left on the TV: uninstall the debug-signed pack once, install 1.0.0, allow "Install unknown apps" for it at the first update. Any step on the Shield only with his OK.
