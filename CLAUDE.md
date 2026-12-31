# CLAUDE.md

## Project

Frond Widgets ("Frond") is an Android app for fully customizable home screen widgets written by the user's own AI.

Flow: copy the prompt URL, give it to any AI with a widget description, paste the returned code into Frond, preview, add to home screen.

Priorities: wide visual freedom with maximum efficiency.

## Current state

Planning. There is no app code yet. Branding and mockups are in place.

- `BRAND.md`: name, colors, fonts, logo, voice
- `assets/frond-logo.svg`: logo
- `design/mockups/`: Home, Create and Preview screens. These are design references that run in a design canvas, not app code.

## Architecture (proposed, spec not written yet)

- Widget code is declarative JSON, not executable code. No WebView or HTML rendering.
- Three layers:
  1. Art: shapes, paths, gradients, text and images drawn on a Canvas into one bitmap
  2. Live: native RemoteViews (TextClock, Chronometer, ProgressBar)
  3. Touch: invisible tap zones
- Simple expressions for data, such as `"sweep": "battery * 3.6"`
- Version 1 scope: text, shapes, images, progress bars, time, battery, tap-to-open

## Rules

- Kotlin for the Android app
- Redraw a widget only when data it uses changes
- Keep widget bitmaps at the widget's real size to stay within Android's memory limit
- Treat pasted widget code as untrusted input: validate it and limit sizes and layer counts
- Errors must be readable and easy to paste back to an AI
- The prompt and the spec must stay in step with the renderer

## Git

- Work on `beta`. `main` is for stable releases.
- Never commit signing keys or secrets.
