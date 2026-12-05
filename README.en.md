# Portaria

Native Android app (Kotlin + Jetpack Compose) for event entry control. The gate scans a ticket QR code and the app decides on the spot, even offline, whether entry is valid, already used, or invalid. Scans are stored locally and can be synced when network returns.

Status: demo MVP. Not ready for real events.

## What works

- Offline QR ticket validation (`PTR1`) with HMAC-SHA256 truncated to 80 bits and constant-time comparison.
- Scan decisions: VALID, ALREADY USED (shows first scan/gate), or INVALID (reason).
- 3-second debounce for the same QR (no attempt recorded).
- Local queue (Room) of immutable events for idempotent sync.
- Offline conflict resolution between two gates: lowest timestamp wins; gate id tie-break; loser becomes `DUPLICATE_LATE` (kept in audit).
- Day list with accent/case-insensitive search, manual check-in with reason, undo with supervisor PIN, counters, and CSV export.
- Simulated remote source in the app (injectable latency/failure) and optional demo server in `tools/`.
- Custom theme (dark default, optional light), embedded fonts, pt-BR and en strings.

## What it is not

- No real ticketing/payment integration.
- No real event data or real keys.
- No Play Services required for QR scanning (bundled ML Kit).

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
