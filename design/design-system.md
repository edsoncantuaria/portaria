# Portaria — Direção "Catraca"

Conceito: a catraca da entrada. Industrial, noturno, legível a 1 metro
com o celular na mão e a fila andando.

## Paleta

| Papel | Escuro (padrão) | Claro (opcional) |
| --- | --- | --- |
| Fundo | `#121216` grafite-noite | `#F5F2EA` papel |
| Superfície | `#1B1B21` | `#FFFFFF` |
| Hairline | `#2E2E38` | `#D8D2C4` |
| Texto | `#F5F2EA` osso | `#121216` tinta |
| Secundário | `#A7A7B3` | `#4A4A55` |
| **Ação (única)** | **`#FFC800` amarelo-sinal** | `#E0A800` |
| Válido (só veredito) | `#2BD96B` | `#117A37` |
| Já usado (só veredito) | `#FFB020` | `#8F5B00` |
| Inválido (só veredito) | `#FF5252` | `#C42020` |

Regras: amarelo é a única cor de ação (botão primário, foco, seleção,
barra de ocupação, pico da curva). Verde/âmbar/vermelho aparecem só
como veredito. Faixa zebrada 45° amarelo/preto é reservada
exclusivamente ao estado offline.

## Tipografia (embutida, 100% offline)

- **Saira** 400/600/700 — nomes, corpo e controles.
- **Saira Condensed** 700 — palavra do veredito, odômetro, títulos.
- **Spline Sans Mono** 400/600 — códigos `PTR1`, horários, rótulos.

## Forma e movimento

- Cantos retos (0px), bordas estruturais de 1–2px, sem sombra suave,
  sem gradiente, sem pílula.
- Contador odômetro com pulso curto ao registrar entrada.
- Veredito como carimbo: `scale 1,06 → 1` em 180ms, barra amarela de
  fechamento automático em 2,5s (válido); toque ou "Próximo da fila"
  fecha na hora. Modo Expresso: válido vira flash compacto no topo.
- Linha de leitura amarela varrendo o retículo; fita de recentes
  abaixo do viewfinder.
- Respeita redução de movimento do sistema (escala de animação zero).
- Veredito nunca é comunicado só por cor: palavra gigante + ícone +
  som e vibração distintos por resultado.

## Navegação

Tab bar inferior: **Escanear · Lista · Relatório · Ajustes**. Topo com
evento atual, portaria e selo de sync (`ONLINE · N PEND.` / zebra
quando offline). Menu ≡ abre **Meus eventos** (ativo, encerrados,
novo evento em 3 passos). Histórico/auditoria a partir do Relatório
e da fita de recentes; Sync pelo selo do topo.
