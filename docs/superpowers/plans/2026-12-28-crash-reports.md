# Crash reports implementation plan

**Goal:** after a crash the pack's next start shows a code that takes the report to a phone, which opens it on our site and helps to send it.

**Spec:** `docs/superpowers/specs/2026-12-28-crash-reports-design.md`. **Source to adapt:** `F:\Progetti\xtra-tv`, branch `report-nobody-waited-for` (its `main` plus the fix of `toShow`), read only.

One session, tests first, on the branch `crash-reports`; the drawings are approved.

## Global constraints

- Link: `https://andrianleah.github.io/lanternfish-icon-pack/report/#` and at most **1,575** digits (measured: 1,576 need 93 modules): byte 1, then raw deflate with `words-1.txt` as its dictionary, as one decimal number.
- Code: at most **89** modules a side, **8** px each with its margin of 4, on a card of **776** px.
- First line `Lanternfish Icon Pack <version>`; facts `TV`, `Memory`, `Section`, `When`; at most 200 lines of 200 letters.
- No installed app's name or package in a report. Nothing is sent by the app or by the page itself.
- Issue address under **5,000** characters once encoded again; beyond that the report is copied and the form asks to paste it.
- Every text in `values/` and `values-it/`. Commits without AI attribution. `.claude/` stays untouched.
- Checks: `python -I -m unittest discover -s tools`; `node --test "site/tests/*.test.mjs"`; with JAVA_HOME at Temurin 21 `./gradlew test assembleRelease --max-workers=2`.

## Tasks

### 1. `report/`: how a run ended, and the link that carries it
Files: `app/…/iconpack/report/{Catcher,Trace,Sentences,RunNotes,RunWatch,AndroidEndings,CrashLog,ReportText,ReportLinks,Reports,AndroidReports}.kt` and their tests, with Xtra TV's two recorded logs; `site/report/words/words-1.txt` (a draft until task 5), read by the app as an asset; `site/tests/reports.json`, the examples both sides read.
- [ ] Port the tests: `kotlin.test` or JUnit as here, the pack's first line and facts, samples with a package and an app's name inside `NameNotFoundException`, `SecurityException`, `ActivityNotFoundException`. They fail.
- [ ] Port the code without `lastTime` and `onTrimMemory`; `ThemeActivity` doesn't count as shown; `oneThatNobodyWaitedForIsShownByTheNextStart` passes.

### 2. One way to draw a code
Files: `ui/QrCode.kt`, `ui/QrCodeTest.kt`.
- [ ] A text that ends in many digits keeps within 89 modules at 1,575 and reads back; a request's matrix is the same as before.

### 3. The screen, the row, the start
Files: `ui/{BeforeAll,ReportPage}.kt`, `ui/SectionInfo.kt`, `IconPackApp.kt`, `MainActivity.kt`, the manifest, both `strings.xml`, tests.
- [ ] Nothing of the pack is composed or asked of GitHub while a report is looked for or shows; Continue and Back open it; the same report stays when the activity is made again; with nothing waiting the pack is there at once.
- [ ] About: the row takes the focus from the sidebar, says the last crash's day and time, opens the page and has the focus back.
- [ ] Each section is noted by its kind.

### 4. The page
Files: `site/report/{index.html,report.css,report.js,unpack.js,message.js}`, `site/issue.js`, `site/404.html`, `site/app.js`, `site/index.html`, `tools/build_site.py`, `tools/test_build_site.py`, `site/tests/*.test.mjs`, `ci.yml`, `pages.yml`.
- [ ] Every example unpacks; a link that is cut, foreign or hostile shows "No report here", never markup; `%23` for `#` works, also as an address of its own.
- [ ] Refused copying selects the text that is sent, with what was written; an old browser and a page half loaded get words.
- [ ] Looked at in a browser at 390 and 1440 px, light and dark, beside the drawings.

### 5. The release, the script, the words
Files: `release.yml`, `tools/{read_report,test_read_report,test_workflows}.py`, `RELEASING.md`, `CONTRIBUTING.md`, `README.md`.
- [ ] The mapping is attached beside the APK, which stays the only `.apk`.
- [ ] `python -I tools/read_report.py report.txt [--mapping FILE]` gives files and lines, refuses what is no report or a version that is a path, and says how to get a mapping.
- [ ] `words-1.txt` made from the minified build's own reports, its hash pinned in a test.

### 6. On the emulator, then the review
- [ ] `ShieldLauncherTV`, read-only copy on 5574, minified build: `am crash`, `kill -SEGV`, a full disk, a normal exit, the same crash twice, About; the code's link on the built site; the script on that report.
- [ ] One review of the whole branch, its findings fixed, every check green, commits made. The shared memory and the leftovers.
- [ ] Ask Andrian whether to push and merge.
