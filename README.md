# Barix

**[English](README.md)** · [Português](README.pt-BR.md) · [Español](README.es.md)

<p align="center"><img src="docs/assets/preview.gif" width="280" alt="Barix: scan result screens for valid, already used and invalid tickets"></p>

Native Android app (Kotlin + Jetpack Compose) for event entry control. The gate scans a ticket QR code and the app decides on the spot, even offline, whether entry is valid, already used, or invalid. Scans are stored locally and can be synced when network returns.

Status: demo MVP. Not ready for real events. Barix is the product name; the repository and the Android package keep the `portaria` / `app.portaria` identifiers.

## What works

- Offline QR ticket validation (`PTR1`) with HMAC-SHA256 truncated to 80 bits and constant-time comparison.
- Scan decisions: VALID, ALREADY USED (shows first scan/gate), or INVALID (reason).
- 3-second debounce for the same QR (no attempt recorded).
- Local queue (Room) of immutable events for idempotent sync.
- Offline conflict resolution between two gates: lowest timestamp wins; gate id tie-break; loser becomes `DUPLICATE_LATE` (kept in audit).
- Day list with accent/case-insensitive search (name, e-mail and code), status/type filters, manual check-in with reason, undo with supervisor PIN, walk-in at the door, counters, and CSV export.
- Interface: industrial graphite (`#0B0E13`) with sky signal (`#0EA5E9`) in the dark theme and deep cerulean (`#0369A1`) in the light one; green/amber/red only for verdicts, always with a word and an icon. Top bar with active event, occupancy and sync badge; four tabs (Scan · List · Report · Settings); Settings split into Operation, Event & CSV and Sync; Express mode, torch, sound/vibration per verdict, reduced-motion support. Saira, Saira Condensed and Spline Sans Mono embedded, fully offline.
- Events: active event with occupancy, closed events, and a 3-step create-event flow (details, quotas per type, CSV guest import) stored locally; closing/reopening an event; report with occupancy by type, arrival curve by hour, Gate A × Gate B, guest CSV and audit CSV export; timeline with conflict audit (`DUPLICATE_LATE`).
- Team PIN keypad login with gate A/B selection; team PIN can be changed in Settings and reset by the supervisor.
- Simulated remote source in the app (injectable latency/failure) and optional demo server in `tools/`.
- English (default), Portuguese (Brazil) and Spanish, switched in Settings.
- CSV exports carry an issuer header (event, gate, time) and a `BX-XXXX-XXXX` integrity code.
- CSV guest import into the active event (duplicates by name and e-mail are skipped).

## What it is not

- No real ticketing/payment integration.
- No real event data or real keys.
- No Play Services required for QR scanning (bundled ML Kit).

## Screens

| Scan | Entry allowed | Already used | Invalid |
| --- | --- | --- | --- |
| <img src="docs/screenshots/scan_en_dark_100.png" alt="Scan screen in English, dark theme" width="170"> | <img src="docs/screenshots/result_valid_en_dark_100.png" alt="Entry allowed result in English, dark theme" width="170"> | <img src="docs/screenshots/result_already_used_en_dark_100.png" alt="Already used result in English, dark theme" width="170"> | <img src="docs/screenshots/result_invalid_en_dark_100.png" alt="Invalid result in English, dark theme" width="170"> |

## Stack

Kotlin 2.2.21 · Jetpack Compose + Material 3 (Compose BOM 2026.02.00) · Room 2.8.4 · DataStore 1.2.1 · CameraX 1.5.3 · ML Kit Barcode Scanning 17.3.0 (bundled) · WorkManager 2.11.1 · kotlinx-coroutines 1.10.2 · kotlinx-serialization 1.9.0 · Android Gradle Plugin 8.13.2 · Node.js (`qrcode` 1.5.4). minSdk 26, compileSdk 36, targetSdk 36, build-tools 36.0.0.

## Requirements

- Java 17
- Android SDK with platform 36 and build-tools 36.0.0
- Node.js 24+ (only for the demo tools in `tools/`)

## Quick start

```bash
cd tools
npm install
npm run generate
```

Expected output:

```text
Generated 240 tickets
Event: Gala Night — Barix Demo 2026 (EVT-DEMO-2026)
Output: tools/out
Files: demo-event.json (gitignored, contains demo key), demo-event-public.json, tickets.html
Demo PIN: 2468
Supervisor PIN: 1357
```

Open `tools/out/tickets.html`, build and install the debug APK (see Tests), sign in with the demo PIN printed by the generator and point the camera at a QR code.

## Demo tickets

