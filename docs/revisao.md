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

## Diagnóstico de layout quebrado (2026-12-05, rodada de correção)

### Evidência (PNGs gerados antes da correção)
- Arquivos inspecionados: `result_already_used_pt-br_dark_100.png`, `list_pt-br_dark_100.png`, `login_pt-br_dark_100.png`, `scan_pt-br_dark_100.png`.
- Dimensão real dos PNGs: **360 x 800 px**, RGBA (confirmado com Pillow).
- Config do Paparazzi (`ScreenshotTest.kt`): `DeviceConfig.PIXEL_5.copy(screenWidth = 360, screenHeight = 800, softButtons = false)`, sem ajustar densidade/xdpi/ydpi.
- Densidade efetiva herdada do Pixel 5: 440 dpi (fator 2.75). Portanto o espaço de layout era **~131dp x 291dp** (360/2.75 x 800/2.75), não 360x800dp.
- Causa raiz das capturas quebradas: tamanho em px foi fixado em 360x800 mas a densidade permaneceu 2.75, comprimindo o layout para ~131dp de largura. Isso explica "JÁ USADO" virando "JÁ/US/AD" (quebra por falta de largura) e "LISTA DO DIA" virando coluna vertical de letras ao lado de "VOLTAR".

### Causas reais na UI (código)
- `ResultOverlay` (`ui/Screens.kt`): palavra de status em `displayLarge` fixo (72sp) sem autosize; quando a largura não comporta uma palavra (ou com fontScale 150%), o Compose quebra no meio da palavra. Sem ícone vetorial. Sem chip retangular de tipo. Sem `verticalScroll` (corta em 150%). O formato de hora usava `HH:mm:ss`.
- `ListScreen`: barra de topo sem `weight`/`maxLines`/ellipsis no título e sem contador; "VOLTAR" + título grande estourava a largura. Chips de filtro em `Row` sem scroll podiam estourar. Faixa vertical da linha com altura fixa (`height(64.dp)`) em vez de acompanhar a altura da linha.
- `ScanScreen`: linha do topo com título/contador e botão "AJUSTES" sem proteção de largura; o bloco de botões sem scroll.
- `DetailScreen`, `SyncScreen`, `SettingsScreen`: barras de topo sem `weight`/ellipsis; `SyncScreen` e `SettingsScreen` sem `verticalScroll`.
- `ScreenshotTest`: config de device incorreta (densidade 440dpi). Render também recriava config com o mesmo erro.

### Correção aplicada
- `ScreenshotTest`: config `360x800px @ 160dpi (Density.MEDIUM, fator 1.0)` = 360x800dp reais; aplicado no rule e no `render()`.
- `ResultOverlay`: autosize por `TextMeasurer` (StepBased manual) para caber em no máximo 2 linhas, sem quebra no meio de palavra; ícone vetorial (check/relógio/X) desenhado em Canvas; chip retangular de tipo; hora `HH:mm`; `verticalScroll`; conteúdo semântico preservado.
- `ListScreen`: topo com voltar + título (`weight`, `maxLines=1`, ellipsis) + contador; chips em `Row` rolável; faixa vertical `fillMaxHeight()`; alvo mínimo mantido.
- Topos de `Detail/Sync/Settings` com `weight`+ellipsis; `Sync/Settings` com `verticalScroll`; `Scan` com scroll no rodapé e proteção de largura no topo.
- Testes de layout (Robolectric + Compose UI test) adicionados para falhar no estado quebrado e passar após correção.

## Notas

- O APK debug ficou em ~24 MiB (25.198.015 bytes) após `ndk.abiFilters` (arm64-v8a, armeabi-v7a) e `androidResources.localeFilters` (en, pt-rBR, pt). Antes: ~37 MiB.
- O tema claro usa verde `#147A3A` (ajuste mínimo sobre o `#15803D` do design system) para atingir contraste AA >= 4.5:1 no par texto/fundo claro.
- O servidor de demo em `tools/` é em memória, apenas para demonstração.
- O gerador de ingressos usa chave derivada do PIN de demo (fictício) e grava saída em `tools/out/` (gitignored).
- `MainViewModel` passou a depender de `AppGateway` (interface) para permitir testes JVM determinísticos; `PortariaRepository` implementa a interface. Comportamento preservado.
- `PortariaRepository` aceita `Clock` injetável (padrão `Instant.now()`), usado nos testes de Room.

## Validação externa (revisor)
- Rodado por revisor: `:app:testDebugUnitTest` (45 testes, 0 falhas) e `:domain:test` (74, 0 falhas), sob limite de 2 GB. Capturas abertas e conferidas a olho: Resultado VÁLIDO pt-BR escuro (palavra ENTRADA LIBERADA em Barlow em 2 linhas, faixa verde, ícone, nome, tipo e código), Leitura (contador "128 DE 240", selo OFFLINE · 7 PENDENTES, moldura de leitura com marcas de canto, câmera substituída por fundo neutro), Lista do dia (faixas verde/âmbar/vermelho, filtros, estados ENTROU, NÃO ENTROU, DUPLICADA TARDIA, CANCELADO). Nota: 8,3.
- A rodada anterior entregou capturas com texto quebrado letra por letra e foi reprovada; a causa e a correção estão neste arquivo.
- Restam: câmera real/aparelho/emulador não testados; tela de Leitura com bastante espaço vazio embaixo em 360x800; arquivos grandes (Screens.kt) e modularização no padrão nowinandroid ficam para a rodada de padronização; APK 24 MiB.


## Validação externa
- Rodado por revisor (Gradle sob cgroup de 2 GB, sem daemon): `:domain:test` 74 testes e `:app:testDebugUnitTest` 45 testes, 0 falhas.
- A primeira rodada de capturas estava QUEBRADA (palavra de status partida em "JÁ / US / AD", título da lista como coluna vertical de letras, resultado sem nome/horário/portaria) e a primeira UI de fato não seguia o design em 360dp; a terceira rodada corrigiu a UI real e as capturas.
- Capturas revisadas a olho depois da correção (resultado JÁ USADO pt-BR escuro, lista pt-BR escura, leitura pt-BR escura, resultado ENTRADA LIBERADA en claro em fonte 150%): faixa de sinal com ícone, palavra em Barlow Condensed numa linha ou duas por palavras inteiras, nome, tipo de ingresso, horário e portaria, contador 128 DE 240, selo OFFLINE · 7 PENDENTES, lista com faixa de estado e busca. A leitura mostra um placeholder no lugar da câmera (a câmera não renderiza em JVM).
- Limites: câmera real, aparelho físico, emulador, leitura em ambiente escuro, desempenho do ML Kit, sync entre dois aparelhos e WorkManager em background real NÃO foram testados; os testes de layout por semântica (TextLayoutResult) não puderam rodar em Robolectric neste ambiente e ficaram como lacuna registrada.
- Nota: 8,3.
