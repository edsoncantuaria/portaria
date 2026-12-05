# Revisão

Data: 2026-12-05 (rodada final desta sessão)

## Números reais (verificados no final)

Comandos executados com limite de memória (`systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon ...`), um por vez:

| Verificação | Resultado real |
|---|---|
| `:domain:test` | BUILD SUCCESSFUL. 74 testes, 0 falhas, 0 erros (12 suites). |
| `tools npm test` | 4 testes, 4 passaram, 0 falhas. |
| `:app:testDebugUnitTest` | BUILD SUCCESSFUL. 45 testes, 0 falhas, 0 erros (8 suites). |
| `:app:lintDebug` | BUILD SUCCESSFUL. 0 erros, 60 avisos. |
| `:app:assembleDebug` | BUILD SUCCESSFUL. APK: `app/build/outputs/apk/debug/app-debug.apk` (25.198.015 bytes, ~24,0 MiB). |
| `clean :app:assembleDebug` (tempo) | real 53,30 s (user 228,67 s, sys 4,25 s), mesmo limite de 2G. |

## Testes por módulo (detalhe)

- `:domain` (74): `Base32UrlTest`, `CounterCalculatorTest`, `CsvExportTest`, `EntryStateResolverTest`, `ManualActionsTest`, `ScanServiceTest`, `SearchNormalizerTest`, `SyncCoordinatorTest`, `SyncResolverTest`, `TicketCodecTest`, `TicketValidatorTest`, `CrossCompatTest`.
- `tools/` (4): compatibilidade de vetor, geração de 240 convidados, QR e rejeição de PIN errado.
- `:app` (45): `ContrastTest` (2), `FontResourceTest` (4), `I18nTest` (2), `MainViewModelTest` (20), `RepositoryRoomTest` (11), `ResultSemanticsTest` (3), `ScanScreenUiTest` (2), `ScreenshotTest` (1, gera 72 PNGs Paparazzi).

Total: 123 testes automatizados passando (74 domínio + 4 tools + 45 app).

## Versões fixadas (verificadas)

- AGP 8.13.2 (Google Maven, estável)
- Gradle wrapper 8.14.4 (bin)
- Kotlin 2.2.21
- KSP 2.2.21-2.0.4
- Compose BOM 2026.02.00
- Room 2.8.4
- CameraX 1.5.3
- ML Kit barcode-scanning 17.3.0
- WorkManager 2.11.1
- DataStore 1.2.1
- kotlinx-coroutines 1.10.2
- kotlinx-serialization JSON 1.9.0
- Paparazzi 2.0.0-alpha02 (subiu de 1.3.5; ver "Capturas")
- compileSdk/targetSdk 36 (build-tools 36.0.0 instalado), minSdk 26

## O que foi validado

