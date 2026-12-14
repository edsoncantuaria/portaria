# Portaria

English · [Português](README.pt-BR.md)

<p align="center"><img src="docs/assets/preview.gif" width="280" alt="Portaria: scan result screens for valid, already used and invalid tickets"></p>

Native Android app (Kotlin + Jetpack Compose) for event entry control. The gate scans a ticket QR code and the app decides on the spot, even offline, whether entry is valid, already used, or invalid. Scans are stored locally and can be synced when network returns.

Status: demo MVP with the "Catraca" UI/UX (turnstile direction). Not ready for real events.

## What works

- Offline QR ticket validation (`PTR1`) with HMAC-SHA256 truncated to 80 bits and constant-time comparison.
- Scan decisions: VALID, ALREADY USED (shows first scan/gate), or INVALID (reason).
- 3-second debounce for the same QR (no attempt recorded).
- Local queue (Room) of immutable events for idempotent sync.
- Offline conflict resolution between two gates: lowest timestamp wins; gate id tie-break; loser becomes `DUPLICATE_LATE` (kept in audit).
- Day list with accent/case-insensitive search, status/type filters, manual check-in with reason, undo with supervisor PIN, walk-in at the door, counters, and CSV export.
- "Catraca" interface: night graphite (`#121216`) with signal yellow (`#FFC800`) as the only action color; green/amber/red only as verdicts; 45° zebra stripe reserved for offline; odometer counter, recent-entries tape, verdict stamp that closes itself in 2.5s, Express mode (compact flash for valid tickets), torch, sound/vibration per verdict, bottom tab bar (Scan · List · Report · Settings), optional light theme, reduced-motion support. Saira, Saira Condensed and Spline Sans Mono embedded, fully offline.
- My events: active event with occupancy, closed events, and a 3-step create-event flow (details, quotas per type, CSV guest import) stored locally; closing/reopening an event; report with occupancy by type, arrival curve by hour, gate A × B, guest CSV and audit CSV export; timeline with conflict audit (`DUPLICATE_LATE`).
- Team PIN keypad login with gate A/B selection; team PIN can be changed in Settings and reset by the supervisor.
- Simulated remote source in the app (injectable latency/failure) and optional demo server in `tools/`.
- pt-BR and en strings.

## What it is not

- No real ticketing/payment integration.
- No real event data or real keys.
- No Play Services required for QR scanning (bundled ML Kit).

## Quickstart

```bash
cd tools
npm install
npm run generate
```

Expected output:

```text
Generated 240 tickets
Event: Noite de Gala — Encontro Demo Portaria 2026 (EVT-DEMO-2026)
Output: tools/out
Files: demo-event.json (gitignored, contains demo key), demo-event-public.json, tickets.html
```

Open `tools/out/tickets.html`, install the debug APK, sign in with the demo PIN printed by the generator and point the camera at a QR code.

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

## Demo tickets

```bash
cd tools
npm install
npm run generate
```

Output in `tools/out/` (gitignored): `demo-event.json`, `demo-event-public.json`, `tickets.html`.

Demo PIN: `2468`. Supervisor PIN: `1357` (demo only).

## Tests

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :domain:test
cd tools && npm test
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:testDebugUnitTest
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:lintDebug
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:assembleDebug
```

## Known limitations

- Not tested on real camera, physical device, or emulator in this environment.
- QR scan performance not measured on real camera.
- Paparazzi screenshots were attempted but not generated in this environment due to a Paparazzi 1.3.5/layoutlib incompatibility with the used setup (see `docs/revisao.md`).