The generator creates 240 fictional guests in `tools/out/` (gitignored):

- `demo-event.json`: fictional event with 240 guests and a local demo key.
- `demo-event-public.json`: manifest without the key.
- `tickets.html`: page to print or show on screen with the QRs.

The QR uses the same encoding as the app (`PTR1.<eventId>.<ticketId>.<type>.<signature>`, URL-safe Base32 signature without padding).

Demo PIN: `2468`. Supervisor PIN: `1357` (demo only).

## Testing scanning without a device

1. Generate the tickets (`npm run generate`).
2. Open `tools/out/tickets.html` in the browser.
3. Run the app on an Android device or emulator and sign in with demo PIN `2468`, operator and gate.
4. Point the camera at a QR code on the page.

Without a device or emulator in this environment, validation was done by JVM domain tests and by the fixed-vector cross-compatibility test (Kotlin + Node).

Optional demo sync server (two gates):

```bash
cd tools
npm run serve
# http://localhost:8787/health
```

The server listens on port `8787` by default (override with `PORT`) and exposes `GET /health`, `GET /event` and `POST /sync`; its store is in memory only.

## What it validates

| Rule | Covered by |
| --- | --- |
| Ticket codec `PTR1`: tampered event, ticket, type or signature is rejected; wrong key is rejected; padding, bad characters and wrong lengths are rejected | `domain/src/test/.../TicketCodecTest.kt` |
| Kotlin and Node produce the same token and signature for a fixed vector | `CrossCompatTest.kt` + `tools/vector.json` |
| Two gates scanning the same ticket offline: the earlier timestamp wins, tie breaks by gate id, the loser becomes a late duplicate | `domain/src/test/.../SyncResolverTest.kt` |
| Sync is idempotent, retries with capped backoff, reports clock skew | `domain/src/test/.../SyncCoordinatorTest.kt` |
| Manual check-in and undo need a reason; undo needs the supervisor PIN; every action is audited | `domain/src/test/.../DomainRulesTest.kt` |
| Search ignores accents and case | `domain/src/test/.../DomainRulesTest.kt` |
| Colors keep WCAG AA contrast | `app/src/test/.../ContrastTest.kt` |

## Verifying an export

The code is the first 8 hex digits of the SHA-256 of the file without its own line:

```bash
grep -v '^# integrity,' guests.csv | sha256sum | cut -c1-8
```

Compare it (ignoring case and the `BX-` prefix and dash) with the `# integrity` line. It detects edits; it is not a signature, since anyone can recompute it.

## Tests

Domain (JVM):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :domain:test
```

Tools (Node):

```bash
cd tools
npm test
```

App (JVM, no emulator):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:testDebugUnitTest
```

Lint:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:lintDebug
```

Debug APK:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:assembleDebug
```

`make check` runs the domain tests, app unit tests, lint and tools tests with the same memory limit. CI (`.github/workflows/ci.yml`) runs the Gradle steps and uploads the debug APK as an artifact.

## Structure

- `domain/`: pure Kotlin rules (codec, validation, scan decision, debounce, sync, CSV).
- `app/`: Android app (Compose, Room, DataStore, CameraX, ML Kit).
- `tools/`: demo ticket generator, QR HTML page and optional demo sync server.
- `docs/`: specification, review, progress, decisions, preview asset and screenshots.
- `design/`: visual system.
- `site/`: static showcase page and its assets.

## Known limitations

- Not tested on a real camera, physical device or emulator in this environment.
- QR scan performance not measured on a real camera.
- WorkManager background execution and sync between two physical devices were not tested.
- Paparazzi 1.3.5 was incompatible in this environment; the JVM screenshots in `docs/screenshots/` were generated with Paparazzi 2.0.0-alpha02 (`recordPaparazziDebug`), with a neutral placeholder in place of the camera preview (see `docs/revisao.md`).
- The sync server in `tools/` is an in-memory demonstration only.

## Documentation

- [docs/ESPECIFICACAO.md](docs/ESPECIFICACAO.md) — product specification
- [docs/decisions.md](docs/decisions.md) — decisions and references
- [docs/revisao.md](docs/revisao.md) — verification report and measurements
- [docs/progresso.md](docs/progresso.md) — progress log and screenshot paths
- [design/design-system.md](design/design-system.md) — Barix visual system
- [CHANGELOG.md](CHANGELOG.md) · [LEGAL.md](LEGAL.md) · [SECURITY.md](SECURITY.md) · [CONTRIBUTING.md](CONTRIBUTING.md)
- [site/index.html](site/index.html) — static showcase page

## License

[MIT](LICENSE) © Barix contributors
