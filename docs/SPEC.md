# Frond widget format, version 1 (draft)

A widget is one JSON object. Frond picks the right engine for each layer.

| Engine | Layers | Use for | Cost |
|---|---|---|---|
| Native art | `rect`, `circle`, `arc`, `line`, `path`, `text`, `bar`, `image`, `group` | Almost everything | Low |
| Native live | `clock`, `timer` | Time that must stay exact | Lowest |
| SVG | `svg` | Detailed vector artwork | Low to medium |
| Web | `web` | Looks that need HTML and CSS | High |

Always prefer native. Use SVG or web only when native layers can't produce the look.

## Widget

```json
{
  "frond": 1,
  "name": "Battery ring",
  "size": { "cols": 2, "rows": 2 },
  "background": { "fill": "#0D110F", "radius": 28 },
  "layers": []
}
```

One grid cell is 100 units, so a 2 × 2 widget is 200 × 200. `x` and `y` start at the top left. The canvas scales to fit the real widget and the background fills the rest.

Layers draw in order, first at the bottom. Text is one line, centered vertically in its box. Strokes are centered on the shape's edge.

## Common fields

| Field | Meaning |
|---|---|
| `type` | Layer type, required |
| `x`, `y`, `w`, `h` | Position and size |
| `opacity` | 0 to 1 |
| `rotate` | Degrees, around the center |
| `visible` | Expression; hidden when 0 or false |
| `tap` | Action when tapped |

## Paint

`fill` and `stroke` take `"#RRGGBB"`, `"#AARRGGBB"` or a gradient:

```json
{ "type": "linear", "angle": 135, "colors": ["#7ED9A0", "#245C42"] }
```

Gradient `type` is `linear`, `radial` or `sweep`. Shapes also take `strokeWidth` and `shadow` (`{ "blur": 8, "dx": 0, "dy": 4, "color": "#66000000" }`).

## Native art layers

| Type | Own fields |
|---|---|
| `rect` | `radius` |
| `circle` | none; fits inside `w` × `h` |
| `arc` | `start`, `sweep` (degrees, 0 is the top), `strokeWidth`, `cap` |
| `line` | `x2`, `y2`, `strokeWidth`, `cap` |
| `path` | `d` (SVG path data, in widget units) |
| `text` | `text`, `fontSize`, `font` (`sans`, `serif`, `mono`), `weight`, `align` |
| `bar` | `value` (0 to 100), `track`, `radius` |
| `image` | `src` (name of an image the user added in Frond), `fit`, `radius` |
| `group` | `layers`, positioned relative to the group |

A `group` with `repeat` (up to 100) draws its layers that many times with `i` counting from 0. Stroked shapes take `dash`; text takes `maxLines`, `letterSpacing` and `italic`.

Colors may also be wallpaper theme names: `@primary`, `@onPrimary`, `@primaryContainer`, `@onPrimaryContainer`, `@secondary`, `@tertiary`, `@surface`, `@onSurface`, `@muted`.

More values: `year`, `yearday`, `ram`, `storage`, `ramFree`, `storageFree`, `{nextAlarm}`. More functions: `floor`, `ceil`, `abs`, `if`. More actions: `open_alarms`.

Also: text takes `"fit": "shrink"` (shrinks to fit `w`) and `"case"` (`upper`, `lower`). Values: `hour12`, `{monthLong}`, `{dayLong}`, `{greeting}`. Functions: `sin`, `cos` (degrees), `sqrt`, `clamp`. Actions: `open_calendar`, `open_settings` with `panel` (`main`, `wifi`, `bluetooth`, `battery`, `display`, `sound`, `storage`).

`rect`, `circle` and the background take `grain` (0 to 1) and `innerGlow` (`blur`, `color`). Paints may be `auto` (readable on what is underneath) or `auto_accent`.

Calendar: `{nextEvent}`, `{nextEventTime}`, `{event2}`, `{event3}` and their times, and the value `events`.

`wave` and `polygon` layers, `backdropBlur`, `gloss`, `blur`, `blend` and gradient `stops` are described in `frond-widget/SKILL.md`.

## Native live layers

```json
{ "type": "clock", "x": 20, "y": 70, "w": 160, "h": 60, "format": "HH:mm", "fontSize": 44, "color": "#EEF5F0" }
```

`timer` counts up or down (`"mode": "up"` or `"down"`) from or to `target` (`"2027-01-01"` or `"2027-01-01T18:30"`). Live layers always sit above the art, can't be rotated and use system fonts.

## SVG layer

```json
{ "type": "svg", "x": 0, "y": 0, "w": 200, "h": 200, "code": "<svg viewBox='0 0 100 100'>…</svg>" }
```

Drawn into the art image. No scripts, animation or external links.

## Web layer

```json
{ "type": "web", "x": 0, "y": 0, "w": 200, "h": 200, "html": "<div>…</div>", "refresh": "manual" }
```

Frond renders the HTML off screen and saves a picture of it. It is not a live web page.

- One web layer per widget
- No JavaScript and no network
- `refresh` is `manual` or `data` (when a used value changes)
- Use `{battery}` style placeholders for data

This engine is experimental. A prototype using a VirtualDisplay must first prove it renders reliably in the background.

## Animation

Not part of version 1. Remote Compose (Android 16+) is a candidate for a later version, with a static fallback on older Android.

## Data and expressions

Values: `battery` (0 to 100), `charging` (0 or 1), `hour`, `minute`, `day`, `month`, `weekday` (1 is Monday). Text braces also take `monthName` (Dec) and `dayName` (Thu), in the phone's language.

Numeric fields accept a number or an expression:

```json
"sweep": "battery * 3.6"
```

Operators: `+ - * / %`, `< > <= >= == !=`, parentheses, `min`, `max`, `round`.

In text, braces hold a value or expression: `"{battery}%"`, `"{round(hour / 24 * 100)}%"`.

Drawn time values don't update to the exact minute. Use a `clock` layer for time.

## Tap actions

```json
"tap": { "action": "open_app", "package": "com.android.settings" }
```

Actions: `open_app`, `open_url`, `refresh`. A tap area is the layer's rectangle.

## Limits and errors

- 64 KB of code, 200 layers, groups 4 deep
- Web layer HTML up to 32 KB
- Unknown fields are ignored; unknown layer types are errors

Errors name the layer and the problem, so they can be pasted back to the AI:

```
Layer 3 (arc): "sweep" uses unknown value "batery".
```

## Example

```json
{
  "frond": 1,
  "name": "Battery ring",
  "size": { "cols": 2, "rows": 2 },
  "background": { "fill": "#0D110F", "radius": 28 },
  "layers": [
    { "type": "arc", "x": 25, "y": 25, "w": 150, "h": 150, "start": 0, "sweep": 360, "stroke": "#245C42", "strokeWidth": 14 },
    { "type": "arc", "x": 25, "y": 25, "w": 150, "h": 150, "start": 0, "sweep": "battery * 3.6", "stroke": "#7ED9A0", "strokeWidth": 14, "cap": "round" },
    { "type": "text", "x": 25, "y": 80, "w": 150, "h": 40, "text": "{battery}%", "fontSize": 34, "weight": 700, "align": "center", "fill": "#EEF5F0" }
  ]
}
```
