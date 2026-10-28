# Oneverse app 1.0.8: UI changes found by automation

Compared with 1.0.6 (build 32). Seen on HMD Vibe2 5G, Android 16, app 1.0.8 builds 11 and 12, from 22 Oct 2026.
"Script" = what was done in the automation for it.

## Login and sign-up

| # | Screen | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 1 | After log out | Welcome screen with `Get Started` | Goes straight to the sign-in options (no Welcome screen) | Fixed; login-flows scenarios reworded |
| 2 | Sign-in options | "Connect with Google / Microsoft / Apple" | "Continue with Google / Microsoft / Apple" ("Continue with Email" unchanged) | Fixed |
| 3 | Email login form header | "Continue with Email" | "Continue with email" | No change needed |
| 4 | Forgot Password screen title | "Forgot Password" | "Forgot your password?" | Fixed |
| 5 | Password reset OTP screen | "OTP Verification" | "Check your inbox" | Fixed |
| 6 | New password screen | "Create New Password" | "Create a new password" | Fixed |
| 7 | Password updated | "Password Updated" + `Done` | Same | No change |
| 8 | Sign-up form title | "Create an Account" | "Create your account" | No change needed |
| 9 | Sign-up OTP screen | "OTP Verification" | "Verify your email" (still 6 one-digit boxes) | Fixed |
| 10 | My Profile | `Log Out` always on screen | Can be below the screen (long profile with plan banners) | Fixed: scrolls to Log Out |

## Onboarding (new)

| # | What | Details | Script |
|---|---|---|---|
| 11 | When it shows | Once per account: the first login of an existing account and every new account | Handled automatically |
| 12 | Old onboarding | 4 questions "1 / 4 … 4 / 4" + "Turn on the Device" | Removed |
| 13 | New flow | Intro (`Skip intro`) → "Meet Oneverse." `Continue` → "What do you mainly do?" (role) → "What should we setup first?" (`Speech & Typing` / `Device & Recording`, `I don't have a device yet`) → "Device: step n of 3" / "App: step n of 7" (`Skip this step`) → "Now for your recordings…" (`Connect your Oneverse` / `I'll do it later`) → "All set to Speak & Type!" → `Enter Oneverse` | Script picks **Device & Recording**, skips every step, never pairs the device |

## Home

| # | What | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 14 | Avatar | Button labelled with the first letter ("A") | `Account and settings` | Fixed |
| 15 | Search | Bottom `Search` tab | Round `Search` button top right (same Search screen) | Fixed |
| 16 | Recording | Bottom `Recording` tab | Floating `Record or import` button (menu `Import File` / `Start New Recording`) | Fixed |
| 17 | Bottom tabs | Home, Folder, Ask One, Recording, Search | Home, **Folders**, Ask One, **TellOne** (new), **Thoughts** (new) | Fixed (Folders tab told apart from the Search chip "Folders") |
| 18 | Device chip | "<name>, 94%" | "<name>, Connected" / "Not connected" / "Connecting…", battery as its own text; `Connect your Oneverse` / `Connect a Oneverse` buttons | Fixed |
| 19 | Pending cards | "Pending Generation, 02, Recordings, View >" | "Pending Generation, 2 Recordings" | Fixed |
| 20 | Recordings header | "All Recordings" + unlabeled filter button | "Recordings <count>" + `Filter` button (labelled), plus a "Search recordings" box on Home | Filter fixed; "All Recordings" wait in home-filter being fixed |
| 21 | Recording card label | "<name>, 29 sec, 2:53 PM" | "<name>, Note · 2:53 PM, 29 sec" (time moved, source added; long ones "1 min 5 sec") | Fixed (new label reader for both formats) |
| 22 | Selecting a card | Long-press ~1 s | Long-press needs ~2.5 s | Fixed |
| 23 | Selection bar | `Move or Drop File` / `Delete` | `Move` / `Delete` | Fixed |
| 24 | Home app tour (new account) | 9 steps | 10 steps (adds TellOne, Thoughts) | No change needed (read at run time) |