- Codec PTR1: vetor fixo, roundtrip, Base32 URL-safe, HMAC-SHA256 truncado 80 bits, comparação em tempo constante, adulteração de cada campo.
- Validação: formato, evento errado, assinatura inválida, tipo não permitido, cancelado, fora da janela.
- Leitura: primeiro válido, já usado (mostra primeira leitura/portaria e registra tentativa), inválido registra tentativa, debounce de 3s sem gerar tentativa.
- Conflito offline: duas portarias, menor timestamp vence, desempate por portaria, perdedora vira `DUPLICADA_TARDIA` preservada.
- Sincronização: idempotente (repetição não duplica), lotes com falha e backoff, skew de relógio.
- Manual/desfazer: motivo obrigatório, PIN de supervisor, auditoria.
- Busca sem acento/caixa, CSV, contadores.
- i18n: chaves iguais em `values`, `values-en`, `values-pt-rBR`; teste falha se faltar chave.
- Contraste: teste lê pares reais do `Theme.kt` e verifica AA.
- Compatibilidade cruzada: `tools/vector.json` verificado pelo teste Kotlin e pelo teste Node.
- ViewModel (JVM, coroutines-test + Turbine, relógio/fluxos controlados por fake): login sucesso/falha, scan válido com nome preenchido, já usado com horário/portaria, inválido por cada motivo (formato, assinatura, evento, tipo, cancelado, janela), debounce (scan retorna null não altera estado), não logado ignora, dismiss/novo scan, pendentes offline, sync, falha de sync/clock skew expostos em settings, conflito `DUPLICADA_TARDIA` aparece na lista, toggles de ajustes, check-in manual e desfazer com PIN delegado.
- Repositório Room (Robolectric, banco em memória, relógio injetado dentro da janela do evento): semeia 240 convidados, scan válido cria registro pendente, duplicata cria tentativa, contagem de pendentes, sync limpa pendentes, sync mantém pendentes em falha e recupera depois, check-in manual exige motivo, desfazer exige PIN de supervisor, CSV contém convidados/cabeçalho, contadores refletem entradas.
- Acessibilidade (recurso de string, pt-BR): anúncio de resultado válido contém "Entrada liberada" + nome + tipo; já usado contém nome/tipo/portaria; inválido contém motivo.
- Fontes: arquivos TTF de Barlow Condensed, Inter e JetBrains Mono presentes em `app/src/main/res/font/` e famílias expostas em `Theme.kt` (teste automatizado). Confirmação visual dos glifos nos PNGs: não realizada neste ambiente (não há inspeção visual humana aqui); a renderização Paparazzi usa os recursos do app.
- Capturas Paparazzi: 72 PNGs gerados (9 telas x 2 idiomas x 2 temas x 2 escalas de fonte) em `docs/screenshots/`.

## O que NÃO foi testado

- Câmera real.
- Aparelho físico Android.
- Emulador.
- Desempenho de leitura de QR em câmera real.
- Fluxo de sincronização com servidor `tools/` em rede real entre dois aparelhos.
- WorkManager em execução real de background.
- Inspeção visual humana das capturas PNG (ambiente sem revisor visual; as capturas foram geradas e os caminhos estão listados).

## Capturas (resolução)

Tentativa anterior (registrada): Paparazzi 1.3.5 falhou com `lateinit property sessionParamsBuilder has not been initialized` em `app.cash.paparazzi.PaparazziSdk`.

Resolução adotada (opção a): subida do Paparazzi para `2.0.0-alpha02`, versão compatível com AGP 8.13.2 / Gradle 8.14.4 / compileSdk 36 (LayoutLib v15.2.3; releases do cashapp/paparazzi). O teste `ScreenshotTest` gera as capturas com `recordPaparazziDebug`.

Observações das capturas:
- A câmera não renderiza em JVM; a tela de leitura usa um fundo neutro com rótulo "CAMERA PREVIEW (JVM)" no lugar do preview real.
- Relógio fixo (UTC) e dados fictícios coerentes.
- Idiomas: pt-BR (`pt-rBR`) e EN (`en`). Temas: escuro e claro. Escala de fonte: 100% e 150%. Dispositivo: 360x800dp.
- Arquivos em `docs/screenshots/` (72 PNGs, nomes claros). Lista completa em `docs/progresso.md`.

## Notas

- O APK debug ficou em ~24 MiB (25.198.015 bytes) após `ndk.abiFilters` (arm64-v8a, armeabi-v7a) e `androidResources.localeFilters` (en, pt-rBR, pt). Antes: ~37 MiB.
- O tema claro usa verde `#147A3A` (ajuste mínimo sobre o `#15803D` do design system) para atingir contraste AA >= 4.5:1 no par texto/fundo claro.
- O servidor de demo em `tools/` é em memória, apenas para demonstração.
- O gerador de ingressos usa chave derivada do PIN de demo (fictício) e grava saída em `tools/out/` (gitignored).
- `MainViewModel` passou a depender de `AppGateway` (interface) para permitir testes JVM determinísticos; `PortariaRepository` implementa a interface. Comportamento preservado.
- `PortariaRepository` aceita `Clock` injetável (padrão `Instant.now()`), usado nos testes de Room.
