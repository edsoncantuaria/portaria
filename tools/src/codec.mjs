import { createHmac, createHash } from 'node:crypto';

const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
const DECODE_TABLE = new Map();
for (let i = 0; i < ALPHABET.length; i++) {
  DECODE_TABLE.set(ALPHABET[i], i);
  DECODE_TABLE.set(ALPHABET[i].toLowerCase(), i);
}

export function base32UrlEncode(bytes) {
  if (!bytes || bytes.length === 0) return '';
  let out = '';
  let buffer = 0;
  let bitsLeft = 0;
  for (const b of bytes) {
    buffer = (buffer << 8) | (b & 0xff);
    bitsLeft += 8;
    while (bitsLeft >= 5) {
      bitsLeft -= 5;
      out += ALPHABET[(buffer >> bitsLeft) & 0x1f];
    }
  }
  if (bitsLeft > 0) {
    out += ALPHABET[(buffer << (5 - bitsLeft)) & 0x1f];
  }
  return out;
}

export function base32UrlDecode(encoded) {
  if (!encoded) return Buffer.alloc(0);
  if (encoded.includes('=')) throw new Error('Base32url padding is not accepted');
  const out = [];
  let buffer = 0;
  let bitsLeft = 0;
  for (const c of encoded) {
    const value = DECODE_TABLE.get(c);
    if (value === undefined) throw new Error(`Invalid Base32url character: '${c}'`);
    buffer = (buffer << 5) | value;
    bitsLeft += 5;
    if (bitsLeft >= 8) {
      bitsLeft -= 8;
      out.push((buffer >> bitsLeft) & 0xff);
    }
  }
  if (bitsLeft > 0) {
    const mask = (1 << bitsLeft) - 1;
    if ((buffer & mask) !== 0) throw new Error('Invalid Base32url trailing bits');
  }
  return Buffer.from(out);
}

export function messageFor(eventId, ticketId, type) {
  return `PTR1.${eventId}.${ticketId}.${type}`;
}

export function sign(eventId, ticketId, type, keyBytes) {
  const msg = messageFor(eventId, ticketId, type);
  const full = createHmac('sha256', Buffer.from(keyBytes)).update(msg, 'utf8').digest();
  return full.subarray(0, 10);
}

export function encodeToken(eventId, ticketId, type, keyBytes) {
  const sig = sign(eventId, ticketId, type, keyBytes);
  return `${messageFor(eventId, ticketId, type)}.${base32UrlEncode(sig)}`;
}

export function decodeToken(token) {
  const parts = token.split('.');
  if (parts.length !== 5) throw new Error('Expected 5 dot-separated parts');
  const [prefix, eventId, ticketId, type, sigRaw] = parts;
  if (prefix !== 'PTR1') throw new Error('Invalid prefix');
  if (!eventId || !ticketId || !type) throw new Error('Empty field');
  const signature = base32UrlDecode(sigRaw);
  if (signature.length !== 10) throw new Error('Invalid signature length');
  return { prefix, eventId, ticketId, type, signature, signatureBase32: base32UrlEncode(signature), message: messageFor(eventId, ticketId, type) };
}

export function verify(eventId, ticketId, type, keyBytes, signatureBytes) {
  const expected = sign(eventId, ticketId, type, keyBytes);
  if (expected.length !== signatureBytes.length) return false;
  let diff = 0;
  for (let i = 0; i < expected.length; i++) diff |= expected[i] ^ signatureBytes[i];
  return diff === 0;
}

export function deriveDemoKey(pin) {
  // Demo-only derivation. Not a real secret.
  return createHash('sha256').update(`portaria-demo-salt-v1:${String(pin)}`, 'utf8').digest();
}

