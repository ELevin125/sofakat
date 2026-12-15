# Sofakat: start here

Sofakat is a custom home screen for a Xiaomi TV box, replacing Projectivy Launcher. The look is designed and approved. No app code exists yet.

## What's in here

| Path | What it is |
| --- | --- |
| `docs/PURPOSE.md` | What we're building, for whom, and what it won't do |
| `docs/DECISIONS.md` | What's settled, what was rejected, what's still open |
| `docs/DESIGN.md` | Exact sizes, colours, type, shapes, motion and behaviour |
| `docs/PLAN.md` | Build order, starting with a small test app |
| `mockup/index.html` | Clickable mockup. Works offline in any browser |
| `screenshots/` | The approved screens at 1920 x 1080 |
| `assets/` | App icon, TV banner, wallpapers, icons, colours and font, ready for Android |
| `CLAUDE.md` | Working rules for Claude Code |

Keep the folder structure as it is. The mockup loads its wallpapers and font from `assets/`.

## First message for Claude on the new PC

Put this folder where the project should live, open Claude there, and paste:

> Read README.md, CLAUDE.md and everything in docs/. Look at the screenshots and open mockup/index.html. Then scope Phase 0 and Phase 1 from docs/PLAN.md and check with me before writing any code.

## Where things stand

- **Done:** visual design, wallpapers, icons, colours, approach.
- **Next:** Phase 0 (read facts off the box, about 20 minutes), then the test app.
- **Biggest unknown:** whether YouTube Music keeps playing while our home screen is drawn over it. Nothing has been tried on the real box yet.
