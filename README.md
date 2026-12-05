# Portaria

Aplicativo Android nativo (Kotlin + Jetpack Compose) para controle de entrada em eventos. A portaria lê o QR do ingresso e o app decide na hora, mesmo sem internet, se a entrada é válida, já usada ou inválida. As leituras ficam em fila local e podem ser sincronizadas quando a rede voltar.

Estado: MVP de demonstração. Não é produto pronto para evento real.

## O que funciona

- Validação offline de ingresso por QR assinado (`PTR1`) com HMAC-SHA256 truncado (80 bits) e comparação em tempo constante.
- Decisão de leitura: VÁLIDO, JÁ USADO (mostra primeira leitura/portaria) ou INVÁLIDO (motivo).
- Debounce de 3 segundos para o mesmo QR (sem gerar tentativa).
- Fila local (Room) de eventos imutáveis para sincronização idempotente.
- Resolução de conflito offline entre duas portarias: menor timestamp vence; desempate por id da portaria; a leitura perdedora vira `DUPLICADA_TARDIA` (preservada em auditoria).
- Lista do dia com busca sem acento/caixa, check-in manual com motivo, desfazer entrada com PIN de supervisor, contadores e exportação CSV.
- Fonte remota simulada no app (latência/falha injetáveis) e servidor de demonstração opcional em `tools/`.
- Tema próprio (escuro padrão, claro opcional), fontes embutidas, strings pt-BR e en.

## O que não é

- Não integra com bilheteria real, pagamento ou emissão de ingresso para venda.
- Não usa evento real, dado real ou chave real.
- Não depende de Play Services para leitura de QR (ML Kit bundled).

## Requisitos

- Java 17
- Android SDK com plataforma 36 e build-tools 36.0.0
- Node 24+ (apenas para as ferramentas de demonstração em `tools/`)

## Como gerar ingressos de demonstração

```bash
cd tools
npm install
npm run generate
```

Saída em `tools/out/` (gitignored):
- `demo-event.json`: evento fictício com 240 convidados e chave de demonstração local.
- `demo-event-public.json`: manifesto sem chave.
- `tickets.html`: página para imprimir/mostrar na tela com os QRs.

O QR usa a mesma codificação do app (`PTR1.<eventoId>.<ingressoId>.<tipo>.<assinatura>`, assinatura Base32 URL-safe sem padding).

## Como testar a leitura sem aparelho

1. Gere os ingressos (`npm run generate`).
2. Abra `tools/out/tickets.html` no navegador.
3. Rode o app em um aparelho ou emulador Android e faça login com o PIN de demonstração `2468`, operador e portaria.
4. Aponte a câmera para um QR da página.

Sem aparelho/emulador neste ambiente, a validação foi feita por testes JVM do domínio e pelo teste de compatibilidade cruzada do vetor fixo (Kotlin + Node).

Servidor de sincronização de demonstração (opcional, duas portarias):

```bash
cd tools
npm run serve
# http://localhost:8787/health
```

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

## Estrutura

- `domain/`: regras puras Kotlin (codec, validação, leitura, debounce, sync, CSV).
- `app/`: app Android (Compose, Room, DataStore, CameraX, ML Kit).
- `tools/`: gerador de ingressos, HTML de QRs e servidor de sync de demonstração.
- `docs/`: especificação, revisão e progresso.
- `design/`: sistema visual.

## Limitações conhecidas

- Não testado em câmera real, aparelho físico ou emulador neste ambiente.
- Desempenho de leitura de QR em câmera real não medido.
- Paparazzi foi avaliado, mas as capturas JVM não foram geradas neste ambiente por incompatibilidade do layoutlib/Paparazzi 1.3.5 com a combinação usada (ver `docs/revisao.md`).
- O servidor de sync em `tools/` é apenas demonstração em memória.
