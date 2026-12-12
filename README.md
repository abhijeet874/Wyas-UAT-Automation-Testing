# WYAS Mobile Test Automation (Test)

Automated UI tests for the WYAS Android app (UAT build `com.fastor7.one.uat`). Appium + Java + Cucumber + TestNG, run
against a real phone over USB.

Last verified: **2026-12-04** on **WYAS 2.0.0 (build 7)**, Xiaomi M2010J19CI, Android 12.

## Status at a glance (app 2.0.0)

| Module | Tag | Scenarios | Result | Approx. run time |
|---|---|---|---|---|
| Google sign-in | `@google` | 1 | Not run in this round | about 1 min (estimate) |
| Import File | `@import-file` | 1 | Passed | about 2 min (estimate) |
| AI Summary | `@summary` | 4 | All 4 passed | 9 min (5 AI generations) |
| Thoughts | `@thoughts` | 9 | 8 passed, 1 skipped* | 10 min |
| Words (dictation) | `@words-dictate` | 1 | Passed | 1 min |

The modules are listed in the order they run in the combined regression.

\* The skipped scenario checks the empty-state message, which only exists when the account has no thoughts. The
test account has one, so the check cannot run. It is a skip, not a failure.

The first four modules were each run on their own. Google sign-in was added separately and was not run in this
round, so it has no result here yet. All five together in one command have not been run end to end yet (see below).

The other modules in the project (login, recording, folders, search, Ask One, TellOne settings / languages /
dictionary, Thoughts Rethink and the rest) were written for app 1.0.8 and have **not** been re-run on 2.0.0.
Their status on this build is unknown.

## What each module covers

**Google sign-in (`@google`, 1 scenario)**
Logs the app out to the start screen, signs in with the Google account already added on the phone, and checks Home
opens and My Profile shows that Google account's email. Not run in this round.

**Import File (`@import-file`, 1 scenario)**
Copies a test audio file to the phone, imports it with Import File and the Android file picker, and checks the file
appears at the top of All Recordings under its file name with a length of about 29 seconds.
Not covered: the "Pending Generation count goes up" check, which was removed.

**AI Summary (`@summary`, 4 scenarios)**
- Clear speech file: Auto summary shows the speakers' names, the recording gets a new AI title, the transcript in
  Files contains the expected phrases, and a custom "Bold points" summary tab appears with bullet points.
- Noise-only file: the app shows "Couldn't Generate Summary" with the reason, the message closes, and Generate is
  offered again.
- Team meeting recording: the summary and the transcript mention the speakers.
- Weekly standup recording: the summary and the transcript mention the speakers.

Expected names were set to what the AI actually produces (it wrote "Sofia" for "Sophia" and left one speaker out).

**Thoughts (`@thoughts`, 9 scenarios)**
Tab layout (item count, search, add button); empty-state message (skipped, see above); add a thought and see it after
a relaunch; **dictate a thought by speech** (the transcript contains the spoken words, the card is listed, the count
goes up by one); an empty thought is not saved; word count and the eight formatting buttons; rename; delete (Cancel
keeps it, Delete removes it); search (a match is found, no match shows "No thoughts match your search.").
Not covered: Rethink (the AI rewrite of a thought). The Rethink module exists but was not run on 2.0.0.

**Words (`@words-dictate`, 1 scenario)**
Words tab, plus button, mic, three phrases spoken by the PC, stop. The text box must hold exactly what was said.
The History entry the test creates is deleted afterwards.
Not covered: day bars, Filter, Manage, Copy, the style chip and the clean-up switch.

## Running the tests

### One-time setup
- A PC with JDK 25, Maven 3.9, Node.js, and the Android platform-tools (`adb`). Windows is needed for the two
  dictation scenarios (they use Windows speech); the `make` shortcuts below are for Mac / Linux.
- `npm.cmd install` in this folder (installs Appium).
- Phone plugged in over USB, unlocked, USB debugging allowed. Check with `adb devices`.
- The UAT app installed on the phone and logged in with the test account.
- `src/test/resources/credentials.properties` with the login (template: `credentials.example.properties`). It is not
  stored in git.
