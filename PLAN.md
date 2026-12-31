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

Frond reads the code and draws the widget natively. It doesn't run code or use a web view.

| Layer | What it does | Updates |
|---|---|---|
| Art | Shapes, paths, gradients, text and images, drawn into one image | Only when its data changes |
| Live | Android's own clock, timer and progress views | Handled by Android |
| Touch | Invisible tap areas | On tap |

Simple expressions connect the design to data, for example `"sweep": "battery * 3.6"`.

## Limits

- No smooth animation
- Android limits how often widgets update and how large their images can be
- Live native text has fewer styling options than drawn text

## Roadmap (proposed)

### 1. Format
- [ ] Widget format spec, version 1
- [ ] AI prompt file and example widgets
- [ ] Public hosting for the prompt link

### 2. Core app
- [ ] Kotlin project setup
- [ ] Code parser with clear errors
- [ ] Renderer for text, shapes, images and progress bars
- [ ] Time and battery data
- [ ] Preview and add to home screen
- [ ] Tap to open apps

### 3. Polish
- [ ] Saved widget gallery, edit and delete
- [ ] Sizes and resizing
- [ ] RAM, storage and network data
- [ ] Custom fonts

### 4. Release
- [ ] Test on Android versions and launchers
- [ ] Choose a license
- [ ] Publish on GitHub, then F-Droid

### Later ideas
- Share and import widgets
- Weather and calendar data (needs extra permissions)
