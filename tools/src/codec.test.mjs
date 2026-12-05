import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { base32UrlEncode, base32UrlDecode, encodeToken, decodeToken, sign, verify } from './codec.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const vectorPath = path.resolve(__dirname, '../vector.json');

function fixtureKey() {
  // Fictional fixture key, not a real secret.
  return Buffer.from('demo-key-portaria-2026', 'utf8');
}

test('fixed vector from vector.json matches encoding and signature', () => {
  const vector = JSON.parse(fs.readFileSync(vectorPath, 'utf8'));
  const key = fixtureKey();
  const token = encodeToken(vector.eventId, vector.ticketId, vector.type, key);
  assert.equal(token, vector.token);
  const decoded = decodeToken(token);
  assert.equal(decoded.message, vector.message);
  assert.equal(decoded.signatureBase32, vector.signatureBase32);
  assert.equal(verify(vector.eventId, vector.ticketId, vector.type, key, decoded.signature), true);
});

test('base32url roundtrip', () => {
  const bytes = Buffer.from([0x30, 0x91, 0xca, 0xc9, 0x12, 0xda, 0xb6, 0x58, 0xb6, 0xa4]);
  assert.equal(base32UrlEncode(bytes), 'GCI4VSIS3K3FRNVE');
  assert.deepEqual(base32UrlDecode('GCI4VSIS3K3FRNVE'), bytes);
});

test('tampered ticketId fails verification', () => {
  const key = fixtureKey();
  const token = encodeToken('EVT-DEMO-2026', 'TKT-0001', 'VIP', key);
  const decoded = decodeToken(token);
  assert.equal(verify('EVT-DEMO-2026', 'TKT-9999', 'VIP', key, decoded.signature), false);
});

test('wrong key fails verification', () => {
  const key = fixtureKey();
  const other = Buffer.from('other-fixture-key', 'utf8');
  const token = encodeToken('EVT-DEMO-2026', 'TKT-0001', 'VIP', key);
  const decoded = decodeToken(token);
  assert.equal(verify('EVT-DEMO-2026', 'TKT-0001', 'VIP', other, decoded.signature), false);
});
