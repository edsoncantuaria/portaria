import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import QRCode from 'qrcode';
import { encodeToken, deriveDemoKey } from './codec.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.resolve(__dirname, '../out');

const FIRST_NAMES = [
  'Ana', 'Bruno', 'Caio', 'Dara', 'Elisa', 'Felipe', 'Gabriela', 'Heitor', 'Isabela', 'Joao',
  'Karina', 'Lucas', 'Marina', 'Nina', 'Otavio', 'Paula', 'Quintino', 'Rafaela', 'Sergio', 'Tais',
  'Ulisses', 'Vitoria', 'Wesley', 'Xenia', 'Yara', 'Zeca', 'Alice', 'Bento', 'Clara', 'Diego',
];
const LAST_NAMES = [
  'Almeida', 'Barros', 'Cardoso', 'Duarte', 'Esteves', 'Ferreira', 'Gomes', 'Henriques', 'Ibrahim', 'Jesus',
  'Klein', 'Lima', 'Macedo', 'Nogueira', 'Oliveira', 'Pereira', 'Queiroz', 'Ribeiro', 'Souza', 'Teixeira',
];
const TYPES = ['VIP', 'PISTA', 'MEIA', 'STAFF'];

function pick(list, index) {
  return list[index % list.length];
}

function makeGuests(count) {
  const guests = [];
  for (let i = 0; i < count; i++) {
    const n = String(i + 1).padStart(4, '0');
    const first = pick(FIRST_NAMES, i);
    const last = pick(LAST_NAMES, Math.floor(i / FIRST_NAMES.length) + i);
    const name = `${first} ${last} ${n}`;
    const email = `convidado${n}@demo.portaria.local`;
    const type = TYPES[i % TYPES.length];
    guests.push({ ticketId: `TKT-${n}`, name, email, type, canceled: false });
  }
  // Mark a few as canceled for demo
  guests[10].canceled = true;
  guests[11].canceled = true;
  return guests;
}

async function main() {
  fs.mkdirSync(outDir, { recursive: true });
  const eventId = 'EVT-DEMO-2026';
  const eventName = 'Gala Night — Barix Demo 2026';
  // Fictional demo key derived from demo PIN; written only to gitignored out/ for local demo.
  const demoPin = '2468';
  const key = deriveDemoKey(demoPin);
  const keyBase64 = key.toString('base64');
  const guests = makeGuests(240);

  const tickets = [];
  for (const guest of guests) {
    const token = encodeToken(eventId, guest.ticketId, guest.type, key);
    const qrDataUrl = await QRCode.toDataURL(token, { margin: 1, width: 220, errorCorrectionLevel: 'M' });
    tickets.push({ ...guest, token, qrDataUrl });
  }

  const event = {
    note: 'Fictional demo data. Do not use for real events.',
    eventId,
    name: eventName,
    windowStart: '2026-12-01T18:00:00Z',
    windowEnd: '2026-12-02T05:00:00Z',
    gateIds: ['GATE-A', 'GATE-B'],
    demoPin: '2468',
    demoSupervisorPin: '1357',
    // Key is stored here only for local demo; file is gitignored.
    eventKeyBase64: keyBase64,
    guests,
  };

  fs.writeFileSync(path.join(outDir, 'demo-event.json'), JSON.stringify(event, null, 2) + '\n', 'utf8');

  const html = buildHtml(eventName, eventId, tickets);
  fs.writeFileSync(path.join(outDir, 'tickets.html'), html, 'utf8');

  // Also write a no-key manifest for reference
  const manifest = {
    note: 'Fictional demo manifest without key.',
    eventId,
    name: eventName,
    windowStart: event.windowStart,
    windowEnd: event.windowEnd,
    gateIds: event.gateIds,
    guests: guests.map(({ ticketId, name, email, type, canceled }) => ({ ticketId, name, email, type, canceled })),
  };
  fs.writeFileSync(path.join(outDir, 'demo-event-public.json'), JSON.stringify(manifest, null, 2) + '\n', 'utf8');

  console.log(`Generated ${tickets.length} tickets`);
  console.log(`Event: ${eventName} (${eventId})`);
  console.log(`Output: ${outDir}`);
  console.log(`Files: demo-event.json (gitignored, contains demo key), demo-event-public.json, tickets.html`);
  console.log(`Demo PIN: ${event.demoPin}`);
  console.log(`Supervisor PIN: ${event.demoSupervisorPin}`);
}

function escapeHtml(s) {
  return String(s)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function buildHtml(eventName, eventId, tickets) {
  const cards = tickets.map((t) => `
    <article class="ticket ${t.canceled ? 'canceled' : ''}">
      <div class="meta">
        <div class="event">${escapeHtml(eventName)}</div>
        <div class="name">${escapeHtml(t.name)}</div>
        <div class="type">${escapeHtml(t.type)}</div>
        <div class="id">${escapeHtml(t.ticketId)}</div>
        ${t.canceled ? '<div class="canceled-label">CANCELADO</div>' : ''}
      </div>
      <img class="qr" src="${t.qrDataUrl}" alt="QR ${escapeHtml(t.ticketId)}" width="220" height="220" />
      <div class="token">${escapeHtml(t.token)}</div>
    </article>`).join('\n');

  return `<!doctype html>
<html lang="pt-BR">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Ingressos Demo - ${escapeHtml(eventName)}</title>
  <style>
    body { font-family: Arial, sans-serif; margin: 16px; color: #111; background: #fff; }
    h1 { margin: 0 0 4px 0; font-size: 24px; }
    p { margin: 0 0 16px 0; color: #444; }
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 12px; }
    .ticket { border: 2px solid #111; padding: 12px; display: grid; grid-template-columns: 1fr 220px; gap: 8px; break-inside: avoid; }
    .ticket.canceled { border-color: #b42318; opacity: 0.75; }
    .event { font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #555; }
    .name { font-size: 18px; font-weight: 700; margin: 8px 0; }
    .type { display: inline-block; border: 1px solid #111; padding: 2px 8px; font-size: 12px; font-weight: 700; }
    .id { margin-top: 8px; font-family: monospace; font-size: 12px; color: #333; }
    .canceled-label { margin-top: 8px; color: #b42318; font-weight: 700; }
    .qr { display: block; }
    .token { grid-column: 1 / -1; font-family: monospace; font-size: 10px; word-break: break-all; color: #555; }
    @media print { body { margin: 8mm; } .ticket { page-break-inside: avoid; } }
  </style>
</head>
<body>
  <h1>${escapeHtml(eventName)}</h1>
  <p>${escapeHtml(eventId)} · 240 ingressos fictícios · dados de demonstração</p>
  <div class="grid">
${cards}
  </div>
</body>
</html>`;
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