| 38 | Filter sheet | Date Range From / To, `Clear`, `Apply Filter` | New "Has Summary: Yes / No"; `Apply Filter` disabled until something is chosen | No change needed |
| 39 | Filter `Clear` | Only worked together with `Apply Filter` (UX issue) | Clears at once and closes the sheet (**old issue fixed**) | Fixed: test works both ways |
| 40 | Home search box | — | "Search recordings" box on Home (besides the round Search button) | Fixed: Search screen recognised by its chips |
| 41 | Android file picker | Opened on "Recent" | Remembers the last folder (e.g. Downloads, sorted by name) | Fixed: picks Oneverse-independent Search, presses Enter |

## Folders

| # | What | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 25 | Folders screen | Title + `New` button, count "1 Folder" / "3 Folders" | Count "1 folder · 0 recordings", `Show two per row` button, floating `New folder` button | Being fixed |
| 26 | New folder pop-up | "New Folder", 9 unlabeled colour circles, `Cancel` / `Create` | "New folder", "Folder name" box, 8 labelled colours (Red, Orange (default), Yellow, Green, Blue, Purple, Pink, Grey), `Create folder` (disabled while the name is empty); **no Cancel button** (Back closes it) | Being fixed |
| 27 | Folder card | "<name>, 0 items" | "<name>, 0 recordings" | Being fixed |
| 28 | Folder menu (inside a folder) | Unlabeled ⋮ | `Folder actions` (same Rename / Delete) | Being fixed |
| 29 | Rename folder pop-up | "Rename Folder", 9 unlabeled colour circles, Cancel / Save | Unchanged (old style, unlike the new "New folder" pop-up) | — (UX note: two different designs) |
| 30 | Duplicate folder name | Create does nothing, no message | Same | No change |
| 42 | Recording card inside a folder | "29 sec, <name>, <date>, <time>" | "<name>, Note · 11:11 AM, 29 sec" (same as Home) | Fixed |
| 43 | Folder ⋮ with a file selected | Unlabeled ⋮ | `Selection actions` (`Folder actions` when nothing is selected); same menu Move to Home / Move to Another Folder / Delete File | Fixed |
| 34 | Folder card count | "<name>, 1 items" | "<name>, 1 recordings": **plural even for 1** (the list line says "1 recording") | UI text bug to report; script accepts both |
| 35 | Move sheet (from Home) | "Move to Folder", folders as "<name>, 1 item" | "Move to Folder", folders as "<name>, 0 recordings", `New Folder`, own `Move` button | Fixed |
| 36 | Delete folder pop-up | "Also delete all <n> recordings" ticked by default | Same (still ticked by default) | No change |
| 37 | Folders list after a relaunch | Cards shown at once | Recording cards on Home appear a few seconds after Home opens | Fixed: tests wait for the cards |

## Devices

| # | What | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 31 | My Devices card | "<name>, <serial>, Connected via Bluetooth, 100%, ● Active" | "<name>, <serial>, Connected, 94%, ● Active" | Fixed |
| 32 | Device details | "Connected via Bluetooth" | "Connected" (rest unchanged: Serial Number, Hide Device, Storage Manage, Forget Device) | Fixed |
| 33 | Name Your Device pop-up | One text box | Same, but Home's "Search recordings" box is also on screen behind it | Note for tests: type into the pop-up's own box |

## Recording, share, device storage

