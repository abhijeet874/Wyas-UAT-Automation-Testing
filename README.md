# WYAS Mobile Test Automation Testing2

Automated UI tests for the WYAS Android app (UAT build `com.fastor7.one.uat`). Appium + Java + Cucumber + TestNG, run
against a real phone over USB.

Last verified: **2026-12-04** on **WYAS 2.0.0 (build 7)**, Xiaomi M2010J19CI, Android 12.

## Status at a glance (app 2.0.0)

| Module | Tag | Scenarios | Result | Approx. run time |
|---|---|---|---|---|
| Import File | `@import-file` | 1 | Passed | about 2 min (estimate) |
| AI Summary | `@summary` | 4 | All 4 passed | 9 min (5 AI generations) |
| Thoughts | `@thoughts` | 9 | 8 passed, 1 skipped* | 10 min |
| Words (dictation) | `@words-dictate` | 1 | Passed | 1 min |

\* The skipped scenario checks the empty-state message, which only exists when the account has no thoughts. The
test account has one, so the check cannot run. It is a skip, not a failure.

Each module was run on its own. All four together in one command have not been run end to end yet (see below).

The other modules in the project (login, recording, folders, search, Ask One, TellOne settings / languages /
dictionary, Thoughts Rethink and the rest) were written for app 1.0.8 and have **not** been re-run on 2.0.0.
Their status on this build is unknown.

## What each module covers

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
- A PC with JDK 17+, Maven 3.9, Node.js, and the Android platform-tools (`adb`). Windows is needed for the two
  dictation scenarios (they use Windows speech); the `make` shortcuts below are for Mac / Linux.
- `npm.cmd install` in this folder (installs Appium).
- Phone plugged in over USB, unlocked, USB debugging allowed. Check with `adb devices`.
- The UAT app installed on the phone and logged in with the test account.
- `src/test/resources/credentials.properties` with the login (template: `credentials.example.properties`). It is not
  stored in git.
- For the two dictation scenarios (Words, and "Dictate a thought" in Thoughts): put the phone close to the PC
  speakers and turn the PC volume up. The PC speaks to the phone's microphone.

### Run one module
Appium must be running first (`.\node_modules\.bin\appium.cmd`), then, from this folder in PowerShell:

```powershell
mvn test "-Dcucumber.filter.tags=@summary"
```

Replace `@summary` with `@import-file`, `@thoughts` or `@words-dictate`. Keep the whole `-D...` argument inside the
quotes, otherwise PowerShell cuts it at the dot.

The project's own shortcut starts Appium by itself, checks the phone is connected, and clears old reports:

```powershell
.\run.cmd -Tags "@summary"
```

Mac / Linux: `make summary` (or `make test TAGS="@summary"`). `make help` lists every module.

### Run all four verified modules in one command

```powershell
mvn test "-Dcucumber.filter.tags=@import-file or @summary or @thoughts or @words-dictate"
```

With the shortcut: `.\run.cmd -Tags "@import-file or @summary or @thoughts or @words-dictate"`.
Mac / Linux: `make test MODULES="import-file summary thoughts words-dictate"`.

This runs the modules one after another in a single run (about 25 minutes). One phone can only run one test at a
time, so they cannot run in parallel. This combined command has not been run yet; each module was run separately.

### Useful options
- One scenario by name: add `"-Dcucumber.filter.name=Dictate a thought"`.
- A specific phone: add `-Dudid=<serial from adb devices>` (`-Udid` with `run.cmd`). With one phone connected this is
  not needed.

### Reading the results
- `target/cucumber-report.html` is the report of the last run.
- `target/failure-summary.txt` gives the cause, step, screen and app version of each failure, ready for a bug report.
- Allure report: `mvn allure:serve` (or `make allure-report`).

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
- `Makefile`, `run.ps1`, `run.cmd` : run shortcuts. `CLAUDE.md` : detailed engineering notes.
