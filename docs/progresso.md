# Progresso

## 2026-12-05

- Etapa A concluída: domínio Kotlin puro (`:domain`) com codec PTR1, validação, leitura/debounce, estado de entrada, resolução de conflito offline, sincronização idempotente com backoff/skew, busca sem acento, ações manuais auditadas, CSV e contadores. 74 testes JVM passando.
- Ferramentas: gerador Node de 240 ingressos fictícios + HTML com QRs + servidor de sync de demonstração + teste de compatibilidade cruzada (vetor fixo).
- Etapa B parcial: app Android com Compose/Material3, tema próprio, Room, DataStore, CameraX+ML Kit, telas de login/seleção, leitura, resultado, lista, detalhe, sync e ajustes. Lint sem erros. APK debug gerado.
- Etapa C: README pt-BR/en, LEGAL, THIRD_PARTY, CHANGELOG, LICENSE, CI, revisão e progresso.

Pendências honestas: capturas Paparazzi não geradas por incompatibilidade (ver `docs/revisao.md`); sem teste em câmera real/aparelho/emulador.