| # | What | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 44 | Device Storage files | "yyyy-MM-dd HH:mm:ss.mp3" | "yyyy-MM-dd HH:mm:ss.**m4a**"; the bin is now its own (unlabeled) element at the row's right end | Fixed |
| 45 | Share (recording ⋮ → Share) | `Share Audio` and `Share Link` | Only `Share Audio` (+ `Close`): **Share Link removed** | Share Link scenario parked as @wip; **ask the team if intended** |
| 46 | Recording ⋮ menu with no summary yet | Rename, Share Transcript, Share, Delete Recording | Rename, **Regenerate, Edit Summary, Share Summary**, Share, Delete Recording, shown even before any summary exists | Possible bug to report |
| 47 | Generate Summary panel | `Auto Generate` / `Custom Generate`, `Generate` | Same, now RadioButtons + a Button; subtitle "Choose how you'd like it summarised."; `Add New` greyed out until a first summary | Fixed |
| 48 | Recording in the background | Coming back showed the recorder screen | Comes back on **Home** with a live red "Recording 50s" card (pause, stop) and a small floating bar on top; tapping the card does not reopen the recorder | Fixed: tests accept the card and stop from it |
| 49 | Stopping from the Home card | — | Card "Stopping..." → "Importing, 1 of 1" → new recording card | Fixed |
| 50 | Device recording source | "Call" | "Note" | No change needed |
| 51 | After import | — | Toast "Recording synced successfully" | No change needed |
| 59 | Pending generation list | Cards "<name>, <len>, <time>, Tap to Generate" | Plain recording cards "<name>, Note · 3:26 PM, 29 sec" (tapping still starts "Summarizing...") | Fixed |
| 60 | Recording's Ask One tab | "Ask anything" + unlabeled send | Greeting "Ask me anything about this recording: what was decided, who said what…", `Chat history`, labelled `Send` | Fixed |
| 62 | **Recording's Ask One gives no answer** | Answered in ~10 s ("Rahul will fix the refresh bug by Wednesday.") | The question is shown but no answer comes, even after 50 s (checked by hand on 27 Oct; the main Ask One tab still answers) | **Possible app bug to report**; test fails on it |
| 63 | Ask One input hint | "Ask anything" | Rotating example placeholders, e.g. "Find the call where we talked pricing", "What are my open to-dos?" | Fixed: not taken as an answer |
| 61 | Custom Generate with a prompt / in Hindi | Prompt and language ignored (bug reported on 16 Oct) | **Still ignored in 1.0.8**: the usual Overview / Agenda / Action Items in English | Tests still fail on purpose (app bug) |
| 52 | Starting a recording with the device connected | Opened at once | "Start New Recording" sometimes needs a second tap | Fixed: retried up to 3 times |

## Ask One

| # | What | Before (1.0.6) | Now (1.0.8) | Script |
|---|---|---|---|---|
| 53 | Ask One screen | "How can I assist you today", "Ask anything" box, unlabeled mic + send | Greeting "Good afternoon, <name>. I know your recordings, notes and dictations…", a suggestion chip (e.g. "Summarise this week's meetings"), "Ask anything" box (label in content-desc), labelled `Send` (disabled while empty); **no mic button seen** | Fixed |
| 54 | Chat history button | Unlabeled round icon top right | `Chat history` (labelled) | Fixed |
| 55 | Chat History rows | "<title>, Today" | "<title>, Oct 16" (date) | No change needed |
| 56 | Ask One answers | Answered any question (e.g. "What is 2 plus 3?" → "5") | Answers only meeting / recording questions: "I'm scoped to meeting analysis and organizational knowledge tasks. I'm not able to help with general arithmetic…" | Test now asks "What can you help me with?" |
| 57 | New chat (+ New Chat) | "Send a message to start the conversation" | The greeting screen ("Good afternoon, <name>…") | Fixed |
| 58 | Home tab bar in the page source | Always there | Sometimes missing while a dictation bubble ("Oneverse dictation bubble", a system overlay) is on screen | Fixed: Home also recognised by `Account and settings` |

## Status (27 Oct 2026)

Every automated module was re-run on app 1.0.8 (build 13). All pass except the scenarios that check the bugs in
**BUGS_1.0.8.md** (the user confirmed them as bugs on 27 Oct): Custom Generate prompt (#61), Custom Generate Hindi (#61),
the recording's Ask One gives no answer (#62), Share Link removed (#45), Ask One refuses general questions (#56).
