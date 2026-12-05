# Progresso

## 2026-12-05

- Etapa A concluída: domínio Kotlin puro (`:domain`) com codec PTR1, validação, leitura/debounce, estado de entrada, resolução de conflito offline, sincronização idempotente com backoff/skew, busca sem acento, ações manuais auditadas, CSV e contadores. 74 testes JVM passando.
- Ferramentas: gerador Node de 240 ingressos fictícios + HTML com QRs + servidor de sync de demonstração + teste de compatibilidade cruzada (vetor fixo).
- Etapa B: app Android com Compose/Material3, tema próprio, Room, DataStore, CameraX+ML Kit, telas de login/seleção, leitura, resultado, lista, detalhe, sync e ajustes.
- Etapa C: README pt-BR/en, LEGAL, THIRD_PARTY, CHANGELOG, LICENSE, CI, revisão e progresso.

## 2026-12-05 (rodada de fechamento: capturas + testes + lint)

- Paparazzi 1.3.5 falhou por incompatibilidade com AGP 8.13.2/Gradle 8.14.4 (`lateinit property sessionParamsBuilder has not been initialized`).
- Resolução adotada: opção (a) — Paparazzi atualizado para `2.0.0-alpha02` (compatível com AGP 8.13.2 / LayoutLib v15.2.3). `:app:recordPaparazziDebug --tests app.portaria.ScreenshotTest` gerou 72 PNGs.
- Capturas reais determinísticas (relógio UTC fixo, dados fictícios, 360x800dp, pt-BR/EN, escuro/claro, fonte 100%/150%). Câmera não renderiza em JVM: placeholder neutro na tela de leitura.
- Testes do app ampliados para 45 (ViewModel com coroutines-test+Turbine, Room em memória com Robolectric + relógio injetado, recursos de a11y/strings, fontes, contraste, i18n, Paparazzi).
- Lint: 0 erros, 60 avisos.
- APK debug: 25.198.015 bytes (~24,0 MiB) com `abiFilters` arm64-v8a/armeabi-v7a e `localeFilters` en/pt-rBR/pt.
- Build limpo medido: `clean :app:assembleDebug` real 53,30 s (2G).

### Capturas (caminhos)

- `docs/screenshots/detail_en_dark_100.png`
- `docs/screenshots/detail_en_dark_150.png`
- `docs/screenshots/detail_en_light_100.png`
- `docs/screenshots/detail_en_light_150.png`
- `docs/screenshots/detail_pt-br_dark_100.png`
- `docs/screenshots/detail_pt-br_dark_150.png`
- `docs/screenshots/detail_pt-br_light_100.png`
- `docs/screenshots/detail_pt-br_light_150.png`
- `docs/screenshots/list_en_dark_100.png`
- `docs/screenshots/list_en_dark_150.png`
- `docs/screenshots/list_en_light_100.png`
- `docs/screenshots/list_en_light_150.png`
- `docs/screenshots/list_pt-br_dark_100.png`
- `docs/screenshots/list_pt-br_dark_150.png`
- `docs/screenshots/list_pt-br_light_100.png`
- `docs/screenshots/list_pt-br_light_150.png`
- `docs/screenshots/login_en_dark_100.png`
- `docs/screenshots/login_en_dark_150.png`
- `docs/screenshots/login_en_light_100.png`
- `docs/screenshots/login_en_light_150.png`
- `docs/screenshots/login_pt-br_dark_100.png`
- `docs/screenshots/login_pt-br_dark_150.png`
- `docs/screenshots/login_pt-br_light_100.png`
- `docs/screenshots/login_pt-br_light_150.png`
- `docs/screenshots/result_already_used_en_dark_100.png`
- `docs/screenshots/result_already_used_en_dark_150.png`
- `docs/screenshots/result_already_used_en_light_100.png`
- `docs/screenshots/result_already_used_en_light_150.png`
- `docs/screenshots/result_already_used_pt-br_dark_100.png`
- `docs/screenshots/result_already_used_pt-br_dark_150.png`
- `docs/screenshots/result_already_used_pt-br_light_100.png`
- `docs/screenshots/result_already_used_pt-br_light_150.png`
- `docs/screenshots/result_invalid_en_dark_100.png`
- `docs/screenshots/result_invalid_en_dark_150.png`
- `docs/screenshots/result_invalid_en_light_100.png`
- `docs/screenshots/result_invalid_en_light_150.png`
- `docs/screenshots/result_invalid_pt-br_dark_100.png`
- `docs/screenshots/result_invalid_pt-br_dark_150.png`
- `docs/screenshots/result_invalid_pt-br_light_100.png`
- `docs/screenshots/result_invalid_pt-br_light_150.png`
- `docs/screenshots/result_valid_en_dark_100.png`
- `docs/screenshots/result_valid_en_dark_150.png`
- `docs/screenshots/result_valid_en_light_100.png`
- `docs/screenshots/result_valid_en_light_150.png`
- `docs/screenshots/result_valid_pt-br_dark_100.png`
- `docs/screenshots/result_valid_pt-br_dark_150.png`
- `docs/screenshots/result_valid_pt-br_light_100.png`
- `docs/screenshots/result_valid_pt-br_light_150.png`
- `docs/screenshots/scan_en_dark_100.png`
- `docs/screenshots/scan_en_dark_150.png`
- `docs/screenshots/scan_en_light_100.png`
- `docs/screenshots/scan_en_light_150.png`
- `docs/screenshots/scan_pt-br_dark_100.png`
- `docs/screenshots/scan_pt-br_dark_150.png`
- `docs/screenshots/scan_pt-br_light_100.png`
- `docs/screenshots/scan_pt-br_light_150.png`
- `docs/screenshots/settings_en_dark_100.png`
- `docs/screenshots/settings_en_dark_150.png`
- `docs/screenshots/settings_en_light_100.png`
- `docs/screenshots/settings_en_light_150.png`
- `docs/screenshots/settings_pt-br_dark_100.png`
- `docs/screenshots/settings_pt-br_dark_150.png`
- `docs/screenshots/settings_pt-br_light_100.png`
- `docs/screenshots/settings_pt-br_light_150.png`
- `docs/screenshots/sync_en_dark_100.png`
- `docs/screenshots/sync_en_dark_150.png`
- `docs/screenshots/sync_en_light_100.png`
- `docs/screenshots/sync_en_light_150.png`
- `docs/screenshots/sync_pt-br_dark_100.png`
- `docs/screenshots/sync_pt-br_dark_150.png`
- `docs/screenshots/sync_pt-br_light_100.png`
- `docs/screenshots/sync_pt-br_light_150.png`

### Pendências honestas

- Sem teste em câmera real/aparelho/emulador.
- Sem inspeção visual humana das capturas PNG neste ambiente.
- WorkManager/sync real em rede não exercitado em aparelho.
