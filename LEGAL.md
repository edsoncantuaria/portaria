# Legal

## Privacidade

O Portaria é um aplicativo de demonstração. Nesta versão:

- Não coleta nem envia dados pessoais para servidores externos.
- Os dados de convidados e leituras ficam armazenados localmente no aparelho (Room/DataStore).
- A sincronização demonstrada usa uma fonte remota simulada no próprio app; o servidor opcional em `tools/` é local e de demonstração.
- A câmera é usada apenas para leitura de QR de ingresso. Nenhuma imagem é armazenada ou transmitida.
- O app não usa analytics, anúncios, rastreamento ou identificadores de publicidade.

## Permissões

- `CAMERA`: leitura de QR.
- `VIBRATE`: feedback de resultado.
- `INTERNET` / `ACCESS_NETWORK_STATE`: reservadas para sincronização de demonstração.

## Dados de demonstração

Os ingressos e convidados gerados por `tools/` são fictícios. Não use dados reais neste MVP sem revisão de segurança, privacidade e base legal.
