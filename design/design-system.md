# Barix — Industrial Graphite + Sky Signal / Deep Cerulean

A gate console: read at arm's length, at night, with a queue waiting.

## Palette

| Role | Dark (default) | Light |
| --- | --- | --- |
| Background | `#0B0E13` | `#F6F8FA` |
| Surface | `#141922` | `#FFFFFF` |
| Recess | `#1C2330` | `#ECF0F5` |
| Hairline | `#283244` | `#D3DCE6` |
| Text | `#F3F6FA` | `#0F172A` |
| Secondary | `#9AA6B8` | `#475569` |
| Action | `#0EA5E9` | `#0369A1` |
| Valid (verdict only) | `#22C55E` | `#15803D` |
| Already used (verdict only) | `#F59E0B` | `#B45309` |
| Invalid (verdict only) | `#EF4444` | `#B91C1C` |

Contrast is checked by `ContrastTest`.

## Type

- Saira Condensed 700: verdicts and titles.
- Saira 400/600/700: body and controls.
- Spline Sans Mono 400/600 with tabular figures: codes, counters, times, badges.

All embedded; no CDN.

## Form, icons, motion

- Radius 3–4dp, 1dp hairlines, no shadows.
- One icon family drawn on a 24 grid with 1.75 stroke (`ui/Icons.kt`).
- Mark: turnstile post and arms (`ic_barix_mark.xml`, `site/favicon.svg`).
- 160–220ms, only alpha, scale and translation; a 2dp filament marks the active tab. System reduced motion turns it off.
- A verdict is never color alone: word, icon, sound and vibration.

## Navigation

Top bar (event, gate, occupancy, `OFFLINE · N PENDING` badge opening Sync) and four fixed tabs: Scan, List, Report, Settings. One scroll per area; creating things is a top action, never a form at the end of a list.

## Fingerprint

| Dimension | Barix |
| --- | --- |
| Layout | Operational console; proof-first landing with an interactive turnstile and a conflict matrix |
| Type | Saira Condensed + Saira + Spline Sans Mono |
| Color/field | Blue-graphite field, sky blue action |
| Form | 3–4px radius, hairlines, 1.75 stroke icons |
| Navigation | Status bar with sync badge + four tabs with top filament; sticky blurred bar on the web |
| Motion | Reading beam and verdict entry |
