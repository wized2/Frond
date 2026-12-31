# CLAUDE.md

## Project

Frond Widgets ("Frond") is an Android app for fully customizable home screen widgets written by the user's own AI.

Flow: copy the prompt URL, give it to any AI with a widget description, paste the returned code into Frond, preview, add to home screen.

Priorities: wide visual freedom with maximum efficiency.

## Current state

`app/` is a Kotlin app (`com.endroid.frond`) with the parser, native renderer and home screen widget, using platform APIs only; CI in `.github/workflows/build.yml` builds it. A push to `main` publishes a release for the `versionName` in `app/build.gradle.kts`.

- `docs/SPEC.md`: widget format, version 1 (draft)
- `PLAN.md`: how it works, competition and roadmap
- `BRAND.md`: name, colors, fonts, logo, voice
- `assets/frond-logo.svg`: logo
- `design/mockups/`: Home, Create and Preview screens. These are design references that run in a design canvas, not app code.

## Architecture (draft)

- Widget code is declarative JSON, defined in `docs/SPEC.md`
- Build order, native first:
  1. Native art: Canvas drawing into one bitmap
  2. Native live: RemoteViews (TextClock, Chronometer)
  3. SVG: vector artwork drawn into the art bitmap
  4. Web (experimental): HTML and CSS rendered off screen to an image, no JavaScript or network. Prototype with a VirtualDisplay.
  5. Remote Compose (later): animation on Android 16+, static fallback below. Library is in alpha.
- Invisible tap zones for actions
- Simple expressions for data, such as `"sweep": "battery * 3.6"`

## Rules

- Kotlin for the Android app
- Use the lightest engine that can do the job
- Redraw a widget only when data it uses changes
- Keep widget bitmaps at the widget's real size to stay within Android's memory limit
- Treat pasted widget code, SVG and HTML as untrusted input: validate it and limit sizes and layer counts
- Errors must be readable and easy to paste back to an AI
- The prompt and the spec must stay in step with the renderer

## Git

- Work on `beta`. `main` is for stable releases.
- Never commit signing keys or secrets.
