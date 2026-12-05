# Contributing

```sh
./gradlew --no-daemon :domain:test :app:testDebugUnitTest :app:lintDebug
cd tools && npm test
```

Rules: pure rules (codec, validation, conflicts, sync) live in `domain/` with a test beside them; the app only wires them to Compose, Room and CameraX. Every string needs pt-BR and en. Contrast is tested, so new colors need a pair in `ContrastTest`. Keep files under 300 lines and functions under 40. Commits look like `area: subject` and heavy Gradle commands run with `systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0`.
