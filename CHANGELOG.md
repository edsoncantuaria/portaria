# Changelog

## Unreleased

### Barix

- Product renamed to Barix (package, applicationId and repository unchanged).
- Visual system "Industrial Graphite + Sky Signal / Deep Cerulean" replaces "Catraca"; new mark and icons.
- English is the default language; Portuguese (Brazil) and Spanish selectable in Settings.
- Top bar with occupancy and sync badge, four fixed tabs, Settings sub-tabs, empty states with direct actions.
- CSV guest import into the active event.
- CSV exports gained an issuer header and a `BX-XXXX-XXXX` integrity code.
- Demo PIN no longer shown on the login screen.
- Landing page rebuilt (EN/PT/ES); screenshots regenerated.

### Previous ("Catraca", superseded)

- UI/UX "Catraca": grafite noturno `#121216` + amarelo-sinal `#FFC800` como única cor de ação (verde/âmbar/vermelho só veredito), faixa zebrada 45° só no offline, fontes Saira/Saira Condensed/Spline Sans Mono embutidas, tab bar inferior (Escanear · Lista · Relatório · Ajustes), tema claro opcional e redução de movimento.
- Scanner: contador odômetro com pulso, faltam e resumo por tipo, alternância Padrão × Expresso (flash compacto no válido), lanterna CameraX, linha de leitura animada, fita de recentes, código PTR1 digitado, estados sem permissão/sem câmera/evento encerrado.
- Veredito como carimbo: palavra gigante, ícone, detalhe em linguagem humana, barra de fechamento em 2,5s, som e vibração por resultado respeitando Ajustes.
- Login com teclado numérico próprio, caixas de PIN, escolha Portaria A/B, "Esqueci o PIN" com restauração pelo supervisor; troca de PIN da equipe nos Ajustes e sair da portaria.
- Meus eventos (ativo com ocupação, encerrados), Novo evento em 3 passos (dados, cotas VIP/PISTA/STAFF/MEIA, importação CSV com prévia e erros por linha), fechar/reabrir evento, troca de evento ativo.
- Lista do dia: busca sem acento (nome, e-mail e código), filtros por estado e tipo, carimbos DENTRO/FORA/JÁ USADO/DUPLICADA/CANCELADO, Walk-in (adicionar na porta com entrada imediata).
- Convidado: código PTR1 assinado copiável, check-in manual com motivo, desfazer com motivo + PIN supervisor, histórico de leituras.
- Relatório: ocupação, dentro × fora por tipo, curva de chegada por hora com pico, Portaria A × B, exportar CSV completo e CSV de auditoria (compartilhar), fechar evento com confirmação.
- Linha do tempo/auditoria: entradas por hora com pico, filtros (conflitos `DUPLICATE_LATE`, inválidos, manuais).
- Sync: fila pendente listada, envio manual idempotente, deriva de relógio, erro e regra de conflito.
- Ajustes: tema claro/escuro, som/vibração por veredito, Expresso padrão, fonte grande (agora aplicada), troca de portaria, segurança e sobre.
- Correções: janela do evento demo relativa a hoje (QR demo valida no dia de uso); cotas demo VIP 40/PISTA 160/STAFF 40; nomes demo com acento; sessão restaurada ao reabrir o app logado; banco v2 com tabela de eventos (migração 1→2).
- Showcase kit: README in English and Portuguese, hero/og/preview assets, static landing page in `site/`, community files, `docs/decisions.md`.

## 0.1.0 - 2026-12-05

- Domínio Kotlin puro: codec PTR1 (HMAC-SHA256 truncado 80 bits, Base32 URL-safe), validação, regras de leitura, debounce, resolução de conflito offline e sincronização idempotente.
- Ferramentas de demonstração: gerador de 240 ingressos fictícios, HTML com QRs e servidor de sync opcional (Node).
- App Android: Compose + Material3, tema próprio, Room, DataStore, CameraX + ML Kit (bundled), fluxo de leitura/resultado, lista, detalhe, sync e ajustes.
- Testes JVM de domínio e testes de i18n/contraste do app.
- CI Gradle (GitHub Actions).
