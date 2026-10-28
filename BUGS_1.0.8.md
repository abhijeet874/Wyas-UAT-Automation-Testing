# Oneverse app 1.0.8: bug list

App: Oneverse 1.0.8 (build 13) · Phone: HMD Vibe2 5G, Android 16 · Found by automation, 22–27 Oct 2026

## Bugs

**Bug 1. Custom Generate does not follow the prompt**
- Where: Open a recording → Generate Summary → Custom Generate
- Steps: Choose English. Write the prompt "List only the action items". Tap Generate.
- Expected: Only the action items.
- Actual: The normal full summary comes (Overview, Agenda and Topics, Action Items). The prompt is ignored.

**Bug 2. Custom Generate does not use the chosen language (Hindi)**
- Where: Open a recording → Generate Summary → Custom Generate
- Steps: Choose Hindi. Write any prompt. Tap Generate.
- Expected: The summary is in Hindi.
- Actual: The summary is in English. (Hindi works from "Add New".)

**Bug 3. Ask One inside a recording does not answer**
- Where: Open a recording → Ask One tab (at the bottom)
- Steps: Ask "Who will fix the refresh bug and by when?" and tap Send.
- Expected: An answer from the recording in a few seconds.
- Actual: The question stays on the screen and no answer comes, even after 1 minute. (The main Ask One tab answers.)

**Bug 4. "Share Link" option is missing**
- Where: Open a recording → ⋮ menu → Share
- Expected: "Share Audio" and "Share Link".
- Actual: Only "Share Audio". The recording link cannot be shared.

**Bug 5. Ask One does not answer general questions**
- Where: Ask One tab (bottom bar)
- Steps: Ask "What is 2 plus 3?"
- Expected: An answer ("5").
- Actual: It says "I'm scoped to meeting analysis and organizational knowledge tasks…" and does not answer.

**Bug 6. Wrong word "1 recordings" on a folder**
- Where: Folders tab
- Steps: Put 1 recording in a folder.
- Expected: "1 recording".
- Actual: The folder card says "1 recordings".

**Bug 7. Summary options show before there is a summary**
- Where: Open a new recording (no summary yet) → ⋮ menu
- Expected: No summary options until a summary exists.
- Actual: "Regenerate", "Edit Summary" and "Share Summary" are shown.

**Bug 8. "New folder" and "Rename folder" pop-ups look different**
- Where: Folders tab → New folder, and inside a folder → Folder actions → Rename
- Expected: The same design (name box, colours, buttons).
- Actual: "New folder" has the new design (8 named colours, "Create folder", no Cancel). "Rename Folder" has the old design (9 colour circles, Cancel / Save).

**Bug 9. A new recording does not show on Home at once**
- Where: Home → Recordings list
- Steps: Make or import a recording.
- Expected: It shows in the list at once.
- Actual: Sometimes it shows only after about 20 seconds or after pulling down to refresh.

**Bug 10. Deleting a folder can delete its recordings by mistake**
- Where: Inside a folder → Folder actions → Delete
- Expected: "Also delete all recordings" is not ticked by default.
- Actual: It is ticked by default, so the recordings are deleted too unless the user unticks it.
