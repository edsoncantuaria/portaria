# Changelog

## Unreleased

- Fix: bundled Inter and JetBrains Mono font files were HTML error pages; replaced with real TrueType files and a header check in `FontResourceTest`.
- Fix: contrast of the "NÃO ENTROU" label in the guest list.
- Showcase kit: README in English and Portuguese, hero/og/preview assets, static landing page in `site/`, community files, `docs/decisions.md`.

## 0.1.0 - 2026-12-05

- Domínio Kotlin puro: codec PTR1 (HMAC-SHA256 truncado 80 bits, Base32 URL-safe), validação, regras de leitura, debounce, resolução de conflito offline e sincronização idempotente.
- Ferramentas de demonstração: gerador de 240 ingressos fictícios, HTML com QRs e servidor de sync opcional (Node).
- App Android: Compose + Material3, tema próprio, Room, DataStore, CameraX + ML Kit (bundled), fluxo de leitura/resultado, lista, detalhe, sync e ajustes.
- Testes JVM de domínio e testes de i18n/contraste do app.
- CI Gradle (GitHub Actions).
