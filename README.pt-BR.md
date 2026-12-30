# Barix

[English](README.md) · **[Português](README.pt-BR.md)** · [Español](README.es.md)

<p align="center"><img src="docs/assets/preview.gif" width="280" alt="Barix: telas de resultado de leitura para ingresso válido, já usado e inválido"></p>

Aplicativo Android nativo (Kotlin + Jetpack Compose) para controle de entrada em eventos. A portaria lê o QR do ingresso e o app decide na hora, mesmo sem internet, se a entrada é válida, já usada ou inválida. As leituras ficam em fila local e podem ser sincronizadas quando a rede voltar.

Estado: MVP de demonstração. Não é produto pronto para evento real. Barix é o nome do produto; o repositório e o pacote Android mantêm os identificadores `portaria` / `app.portaria`.

## O que funciona

- Validação offline de ingresso por QR assinado (`PTR1`) com HMAC-SHA256 truncado (80 bits) e comparação em tempo constante.
- Decisão de leitura: VÁLIDO, JÁ USADO (mostra primeira leitura/portaria) ou INVÁLIDO (motivo).
- Debounce de 3 segundos para o mesmo QR (sem gerar tentativa).
- Fila local (Room) de eventos imutáveis para sincronização idempotente.
- Resolução de conflito offline entre duas portarias: menor timestamp vence; desempate por id da portaria; a leitura perdedora vira `DUPLICATE_LATE` (preservada em auditoria).
- Lista do dia com busca sem acento/caixa (nome, e-mail e código), filtros por estado/tipo, check-in manual com motivo, desfazer entrada com PIN de supervisor, walk-in na porta, contadores e exportação CSV.
- Interface: grafite industrial (`#0B0E13`) com azul-sinal (`#0EA5E9`) no tema escuro e cerúleo profundo (`#0369A1`) no claro; verde/âmbar/vermelho só em veredito, sempre com palavra e ícone. Topo com evento ativo, lotação e selo de sync; quatro abas (Ler · Lista · Relatório · Ajustes); Ajustes divididos em Operação, Evento e CSV e Sync; Modo Expresso, lanterna, som/vibração por veredito, redução de movimento. Saira, Saira Condensed e Spline Sans Mono embutidas, 100% offline.
- Eventos: evento ativo com ocupação, encerrados e criação em 3 passos (dados, cotas por tipo, importação CSV de convidados) salva no aparelho; fechar/reabrir evento; relatório com ocupação por tipo, curva por hora, Portaria A × B, CSV de convidados e de auditoria; linha do tempo com auditoria de conflitos (`DUPLICATE_LATE`).
- Login com teclado numérico próprio e escolha Portaria A/B; PIN da equipe trocável nos Ajustes e restaurável pelo supervisor.
- Fonte remota simulada no app (latência/falha injetáveis) e servidor de demonstração opcional em `tools/`.
- Inglês (padrão), português (Brasil) e espanhol, trocados nos Ajustes.
- Os CSVs exportados levam cabeçalho do emissor (evento, portaria, horário) e um código de integridade `BX-XXXX-XXXX`.
- Importação CSV de convidados no evento ativo (duplicados por nome e e-mail são ignorados).

## O que não é

- Não integra com bilheteria real, pagamento ou emissão de ingresso para venda.
- Não usa evento real, dado real ou chave real.
- Não depende de Play Services para leitura de QR (ML Kit bundled).

## Telas

| Leitura | Entrada liberada | Já usado | Inválido |
| --- | --- | --- | --- |
| <img src="docs/screenshots/scan_pt-br_dark_100.png" alt="Tela de leitura em pt-BR, tema escuro" width="170"> | <img src="docs/screenshots/result_valid_pt-br_dark_100.png" alt="Resultado de entrada liberada em pt-BR, tema escuro" width="170"> | <img src="docs/screenshots/result_already_used_pt-br_dark_100.png" alt="Resultado de ingresso já usado em pt-BR, tema escuro" width="170"> | <img src="docs/screenshots/result_invalid_pt-br_dark_100.png" alt="Resultado de ingresso inválido em pt-BR, tema escuro" width="170"> |

## Tecnologia

Kotlin 2.2.21 · Jetpack Compose + Material 3 (Compose BOM 2026.02.00) · Room 2.8.4 · DataStore 1.2.1 · CameraX 1.5.3 · ML Kit Barcode Scanning 17.3.0 (bundled) · WorkManager 2.11.1 · kotlinx-coroutines 1.10.2 · kotlinx-serialization 1.9.0 · Android Gradle Plugin 8.13.2 · Node.js (`qrcode` 1.5.4). minSdk 26, compileSdk 36, targetSdk 36, build-tools 36.0.0.

## Requisitos

- Java 17
- Android SDK com plataforma 36 e build-tools 36.0.0
- Node.js 24+ (apenas para as ferramentas de demonstração em `tools/`)

## Início rápido

```bash
cd tools
npm install
npm run generate
```

Saída esperada:

```text
Generated 240 tickets
Event: Gala Night — Barix Demo 2026 (EVT-DEMO-2026)
Output: tools/out
Files: demo-event.json (gitignored, contains demo key), demo-event-public.json, tickets.html
Demo PIN: 2468
Supervisor PIN: 1357
```

Abrir `tools/out/tickets.html`, gerar e instalar o APK de debug (ver Testes), entrar com o PIN de demonstração impresso pelo gerador e apontar a câmera para um QR.

## Ingressos de demonstração

