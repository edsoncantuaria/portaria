# Decisions

## Reference project (issue #39): android/nowinandroid

| Reference | What I mirrored | Where | Divergence |
| --- | --- | --- | --- |
| nowinandroid modules | Pure rules separated from the Android app | `domain/` (Kotlin, JVM tests) and `app/` | Two modules only, not `core/` + `feature/`: the app has one feature set |
| nowinandroid CONTRIBUTING | Small PRs with a template and a test plan | `CONTRIBUTING.md`, `.github/PULL_REQUEST_TEMPLATE.md` | Commit style `area: subject` |
| nowinandroid build | Gradle Kotlin DSL, wrapper, CI that runs unit tests, lint and assemble | `build.gradle.kts`, `.github/workflows/ci.yml` | No benchmark module |

## Product choices

- The ticket code `PTR1` is signed with HMAC-SHA256 truncated to 80 bits and compared in constant time; the decision never needs the network.
- Offline conflict between two gates: earlier timestamp wins, tie breaks by gate id, the loser is kept as a late duplicate for audit.
- Status always has a word and an icon as well as a color.
- The demo key lives only in `tools/out/` (git-ignored).

## Found and fixed in this pass

- `app/src/main/res/font/inter_*.ttf` and `jetbrains_mono_*.ttf` were HTML error pages from a failed download, so the app would not have loaded those fonts. They are now real TrueType files and `FontResourceTest` checks the file header, not just existence.
- The list label "NÃO ENTROU" was drawn with the decorative hairline color (about 1.3:1 on the dark background). It now uses the secondary text color.

## Open

- `ui/Screens.kt` (794 lines) was split into one file per screen (largest: `ScanScreen.kt`, 226 lines).
- Not tested on a physical camera or an emulator; screenshots in `docs/screenshots` predate the label color fix and should be regenerated.

## Barix repositioning

- Brand only: folder, package, applicationId, repository and the demo salts keep `portaria`, so installed data and generated tickets stay compatible.
- English moved to `values/`; `values-en/` removed as redundant. Bundle language splits are disabled so the in-app selector always has all three.
- The integrity code is a truncated SHA-256, not a signature: it flags edits and can be recomputed by anyone.
- The landing shows "<12ms" for the signature check and states that it was not benchmarked on a device.
- Both offline gates admit the same ticket until sync; the landing says so.
