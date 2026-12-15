# Sofakat

Android TV home screen app in Kotlin and Compose for TV. Read `docs/` before proposing work.

## Working rules

- Scope the work and check with Emil before writing code.
- Prefer small, targeted changes over rewrites. Keep it simple.
- Write tests for plain logic: calendar and holidays, palette choice, key mapping, version comparison.
- Emil is an experienced Unity/C# developer and new to Kotlin and Android. Explain Android-specific ideas briefly, not basic programming.
- When a decision changes, update `docs/DECISIONS.md` in the same change.

## Design rules

- `docs/DESIGN.md` and `screenshots/` are the source of truth for the look. Match them; don't restyle.
- Nothing smaller than 12sp. This is read from a couch.
- Every control must work with a D-pad, and focus must always be visible.
- No blur. The box has 2 GB of RAM and may be decoding video underneath.
- Don't add widgets. The empty space is intentional.

## Safety rules

- Never disable the stock Google launcher until Home works reliably with the real remote.
- Never commit the signing key or its passwords.
- Test the Home button with the physical remote. `adb shell input keyevent` doesn't go through the same path.