O gerador cria 240 convidados fictícios em `tools/out/` (gitignored):

- `demo-event.json`: evento fictício com 240 convidados e chave de demonstração local.
- `demo-event-public.json`: manifesto sem chave.
- `tickets.html`: página para imprimir ou mostrar na tela com os QRs.

O QR usa a mesma codificação do app (`PTR1.<eventId>.<ticketId>.<type>.<signature>`, assinatura Base32 URL-safe sem padding).

PIN de demonstração: `2468`. PIN de supervisor: `1357` (apenas demonstração).

## Como testar a leitura sem aparelho

1. Gerar os ingressos (`npm run generate`).
2. Abrir `tools/out/tickets.html` no navegador.
3. Rodar o app em um aparelho ou emulador Android e entrar com o PIN de demonstração `2468`, operador e portaria.
4. Apontar a câmera para um QR da página.

Sem aparelho ou emulador neste ambiente, a validação foi feita por testes JVM do domínio e pelo teste de compatibilidade cruzada do vetor fixo (Kotlin + Node).

Servidor de sincronização de demonstração (opcional, duas portarias):

```bash
cd tools
npm run serve
# http://localhost:8787/health
```

O servidor escuta na porta `8787` por padrão (alterável por `PORT`) e expõe `GET /health`, `GET /event` e `POST /sync`; o armazenamento é apenas em memória.

## O que é validado

| Regra | Coberta por |
| --- | --- |
| Codec do ingresso `PTR1`: evento, ingresso, tipo ou assinatura adulterados são rejeitados; chave errada é rejeitada; padding, caracteres inválidos e tamanhos errados são rejeitados | `domain/src/test/.../TicketCodecTest.kt` |
| Kotlin e Node geram o mesmo token e a mesma assinatura para um vetor fixo | `CrossCompatTest.kt` + `tools/vector.json` |
| Duas portarias leem o mesmo ingresso offline: vence o menor timestamp, empate decide pelo id da portaria, a perdedora vira duplicada tardia | `domain/src/test/.../SyncResolverTest.kt` |
| A sincronização é idempotente, tenta de novo com backoff limitado e avisa desvio de relógio | `domain/src/test/.../SyncCoordinatorTest.kt` |
| Check-in manual e desfazer exigem motivo; desfazer exige o PIN do supervisor; toda ação é auditada | `domain/src/test/.../DomainRulesTest.kt` |
| A busca ignora acento e caixa | `domain/src/test/.../DomainRulesTest.kt` |
| As cores mantêm contraste WCAG AA | `app/src/test/.../ContrastTest.kt` |

## Conferindo uma exportação

O código são os 8 primeiros dígitos hexadecimais do SHA-256 do arquivo sem a própria linha:

```bash
grep -v '^# integrity,' convidados.csv | sha256sum | cut -c1-8
```

Compare (sem diferenciar maiúsculas e ignorando o `BX-` e o hífen) com a linha `# integrity`. Detecta edição; não é assinatura, pois qualquer pessoa pode recalcular.

## Testes

Domínio (JVM):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :domain:test
```

Ferramentas (Node):

```bash
cd tools
npm test
```

App (JVM, sem emulador):

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:testDebugUnitTest
```

Lint:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:lintDebug
```

APK debug:

```bash
systemd-run --user --scope -p MemoryMax=2G -p MemorySwapMax=0 ./gradlew --no-daemon :app:assembleDebug
```

`make check` roda os testes de domínio, os testes unitários do app, o lint e os testes das ferramentas com o mesmo limite de memória. O CI (`.github/workflows/ci.yml`) executa os passos do Gradle e publica o APK de debug como artefato.

## Estrutura

- `domain/`: regras puras Kotlin (codec, validação, decisão de leitura, debounce, sync, CSV).
- `app/`: app Android (Compose, Room, DataStore, CameraX, ML Kit).
- `tools/`: gerador de ingressos de demonstração, página HTML de QRs e servidor de sync de demonstração opcional.
- `docs/`: especificação, revisão, progresso, decisões, asset de prévia e capturas de tela.
- `design/`: sistema visual.
- `site/`: página estática de vitrine e seus assets.

## Limitações conhecidas

- Não testado em câmera real, aparelho físico ou emulador neste ambiente.
- Desempenho de leitura de QR em câmera real não medido.
- Execução em background do WorkManager e sincronização entre dois aparelhos físicos não foram testadas.
- O Paparazzi 1.3.5 era incompatível neste ambiente; as capturas JVM em `docs/screenshots/` foram geradas com Paparazzi 2.0.0-alpha02 (`recordPaparazziDebug`), com um placeholder neutro no lugar do preview da câmera (ver `docs/revisao.md`).
- O servidor de sync em `tools/` é apenas demonstração em memória.

## Documentação

- [docs/ESPECIFICACAO.md](docs/ESPECIFICACAO.md) — especificação do produto
- [docs/decisions.md](docs/decisions.md) — decisões e referências
- [docs/revisao.md](docs/revisao.md) — relatório de verificação e medições
- [docs/progresso.md](docs/progresso.md) — registro de progresso e caminhos das capturas
- [design/design-system.md](design/design-system.md) — sistema visual do Barix
- [CHANGELOG.md](CHANGELOG.md) · [LEGAL.md](LEGAL.md) · [SECURITY.md](SECURITY.md) · [CONTRIBUTING.md](CONTRIBUTING.md)
- [site/index.html](site/index.html) — página estática de vitrine

## Licença

[MIT](LICENSE) © Barix contributors