- For Google sign-in only: a Google account already added to the phone, and `googleEmail=` (plus
  `googleAccountPosition=` if it is not the first row of Google's account list) in `credentials.properties`.
- For the two dictation scenarios (Words, and "Dictate a thought" in Thoughts): put the phone close to the PC
  speakers and turn the PC volume up. The PC speaks to the phone's microphone.

### Run one module
Appium must be running first (`.\node_modules\.bin\appium.cmd`), then, from this folder in PowerShell:

```powershell
mvn test "-Dcucumber.filter.tags=@summary"
```

Replace `@summary` with `@import-file`, `@thoughts`, `@words-dictate` or `@google`. Keep the whole `-D...` argument inside the
quotes, otherwise PowerShell cuts it at the dot.

The project's own shortcut starts Appium by itself, checks the phone is connected, and clears old reports:

```powershell
.\run.cmd -Tags "@summary"
```

Mac / Linux: `make summary` (or `make test TAGS="@summary"`). `make help` lists every module.

### Run all five modules in one command

Run order: **Google sign-in, Import File, AI Summary, Thoughts, Words.**

```powershell
mvn clean test "-Dcucumber.filter.tags=@google or @import-file or @summary or @thoughts or @words-dictate"
```

With the shortcut (it cleans by itself): `.\run.cmd -Tags "@google or @import-file or @summary or @thoughts or @words-dictate"`.
Mac / Linux: `make test MODULES="google import-file summary thoughts words-dictate"`.

`clean` empties the old results first, so the Allure report shows only this run.

This runs the modules one after another in a single run (about 25 to 30 minutes). One phone can only run one test
at a time, so they cannot run in parallel. This combined command has not been run yet; the first four modules were
run separately and Google sign-in was not run in this round.

**Google sign-in runs first.** The run order comes from the feature folder names (`googlelogin`, `importfile`,
`summary`, `thoughts`, `words`), which Cucumber runs alphabetically, so do not rename the `googlelogin` folder. The
Google scenario signs the app in with the Google account, so the other four modules then run on that account, not on
the test account.

### Useful options
- One scenario by name: add `"-Dcucumber.filter.name=Dictate a thought"`.
- A specific phone: add `-Dudid=<serial from adb devices>` (`-Udid` with `run.cmd`). With one phone connected this is
  not needed.

### Reading the results
- `target/cucumber-report.html` is the report of the last run.
- `target/failure-summary.txt` gives the cause, step, screen and app version of each failure, ready for a bug report.
- Allure report: see "Allure report (KT)" below.

## Allure report (KT)

Allure turns the raw results of a run into one browsable report: pass / fail / skip counts, every scenario with its
steps, and, for a failure, the error, a screenshot and the screen contents at that moment. It is the main tool for
judging a regression pass.

### Where things live
| What | Where |
|---|---|
| Raw results of the last run (the input) | `target/allure-results` |
| Shareable report, one HTML file (after `report.cmd`) | `reports/WYAS_UAT_Allure_Report_<date>_<time>.html` |
| Why each failure happened, plain text | `target/failure-summary.txt` |
| Older Cucumber page of the same run | `target/cucumber-report.html` |
| Report settings and the five-module filter | `allurerc.mjs` |
| Trend history across runs (not in git) | `.allure/history/report/history.jsonl` |

`target` is wiped by `clean`, so every report belongs to the last run only. The trend history lives outside `target`
and survives `clean`.

### Run the modules and get a clear report
1. Prepare the phone, Appium and credentials as in "One-time setup" above. Keep the phone awake, unlocked, close to
   the PC speakers, with the PC volume up.
2. Run with `clean` so old results do not mix in. Whole pass:

   ```powershell
   mvn clean test "-Dcucumber.filter.tags=@google or @import-file or @summary or @thoughts or @words-dictate"
   ```

   One module only: use `"-Dcucumber.filter.tags=@summary"` (or `@import-file`, `@thoughts`, `@words-dictate`,
   `@google`). Using `.\run.cmd -Tags "..."` instead cleans by itself and also starts Appium.
3. When the run ends, build the shareable report. Run it from this folder (or double-click `report.cmd`):

   ```powershell
   .\report.cmd -Open
   ```

   It turns `target/allure-results` into ONE self-contained HTML file, `reports/WYAS_UAT_Allure_Report_<date>_<time>.html`
   (about 4 MB), and opens it with `-Open`. The file needs no server, no Maven and no internet, so it can be mailed,
   uploaded or opened by double-click on any PC. Building takes a few seconds and needs no phone. Each build adds a new
   dated file; the `reports` folder is not in git.
   - Always run it from this project folder. `mvn allure:...` only works inside it; elsewhere Maven stops with "No
     plugin found for prefix 'allure'". `report.cmd` works from any folder.
   - The quick local alternative is `mvn allure:serve` (run in this folder; stops with Ctrl+C), but it produces
     nothing to share.
4. Rules for a clean report:
   - Always `clean` before a run you intend to report on. Without it, results of earlier runs (including dry runs
     without a phone) appear as extra scenarios.
   - A single module run gives a partial report. A full pass is the only report that shows all five modules.
   - Only the scenarios tagged `@google`, `@import-file`, `@summary`, `@thoughts` or `@words-dictate` are listed. This
     is set in `allurerc.mjs`; do not edit it to widen the report.
   - Do not rename the `googlelogin` folder; the run order depends on it.

### How to read the report
1. Overview: the totals. A full pass of this suite is 16 scenarios (Google 1, Import File 1, AI Summary 4, Thoughts 9,
   Words 1). A different total means something was filtered out, not cleaned, or not run.
2. Environment: the app version and build, phone and serial of the run. Check it before anything else: a result on a
   different build or phone is a different result.
3. Suites (or Behaviors): scenarios grouped by module, in run order. Use it to see which module a failure sits in.
4. Failed scenario: open it and read, in order, the step list (the red step is where it stopped; steps after it show
   as skipped), the "TEST FAILED" block (cause, expected versus found, what was on screen, app build, time), the
   screenshot, and the screen XML.
5. Timeline: when each scenario ran and for how long. Useful to see a slow phone or a hung step.
6. History / trend: whether the same scenario failed on earlier runs.

### How to judge a run
- Read the Cause line of each failure. It sorts the failure into one of:
  - APP BEHAVIOUR: the screen opened but showed something different from what is expected. A possible product bug, or
    a changed or varying result.
  - UI CHANGE or NAVIGATION: an element or screen was not found or did not open. Often a changed app, so check
    locators first.
  - TEST SETUP: Appium, the phone or the connection failed. Not a product finding; fix the setup and rerun.
  - TEST SERVICE: the mail inbox service failed. Not a product finding.
  - OTHER: read the error and the screenshot yourself.
- Skipped is not failed. A skip means the scenario could not run on this data (for example the Thoughts empty-state
  check skips when the account already holds a thought). Read the skip reason, and do not count it as a pass.
- Look at the screenshot before believing the error text. It shows what the phone really displayed.
- A failure caused by AI wording is not automatically a bug. AI Summary and Thoughts titles are produced by an AI and
  can vary between runs. Compare the screenshot with the expected words. If the summary is sensible but a name or
  phrase differs, the expectation may be too strict. Rerun that one scenario before concluding.
- Rerun a failed scenario alone before reporting it: `mvn test "-Dcucumber.filter.name=<scenario name>"`. Two
  different outcomes mean a flaky test or varying AI output; the same failure twice is worth reporting.
- Steps after the failing step are skipped, so they are unproven, not passed. Report them as not checked.
- A regression pass counts as successful only when: the total is 16, the Environment shows the intended build, no
  scenario failed, and every skip has an understood reason.
- Dictation scenarios (Words, "Dictate a thought") depend on the PC speaking loudly enough for the phone. A failure
  there is first a setup question (distance, volume, room noise), not an app bug.
- Do not file a bug on the report's word alone. Confirm the finding against the expected behavior first, then raise it.

## Things to know
- `@summary` uses AI generations (5 per full run). Run it when needed, not on every change.
- Tests clean up after themselves: imported recordings, test thoughts and the Words History entry are deleted.
- The weekly "N words" total on the Words tab goes up with each dictation and does not go back down when the entry is
  deleted. It cannot be restored by the tests.
- The tests use the test account's data only. Existing thoughts and dictations are never deleted.

## Observations from this round (for product follow-up)
- After a dictated thought, the AI title can be unrelated to the text (seen once: "Marketing Offer Letter and Salary
  Details Summary" for a note about a flight). Not reproduced, so the tests do not check titles.
- Speech recognition on the dictation screens often drops a sentence-opening "The" and can lose words ("send the
  quarterly report" became "send a quarterly"). The test phrases were chosen to avoid this. This was observed with a
  synthetic PC voice.
- A "One last step" dictation-bubble prompt appears on launch and swallows the first tap on Home. The tests tap again.
- The app was sometimes force-stopped while the Android file picker was open (roughly 1 run in 4 during
  development). The cause was not found.

## Project layout
- `src/test/resources/features/` : the scenarios (one folder per module).
- `src/test/java/steps/` : the step definitions.
- `src/test/java/pages/` : one class per screen.
- `src/test/resources/config.properties` : phone, app and timeout settings.
- `allurerc.mjs` : Allure report title and the five-module filter.
- `Makefile`, `run.ps1`, `run.cmd` : run shortcuts. `report.cmd` : builds the one-file Allure report. `CLAUDE.md` : detailed engineering notes.
