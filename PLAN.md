# Frond Widgets: how it works and what's planned

## The idea

Describe any widget to your own AI and get it on your home screen. Frond has no built-in AI, so there are no AI costs.

## How it works

1. Tap **Copy prompt** in Frond. It copies a link to the prompt file.
2. Paste it into your AI and describe your widget.
3. The AI reads the format rules and replies with widget code (JSON).
4. Paste the code into Frond.
5. Frond checks it and shows a preview.
6. Add it to your home screen.

If the code is wrong, Frond shows an error you can copy back to your AI to fix.

Some AI apps can't open links, so Frond should also offer **Copy full prompt**.

## Under the hood

Frond mixes engines and uses the lightest one that can do the job. The format is in [docs/SPEC.md](docs/SPEC.md).

| Engine | What it does | Updates |
|---|---|---|
| Native art | Shapes, paths, gradients, text and images, drawn into one image | Only when its data changes |
| Native live | Android's own clock and timer views | Handled by Android |
| SVG | Detailed vector artwork, drawn into the art image | Only when its data changes |
| Web (experimental) | HTML and CSS saved as a picture | On request or data change |
| Remote Compose (later) | Native animation and richer effects on Android 16+ | Not designed yet |
| Touch | Invisible tap areas | On tap |

## Limits

- No smooth animation in version 1. Remote Compose may add it on Android 16+, with a static fallback on older versions. Its library is still in alpha.
- Android limits how often widgets update and how large their images can be
- Live native text has fewer styling options than drawn text
- The web engine uses more memory and battery, and runs no JavaScript

## Competition

Google announced Create My Widget in May 2026, which makes widgets from plain-language requests using Gemini. Frond aims to stand apart by working with any AI and giving users code they can edit and share.

## Roadmap (proposed)

### 1. Format
- [x] Widget format spec, version 1 (draft)
- [x] AI prompt file (`docs/PROMPT.md`)
- [ ] Test the prompt with several AIs and collect example widgets
- [x] Public hosting for the prompt link (get-frond.vercel.app/prompt, redeploy after editing the prompt)

### 2. Core app
- [x] Kotlin project setup
- [x] Code parser with clear errors
- [x] Native renderer: text, shapes, images and bars
- [x] Time and battery data
- [x] Preview and add to home screen
- [x] Tap actions

### 3. More engines
- [ ] Live clock (done) and timer
- [ ] SVG layer
- [ ] Prototype the web layer using a VirtualDisplay, then keep it only if reliable
- [ ] Prototype Remote Compose for Android 16+ animation

### 4. Polish
- [x] Saved widget gallery, edit and delete
- [ ] Sizes and resizing
- [ ] RAM, storage and network data
- [ ] Custom fonts

### 5. Release
- [ ] Test on Android versions and launchers
- [x] Choose a license (MIT)
- [ ] Publish on GitHub, then F-Droid

### Later ideas
- Share and import widgets
- Weather and calendar data (needs extra permissions)
