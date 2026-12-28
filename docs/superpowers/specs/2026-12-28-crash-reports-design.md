# Crash reports, sent from a phone

2026-12-28 · short design · approved by Andrian on 2026-12-28, with the two proposals below

Andrian asked for the crash reports of Cathode and Xtra TV in the pack too ("Avvia altre sessioni in cui metti questo
sistema di crash report su lanternfish launcher e icon pack"). The system is theirs and approved: its goals, its ways not
taken and its measures are in Xtra TV's document of the same name
(`docs/superpowers/specs/2026-12-27-crash-reports-design.md`, in its repository). This one says only what the pack gets and
where it differs. The drawings are the page "Crash reports" of `design/lanternfish-icon-pack.figcraft` (the TV) and the page
"Report" of `design/landing.figcraft` (the phone and the computer).

## What the pack gets

- **After a crash** the next start of the pack's screen shows a QR code before anything else. Its link carries the whole
  report to `https://andrianleah.github.io/lanternfish-icon-pack/report/`, which shows it and helps to open a GitHub issue,
  share it or copy it. Continue, or Back, opens the pack. A kind of crash shows by itself once per version.
- **About › Report a problem** opens the same code: the last crash, or without one the version and the TV, for any other
  problem.
- **Each release** attaches `lanternfish-icon-pack-mapping.txt.gz`, and a script gives a report its files and lines back.
- **Nothing leaves the TV by itself,** and the pack's permissions stay the same.

## The report

    Lanternfish Icon Pack 1.2.0
    TV: NVIDIA SHIELD Android TV, Android 11, 32-bit
    Memory: 214 MB free of 1.9 GB
    Section: To draw, 42 s after the start
    When: 28 Dec 2026, 21:14

    java.lang.IllegalStateException
    at y2.c0.x:214
    …

**It never names an installed app,** though To draw reads their list: an error keeps its class, its lines and the sentences
Android writes about code alone, each with its exact shape. Whatever else it says is dropped, since it may be a package
(`NameNotFoundException: com.example.app`). A section goes in by its kind, never with what it lists.

## To decide

| | Proposed | Instead |
|---|---|---|
| From About | the same full page as after a crash: the longest report has modules of 8 px, easy from the sofa | the sheet of an icon request: the pack's own way, but the longest report has modules of 5 px |
| The page's language | English only, as the site and the issues are | English and Italian, as the app: 25 texts twice, and a choice of language that the site doesn't have |

## Where it differs from Xtra TV

| | Xtra TV | The pack |
|---|---|---|
| Code | the modules `core/report` and `feature/report`, Hilt | one package, `report/`, and two files in `ui/`; made by hand in a small `Application`, which other launchers never start, since they only read the pack's resources |
| What can crash | every page, the player | the pack's screen, and the receiver of an update's outcome, with no section: it shows at the next start of the screen. `ThemeActivity` shows nothing, so its coming and going doesn't count |
| The screen | the mark, two numbered steps | the pack's own look: its title, one sentence and one note, as the request's sheet has |
| Languages of the app | 15 | English and Italian |
| The site's page | 15 languages | see above; light and dark, as the landing |
| The script | PowerShell | Python, `tools/read_report.py`, as the other tools here and with their tests |

**One way each.** `qrMatrix` draws both codes: a long run of digits at the end of a text is written as digits, which is what
keeps a report's code within 89 modules. The icon request's code stays the same. The app writes one issue address, the icon
request's; the crash's is written by the page. On the site the landing's search and the report's page share one function.
The "Icon request" form stays as it is; a crash opens a blank issue with its title and text filled in.

**Left out, on purpose:**

- "Last time: stopped, no error found": an ending nobody is sure of. The pack is open for a minute at a time, and there it
  would nearly always mean a TV that was switched off.
- Writing the memory down when Android asks for some back: it is written every 30 seconds and at each section already.
- A module, a library shared with the other apps, a word for each kind of page: four sections need none.

## Approaches

1. **Copied and adapted** (decided already for all four apps): about ten small files, which can follow the pack's own rules.
2. **Less than that: only errors in Kotlin.** Half the code, but an error in native code, a screen that stops answering or a
   TV out of memory would leave nothing, and those are the ones nobody can describe.
3. **A crash service.** It would hear of every crash, but sends data to a third party by itself.

## Checks

- Tests first: packages and app names hidden in errors of every shape, none in the link; app and page against the same
  examples; the longest report within 89 modules; shown once; a full disk; a screen made again while the code shows; a report
  that nobody waited for.
- The minified build on an emulator (Android 11): an error in Kotlin, one in native code, a full disk, a normal exit; the
  link of that code opened on the built site; the script on that report. Android 8 to 10 read their crash log: tested on logs
  recorded by Xtra TV.
- The page at 390 and 1440 px, light and dark, with links that are cut, wrong or hostile.
- With Andrian: a real phone reads the code from the sofa.
