import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.resolve(__dirname, '../out');

const port = Number(process.env.PORT || 8787);

// In-memory store: recordId -> record
const store = new Map();

function loadPublicEvent() {
  const p = path.join(outDir, 'demo-event-public.json');
  if (!fs.existsSync(p)) return null;
  return JSON.parse(fs.readFileSync(p, 'utf8'));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', (chunk) => { data += chunk; if (data.length > 2_000_000) reject(new Error('body too large')); });
    req.on('end', () => resolve(data));
    req.on('error', reject);
  });
}

function json(res, status, body) {
  res.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'access-control-allow-origin': '*' });
  res.end(JSON.stringify(body));
}

function isCompetingEntry(r) {
  return (r.type === 'ENTRY' || r.type === 'MANUAL_ENTRY') && r.ticketId;
}

function compareEntry(a, b) {
  if (a.timestamp !== b.timestamp) return a.timestamp < b.timestamp ? -1 : 1;
  if (a.gateId !== b.gateId) return a.gateId < b.gateId ? -1 : 1;
  if (a.id !== b.id) return a.id < b.id ? -1 : 1;
  return 0;
}

function resolveConflicts() {
  const entries = [...store.values()].filter(isCompetingEntry);
  const byTicket = new Map();
  for (const e of entries) {
    const list = byTicket.get(e.ticketId) || [];
    list.push(e);
    byTicket.set(e.ticketId, list);
  }
  const conflicts = [];
  for (const list of byTicket.values()) {
    if (list.length <= 1) continue;
    list.sort(compareEntry);
    const winner = list[0];
    for (let i = 1; i < list.length; i++) {
      const loser = { ...list[i], syncStatus: 'CONFLICT_DUPLICATE_LATE', note: `duplicate_late:winner=${winner.id};winner_gate=${winner.gateId};winner_ts=${winner.timestamp}` };
      store.set(loser.id, loser);
      conflicts.push(loser);
    }
    store.set(winner.id, { ...winner, syncStatus: 'SENT' });
  }
  return conflicts;
}

const server = http.createServer(async (req, res) => {
  try {
    if (req.method === 'GET' && req.url === '/health') {
      return json(res, 200, { ok: true, serverNow: new Date().toISOString() });
    }
    if (req.method === 'GET' && req.url === '/event') {
      const event = loadPublicEvent();
      if (!event) return json(res, 404, { error: 'demo event not generated' });
      return json(res, 200, { ...event, serverNow: new Date().toISOString() });
    }
    if (req.method === 'POST' && req.url === '/sync') {
      const body = JSON.parse(await readBody(req));
      const records = Array.isArray(body.records) ? body.records : [];
      const acceptedIds = [];
      for (const record of records) {
        if (!record || !record.id) continue;
        if (!store.has(record.id)) {
          store.set(record.id, { ...record, syncStatus: 'SENT' });
        }
        acceptedIds.push(record.id);
      }
      const conflicts = resolveConflicts();
      const remoteRecords = [...store.values()];
      return json(res, 200, {
        acceptedIds,
        serverNow: new Date().toISOString(),
        conflicts,
        remoteRecords,
      });
    }
    if (req.method === 'OPTIONS') {
      res.writeHead(204, { 'access-control-allow-origin': '*', 'access-control-allow-methods': 'GET,POST,OPTIONS', 'access-control-allow-headers': 'content-type' });
      return res.end();
    }
    return json(res, 404, { error: 'not found' });
  } catch (err) {
    return json(res, 500, { error: String(err && err.message || err) });
  }
});

server.listen(port, () => {
  console.log(`Portaria demo server on http://localhost:${port}`);
  console.log('Endpoints: GET /health, GET /event, POST /sync');
});
