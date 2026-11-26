#!/usr/bin/env node
'use strict';

/**
 * Local mock of the wardStock backend REST API (zero dependencies).
 *
 *   node tools/mock-api/server.js [--port 5623] [--host 0.0.0.0]
 *
 * Everything lives in memory and resets on restart (or POST /__mock/reset).
 * Contract source: app/src/main/java/com/thanes/wardstock/remote/api/services/ApiServices.kt
 * and data/models/*.kt (Gson, no @SerializedName, so field names are exact).
 */

const http = require('node:http');
const { URL } = require('node:url');
const crypto = require('node:crypto');
const zlib = require('node:zlib');

// ---------------------------------------------------------------------------
// CLI
// ---------------------------------------------------------------------------
function argValue(name, fallback) {
  const argv = process.argv.slice(2);
  for (let i = 0; i < argv.length; i++) {
    if (argv[i] === `--${name}` && argv[i + 1] !== undefined) return argv[i + 1];
    if (argv[i].startsWith(`--${name}=`)) return argv[i].slice(name.length + 3);
  }
  return fallback;
}
const PORT = Number(argValue('port', process.env.PORT || 5623));
const HOST = argValue('host', '0.0.0.0');

// ---------------------------------------------------------------------------
// Small utilities
// ---------------------------------------------------------------------------
const uid = () => crypto.randomUUID();
const nowIso = () => new Date().toISOString();
const DAY = 24 * 3600 * 1000;

function isoDayFromNow(days) {
  const d = new Date(Date.now() + days * DAY);
  return `${d.toISOString().slice(0, 10)}T00:00:00.000Z`;
}
/** dd-MM-yyyy, the format the app sends and parses for drugLot. */
function ddMMyyyy(days) {
  const d = new Date(Date.now() + days * DAY);
  const p = (n) => String(n).padStart(2, '0');
  return `${p(d.getUTCDate())}-${p(d.getUTCMonth() + 1)}-${d.getUTCFullYear()}`;
}
/** Accepts dd-MM-yyyy (app) or any Date-parsable string; returns ISO string with Z or null. */
function toIsoDate(input) {
  if (typeof input !== 'string' || !input.trim()) return null;
  const m = /^(\d{2})-(\d{2})-(\d{4})$/.exec(input.trim());
  if (m) return `${m[3]}-${m[2]}-${m[1]}T00:00:00.000Z`;
  const t = Date.parse(input);
  return Number.isNaN(t) ? null : new Date(t).toISOString();
}
const toBool = (v, fallback = true) => {
  if (typeof v === 'boolean') return v;
  if (typeof v === 'string') return v.toLowerCase() === 'true';
  return fallback;
};
const toInt = (v) => {
  const n = typeof v === 'number' ? v : Number(String(v ?? '').trim());
  return Number.isInteger(n) ? n : null;
};

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}
const bad = (m) => new HttpError(400, m);
const notFound = (m) => new HttpError(404, m);
const conflict = (m) => new HttpError(409, m);

// ---------------------------------------------------------------------------
// PNG generation (placeholder images, no dependencies)
// ---------------------------------------------------------------------------
const CRC_TABLE = (() => {
  const t = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c >>> 0;
  }
  return t;
})();
function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function pngChunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type, 'ascii'), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function makePng(w, h, pixel) {
  const raw = Buffer.alloc((w * 3 + 1) * h);
  let o = 0;
  for (let y = 0; y < h; y++) {
    raw[o++] = 0;
    for (let x = 0; x < w; x++) {
      const [r, g, b] = pixel(x, y);
      raw[o++] = r;
      raw[o++] = g;
      raw[o++] = b;
    }
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; // bit depth
  ihdr[9] = 2; // RGB
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    pngChunk('IHDR', ihdr),
    pngChunk('IDAT', zlib.deflateSync(raw)),
    pngChunk('IEND', Buffer.alloc(0)),
  ]);
}
const hex = (s) => [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16));
const lighten = ([r, g, b], f) => [r, g, b].map((c) => Math.round(c + (255 - c) * f));

/** Diagonal two-tone capsule on a coloured square. */
function drugPng(color) {
  const bg = lighten(hex(color), 0.78);
  const body = hex(color);
  const cos = Math.SQRT1_2;
  return makePng(128, 128, (x, y) => {
    const dx = x - 64, dy = y - 64;
    const u = dx * cos + dy * cos;
    const v = -dx * cos + dy * cos;
    const cu = Math.max(-26, Math.min(26, u));
    const d = Math.hypot(u - cu, v);
    if (d > 22) return bg;
    return u < 0 ? [255, 255, 255] : body;
  });
}
/** Round head and shoulders avatar. */
function avatarPng(color) {
  const bg = hex(color);
  return makePng(128, 128, (x, y) => {
    if (Math.hypot(x - 64, y - 46) <= 22) return [255, 255, 255];
    const ex = (x - 64) / 46, ey = (y - 124) / 40;
    if (ex * ex + ey * ey <= 1) return [255, 255, 255];
    return bg;
  });
}

// ---------------------------------------------------------------------------
// Image store (served from /uploads/...)
// ---------------------------------------------------------------------------
const images = new Map(); // url path -> { type, data }
const MIME_EXT = { 'image/png': 'png', 'image/jpeg': 'jpg', 'image/jpg': 'jpg', 'image/webp': 'webp', 'image/gif': 'gif' };
const EXT_MIME = { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', webp: 'image/webp', gif: 'image/gif' };

function putImage(folder, name, type, data) {
  const p = `/uploads/${folder}/${name}`;
  images.set(p, { type, data });
  return p;
}
function storeUpload(folder, file) {
  const ext = MIME_EXT[file.contentType] || (file.filename.split('.').pop() || 'jpg').toLowerCase();
  const type = EXT_MIME[ext] || file.contentType || 'application/octet-stream';
  return putImage(folder, `${Date.now()}-${crypto.randomBytes(3).toString('hex')}.${ext}`, type, file.data);
}

// ---------------------------------------------------------------------------
// Multipart parser
// ---------------------------------------------------------------------------
function parseMultipart(buf, contentType) {
  const m = /boundary=(?:"([^"]+)"|([^;]+))/i.exec(contentType || '');
  if (!m) throw bad('Invalid multipart request');
  const delim = Buffer.from(`--${m[1] || m[2]}`);
  const fields = {};
  const files = {};
  let pos = buf.indexOf(delim);
  while (pos !== -1) {
    const start = pos + delim.length;
    if (buf.slice(start, start + 2).toString() === '--') break;
    const next = buf.indexOf(delim, start);
    if (next === -1) break;
    let part = buf.slice(start + 2, next - 2); // strip leading CRLF and trailing CRLF
    const headEnd = part.indexOf('\r\n\r\n');
    if (headEnd !== -1) {
      const head = part.slice(0, headEnd).toString('utf8');
      const data = part.slice(headEnd + 4);
      const name = /name="([^"]*)"/i.exec(head)?.[1];
      const filename = /filename="([^"]*)"/i.exec(head)?.[1];
      const ct = /content-type:\s*([^\r\n;]+)/i.exec(head)?.[1]?.trim().toLowerCase();
      if (name) {
        const isFile = filename !== undefined && (!ct || ct.startsWith('image/') || ct === 'application/octet-stream');
        if (isFile) files[name] = { filename, contentType: ct || 'application/octet-stream', data };
        else fields[name] = data.toString('utf8'); // plain/json parts, even if the client attached a filename
      }
    }
    pos = next;
  }
  return { fields, files };
}

// ---------------------------------------------------------------------------
// Seed data
// ---------------------------------------------------------------------------
const ROLES = ['SUPER', 'SERVICE', 'PHARMACIST', 'PHARMACIST_ASSISTANCE', 'HEAD_NURSE', 'NURSE'];
/** Roles that may approve priority 2/3 drugs for a NURSE (auth/verify-drug). */
const OVERRIDE_ROLES = ['SUPER', 'SERVICE', 'PHARMACIST', 'PHARMACIST_ASSISTANCE', 'HEAD_NURSE'];

function fakeFeature(seed) {
  const parts = [];
  for (let i = 0; i < 105; i++) parts.push(crypto.createHash('sha256').update(`${seed}:${i}`).digest());
  return Buffer.concat(parts).subarray(0, 3352).toString('base64'); // 3352 bytes, as FingerVien expects
}

const USER_SEEDS = [
  { id: 'user-super', username: 'super', display: 'สมชาย ผู้ดูแลระบบ', role: 'SUPER', color: '#1f6feb' },
  { id: 'user-admin', username: 'admin', display: 'วิภา เซอร์วิส', role: 'SERVICE', color: '#6f42c1' },
  { id: 'user-pharm', username: 'pharmacist', display: 'ภก.ธนวัฒน์ ใจดี', role: 'PHARMACIST', color: '#2da44e' },
  { id: 'user-pharmasst', username: 'pharmasst', display: 'จนท.เภสัช สุกัญญา', role: 'PHARMACIST_ASSISTANCE', color: '#0a8f8f' },
  { id: 'user-headnurse', username: 'headnurse', display: 'พว.สุดา ศรีสุข', role: 'HEAD_NURSE', color: '#d4a017' },
  { id: 'user-nurse', username: 'nurse', display: 'พว.มาลี รักษ์ดี', role: 'NURSE', color: '#e5534b' },
];

// code, name, unit, weight(mg-ish, int), priority, lot offset days (past), expire offset days, status, color
const DRUG_SEEDS = [
  ['d01', 'PARA500', 'Paracetamol 500 mg (พาราเซตามอล)', 'เม็ด', 500, 1, -120, 540, true, '#e5534b'],
  ['d02', 'AMOX500', 'Amoxicillin 500 mg (อะม็อกซีซิลลิน)', 'แคปซูล', 500, 1, -300, 12, true, '#d4a017'], // near expiry
  ['d03', 'MORP10', 'Morphine Sulfate 10 mg/mL (มอร์ฟีน)', 'แอมป์', 10, 3, -90, 400, true, '#6f42c1'],
  ['d04', 'TRAM50', 'Tramadol 50 mg (ทรามาดอล)', 'แคปซูล', 50, 2, -150, 365, true, '#bf3989'],
  ['d05', 'OMEP20', 'Omeprazole 20 mg (โอเมพราโซล)', 'แคปซูล', 20, 1, -200, 45, true, '#1f6feb'], // expiring in 45 days
  ['d06', 'METF500', 'Metformin 500 mg (เมทฟอร์มิน)', 'เม็ด', 500, 1, -100, 600, true, '#2da44e'],
  ['d07', 'AMLO5', 'Amlodipine 5 mg (แอมโลดิพีน)', 'เม็ด', 5, 1, -80, 720, true, '#0a8f8f'],
  ['d08', 'SIMV20', 'Simvastatin 20 mg (ซิมวาสแตติน)', 'เม็ด', 20, 1, -60, 800, true, '#8250df'],
  ['d09', 'WARF3', 'Warfarin 3 mg (วาร์ฟาริน)', 'เม็ด', 3, 2, -70, 500, true, '#cf222e'],
  ['d10', 'DIAZ5', 'Diazepam 5 mg (ไดอะซีแพม)', 'เม็ด', 5, 3, -50, 450, true, '#953800'],
  ['d11', 'CEFT1G', 'Ceftriaxone 1 g (เซฟไตรอะโซน)', 'ขวด', 1000, 1, -100, 28, true, '#0969da'], // near expiry
  ['d12', 'KCL20', 'Potassium Chloride 20 mEq/10 mL (โพแทสเซียมคลอไรด์)', 'แอมป์', 20, 2, -40, 300, true, '#9a6700'],
  ['d13', 'ASA81', 'Aspirin 81 mg (แอสไพริน)', 'เม็ด', 81, 1, -700, -15, true, '#57606a'], // EXPIRED
  ['d14', 'CETI10', 'Cetirizine 10 mg (เซทิริซีน)', 'เม็ด', 10, 1, -90, 650, true, '#1a7f37'],
  ['d15', 'DOMP10', 'Domperidone 10 mg (ดอมเพอริโดน)', 'เม็ด', 10, 1, -200, 250, false, '#818b98'], // inactive, not grouped
];

// Slot layout: drug id -> list of [position, qty]; every slot has min/max below.
const SLOT_PLAN = {
  d01: [[1, 12], [2, 15], [3, 9], [31, 14], [32, 8]], // normal
  d02: [[4, 3], [5, 2]], // below min
  d03: [[6, 0], [7, 4]], // one empty, narcotic
  d04: [[8, 6], [9, 8], [33, 5]],
  d05: [[10, 20], [11, 14], [12, 16], [34, 10]], // above max (15)
  d06: [[13, 10], [14, 11], [35, 7]],
  d07: [[15, 7], [36, 12]],
  d08: [[16, 1], [17, 12]], // one below min
  d09: [[18, 5]],
  d10: [[19, 2]], // exactly at min
  d11: [[20, 8], [21, 0]], // one empty
  d12: [[22, 6]],
  d13: [[23, 14], [24, 18], [37, 9]], // expired drug; 24 above max
  d14: [[25, 9], [26, 10], [38, 6]],
};
const NARCOTIC_RANGE = { 3: [2, 10], 2: [3, 10], 1: [5, 15] }; // by drug priority

function seedDb() {
  const t = nowIso();
  const db = {
    users: [],
    drugs: [],
    machines: [],
    inventories: [],
    groups: [],
    orders: new Map(),
    currentOrderId: null,
  };

  images.clear();
  for (const u of USER_SEEDS) {
    const picture = putImage('users', `${u.username}.png`, 'image/png', avatarPng(u.color));
    db.users.push({
      id: u.id,
      username: u.username,
      password: '1234',
      display: u.display,
      picture,
      role: u.role,
      status: true,
      comment: null,
      createdAt: t,
      updatedAt: t,
      biometrics: [],
    });
  }
  const nurse = db.users.find((u) => u.username === 'nurse');
  ['นิ้วชี้ขวา', 'นิ้วโป้งขวา'].forEach((description, i) => {
    nurse.biometrics.push({
      id: `bio-nurse-${i + 1}`,
      userId: nurse.id,
      type: 'FINGERPRINT',
      description,
      createdAt: t,
      featureData: fakeFeature(`nurse-${i + 1}`),
    });
  });

  for (const [id, code, name, unit, weight, priority, lotOff, expOff, status, color] of DRUG_SEEDS) {
    const picture = putImage('drugs', `${code.toLowerCase()}.png`, 'image/png', drugPng(color));
    db.drugs.push({
      id, drugCode: code, drugName: name, unit, drugLot: ddMMyyyy(lotOff), drugExpire: isoDayFromNow(expOff),
      drugPriority: priority, weight, status, picture,
      comment: status ? null : 'ยกเลิกการใช้งานชั่วคราว', createdAt: t, updatedAt: t,
    });
  }

  db.machines.push(
    { id: 'machine-1', machineName: 'ตู้จ่ายยา 1', location: 'หอผู้ป่วยอายุรกรรมชาย', capacity: 30, status: true, comment: 'ตู้หลัก', createdAt: t, updatedAt: t },
    { id: 'machine-2', machineName: 'ตู้จ่ายยา 2', location: 'หอผู้ป่วยอายุรกรรมหญิง', capacity: 30, status: true, comment: null, createdAt: t, updatedAt: t },
  );

  const slotDrug = new Map(); // position -> { drugId, qty }
  for (const [drugId, slots] of Object.entries(SLOT_PLAN)) for (const [pos, qty] of slots) slotDrug.set(pos, { drugId, qty });
  const drugById = new Map(db.drugs.map((d) => [d.id, d]));
  for (let pos = 1; pos <= 60; pos++) {
    const s = slotDrug.get(pos);
    const [min, max] = s ? NARCOTIC_RANGE[drugById.get(s.drugId).drugPriority] : [5, 15];
    db.inventories.push({
      id: `inv-${String(pos).padStart(2, '0')}`,
      position: pos,
      qty: s ? s.qty : 0,
      min,
      max,
      status: pos !== 60, // last slot is disabled
      machineId: pos <= 30 ? 'machine-1' : 'machine-2',
      comment: pos === 60 ? 'ช่องชำรุด' : null,
      createdAt: t,
      updatedAt: t,
    });
  }

  let g = 1;
  for (const [drugId, slots] of Object.entries(SLOT_PLAN)) {
    const invs = slots.map(([pos]) => db.inventories[pos - 1]);
    db.groups.push({
      id: `group-${String(g++).padStart(2, '0')}`,
      drugId,
      groupMin: invs.reduce((a, i) => a + i.min, 0),
      groupMax: invs.reduce((a, i) => a + i.max, 0),
      inventoryIds: invs.map((i) => i.id),
    });
  }

  seedOrders(db, false);
  return db;
}

function seedOrders(db, fresh) {
  const t = nowIso();
  db.orders.clear();
  const slotFor = (drugId) => {
    const g = db.groups.find((x) => x.drugId === drugId);
    const invs = g ? g.inventoryIds.map((id) => db.inventories.find((i) => i.id === id)) : [];
    return invs.find((i) => i.qty > 0) || invs[0] || db.inventories[0];
  };
  const mkItem = (presId, n, drugId, qty, status) => {
    const d = db.drugs.find((x) => x.id === drugId);
    const inv = slotFor(drugId);
    return {
      id: `ord${presId}-item${n}`, prescriptionId: presId, drugId, drugName: d.drugName, qty, unit: d.unit,
      drugLot: d.drugLot, drugExpire: d.drugExpire, drugPriority: d.drugPriority, position: inv.position,
      machineId: inv.machineId, status: fresh ? 'waiting' : status, comment: null, createdAt: t, updatedAt: t,
    };
  };
  db.orders.set('1', {
    id: '1', hn: '6612345', patientName: 'นางสมศรี รักสุขภาพ', wardCode: 'W101', wardDesc: 'อายุรกรรมหญิง 1',
    priorityCode: 'R', priorityDesc: 'ปกติ', status: 'pending', comment: null, createdAt: t, updatedAt: t,
    order: [
      mkItem('1', 1, 'd01', 2, 'receive'),
      mkItem('1', 2, 'd04', 1, 'pending'),
      mkItem('1', 3, 'd03', 1, 'waiting'),
      mkItem('1', 4, 'd05', 1, 'error'),
    ],
  });
  db.orders.set('2', {
    id: '2', hn: '6698765', patientName: 'นายประสิทธิ์ มั่นคง', wardCode: 'W205', wardDesc: 'ศัลยกรรมชาย',
    priorityCode: 'U', priorityDesc: 'ด่วน', status: 'pending', comment: 'ผู้ป่วยแพ้ยา Penicillin', createdAt: t, updatedAt: t,
    order: [mkItem('2', 1, 'd06', 2, 'waiting'), mkItem('2', 2, 'd14', 1, 'waiting')],
  });
  db.currentOrderId = '1';
}

let db = seedDb();

// ---------------------------------------------------------------------------
// Auth (HS256 JWT with fixed secret so tokens survive server restarts)
// ---------------------------------------------------------------------------
const JWT_SECRET = 'wardstock-mock-secret';
const b64u = (b) => Buffer.from(b).toString('base64url');
function signToken(user) {
  const head = b64u(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const body = b64u(JSON.stringify({ sub: user.id, role: user.role, iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3650 * 86400 }));
  const sig = crypto.createHmac('sha256', JWT_SECRET).update(`${head}.${body}`).digest('base64url');
  return `${head}.${body}.${sig}`;
}
function verifyToken(token) {
  const parts = String(token || '').split('.');
  if (parts.length !== 3) return null;
  const expected = crypto.createHmac('sha256', JWT_SECRET).update(`${parts[0]}.${parts[1]}`).digest('base64url');
  if (expected.length !== parts[2].length || !crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(parts[2]))) return null;
  try {
    const payload = JSON.parse(Buffer.from(parts[1], 'base64url').toString());
    if (payload.exp && payload.exp < Date.now() / 1000) return null;
    return db.users.find((u) => u.id === payload.sub) || null;
  } catch {
    return null;
  }
}

// ---------------------------------------------------------------------------
// Presenters (shape must match the Kotlin data classes exactly)
// ---------------------------------------------------------------------------
const pubFingerprint = (b) => ({ id: b.id, userId: b.userId, type: b.type, description: b.description, createdAt: b.createdAt });
const pubUser = (u) => ({
  id: u.id, username: u.username, display: u.display, picture: u.picture, role: u.role, status: u.status,
  comment: u.comment, createdAt: u.createdAt, updatedAt: u.updatedAt, biometrics: u.biometrics.map(pubFingerprint),
});
const pubLogin = (u) => ({ id: u.id, username: u.username, display: u.display, picture: u.picture, status: u.status, role: u.role, token: signToken(u) });
const pubDrug = (d) => ({ ...d });
const pubInventory = (i) => ({ ...i });
const pubMachine = (m) => ({ ...m });

const groupOfInventory = (invId) => db.groups.find((g) => g.inventoryIds.includes(invId));
const drugOf = (id) => db.drugs.find((d) => d.id === id);
const invOf = (id) => db.inventories.find((i) => i.id === id);

function pubGroup(g) {
  const d = drugOf(g.drugId);
  const list = g.inventoryIds.map(invOf).filter(Boolean).sort((a, b) => a.position - b.position);
  return {
    groupid: g.id, drugid: g.drugId, drugname: d ? d.drugName : '', drugimage: d ? d.picture : '',
    drugpriority: d ? d.drugPriority : 1, drugunit: d ? d.unit : '', groupmin: g.groupMin, groupmax: g.groupMax,
    inventoryList: list.map((i) => ({ inventoryId: i.id, inventoryPosition: i.position, inventoryQty: i.qty })),
  };
}
function pubRefill(i) {
  const g = groupOfInventory(i.id);
  const d = g ? drugOf(g.drugId) : null;
  return {
    inventoryId: i.id, inventoryPosition: i.position, inventoryQty: i.qty, inventoryMin: i.min, inventoryMAX: i.max,
    inventoryStatus: i.status, drugId: d ? d.id : null, drugName: d ? d.drugName : null, drugUnit: d ? d.unit : null,
    drugImage: d ? d.picture : null, drugPriority: d ? d.drugPriority : null, drugExpire: d ? d.drugExpire : '',
  };
}
function pubMinMax(i, d) {
  return {
    inventoryId: i.id, inventoryPosition: i.position, inventoryQty: i.qty, inventoryMin: i.min, inventoryMAX: i.max,
    inventoryStatus: i.status, drugId: d.id, drugName: d.drugName, drugUnit: d.unit, drugImage: d.picture, drugPriority: d.drugPriority,
  };
}
const pubOrder = (o) => JSON.parse(JSON.stringify({ ...o }));

// ---------------------------------------------------------------------------
// Handlers
// ---------------------------------------------------------------------------
const ok = (data, message = 'Success', status = 200) => ({ status, message, data });

function requireFields(body, names) {
  for (const n of names) if (body[n] === undefined || body[n] === null || body[n] === '') throw bad(`${n} is required`);
}
const findOr404 = (list, id, what) => {
  const x = list.find((e) => e.id === id);
  if (!x) throw notFound(`${what} not found`);
  return x;
};
const touch = (o) => { o.updatedAt = nowIso(); return o; };

function drugFromFields(f, existing) {
  const required = existing ? [] : ['drugCode', 'drugName', 'unit', 'drugLot', 'drugExpire', 'drugPriority'];
  requireFields(f, required);
  const out = {};
  if (f.drugCode !== undefined) out.drugCode = f.drugCode;
  if (f.drugName !== undefined) out.drugName = f.drugName;
  if (f.unit !== undefined) out.unit = f.unit;
  if (f.weight !== undefined) {
    const w = toInt(f.weight);
    if (w === null) throw bad('weight must be an integer');
    out.weight = w;
  }
  if (f.drugLot !== undefined) out.drugLot = f.drugLot;
  if (f.drugExpire !== undefined) {
    const iso = toIsoDate(f.drugExpire);
    if (!iso) throw bad('drugExpire is invalid (expected dd-MM-yyyy)');
    out.drugExpire = iso;
  }
  if (f.drugPriority !== undefined) {
    const p = toInt(f.drugPriority);
    if (![1, 2, 3].includes(p)) throw bad('drugPriority must be 1, 2 or 3');
    out.drugPriority = p;
  }
  const st = f.drugStatus !== undefined ? f.drugStatus : f.status; // POST sends drugStatus, PATCH sends status
  if (st !== undefined) out.status = toBool(st);
  if (f.comment !== undefined) out.comment = f.comment === '' ? null : f.comment;
  return out;
}

function setGroupFromBody(group, body) {
  requireFields(body, ['drugId', 'groupMin', 'groupMax']);
  if (!drugOf(body.drugId)) throw notFound('Drug not found');
  if (!Array.isArray(body.inventories) || body.inventories.length === 0) throw bad('inventories is required');
  if (db.groups.some((g) => g !== group && g.drugId === body.drugId)) throw conflict('Drug already has a group');
  const ids = [];
  for (const item of body.inventories) {
    const inv = invOf(item && item.inventoryId);
    if (!inv) throw notFound('Inventory not found');
    const owner = groupOfInventory(inv.id);
    if (owner && owner !== group) throw conflict(`Position ${inv.position} is already used by another group`);
    if (!ids.includes(inv.id)) ids.push(inv.id);
  }
  const min = toInt(body.groupMin), max = toInt(body.groupMax);
  if (min === null || max === null || min < 0 || max < min) throw bad('groupMin/groupMax are invalid');
  group.drugId = body.drugId;
  group.groupMin = min;
  group.groupMax = max;
  group.inventoryIds = ids;
}

function orderAndItem(orderId, prescriptionId) {
  const order = db.orders.get(prescriptionId);
  if (!order) throw notFound('Prescription not found');
  const item = order.order.find((i) => i.id === orderId);
  if (!item) throw notFound('Order not found');
  return { order, item };
}
function setItemStatus(orderId, prescriptionId, status) {
  const { order, item } = orderAndItem(orderId, prescriptionId);
  item.status = status;
  item.updatedAt = order.updatedAt = nowIso();
  return ok(`Order status updated to ${status}`, `Order status updated to ${status}`);
}

const routes = [];
function route(method, pattern, auth, handler) {
  const keys = [];
  const re = new RegExp('^' + pattern.replace(/:([A-Za-z]+)/g, (_, k) => { keys.push(k); return '([^/]+)'; }) + '/?$');
  routes.push({ method, pattern, re, keys, auth, handler });
}

// --- auth ---
route('POST', '/auth/login', false, ({ body }) => {
  requireFields(body, ['username', 'password']);
  const u = db.users.find((x) => x.username === body.username && x.password === body.password);
  if (!u) throw new HttpError(401, 'Invalid username or password');
  if (!u.status) throw new HttpError(403, 'User is inactive');
  return ok(pubLogin(u), 'Login successful');
});
route('POST', '/auth/login/vein', false, ({ body }) => {
  requireFields(body, ['bid']);
  let u = null;
  for (const x of db.users) if (x.biometrics.some((b) => b.id === body.bid)) u = x;
  if (!u) throw new HttpError(401, 'Fingerprint not recognized');
  if (!u.status) throw new HttpError(403, 'User is inactive');
  return ok(pubLogin(u), 'Login successful');
});
route('POST', '/auth/verify-drug', false, ({ body }) => {
  requireFields(body, ['username', 'password']);
  const u = db.users.find((x) => x.username === body.username && x.password === body.password);
  if (!u) throw new HttpError(401, 'Invalid username or password');
  if (!OVERRIDE_ROLES.includes(u.role)) throw new HttpError(403, 'This user cannot approve the dispense');
  return ok('OVERRIDDEN', 'Override successful');
});

// --- dispense ---
route('GET', '/dispense/prescription/order/clear', true, () => {
  db.currentOrderId = null;
  return ok('Prescription cleared', 'Prescription cleared');
});
route('GET', '/dispense/prescription/order', true, () => {
  const order = db.currentOrderId && db.orders.get(db.currentOrderId);
  if (!order) throw notFound('Prescription not found');
  return ok(pubOrder(order), 'Success');
});
route('GET', '/dispense/order/status/pending/:orderId/:prescriptionId', true, ({ params }) => setItemStatus(params.orderId, params.prescriptionId, 'pending'));
route('GET', '/dispense/order/status/receive/:orderId/:prescriptionId', true, ({ params }) => setItemStatus(params.orderId, params.prescriptionId, 'receive'));
route('GET', '/dispense/order/status/error/:orderId/:prescriptionId', true, ({ params }) => setItemStatus(params.orderId, params.prescriptionId, 'error'));
// The app passes (scanned barcode, prescription id) here, so orderId may be an item id or any barcode.
route('GET', '/dispense/order/status/complete/:orderId/:prescriptionId', true, ({ params }) => {
  const order = db.orders.get(params.prescriptionId);
  if (!order) throw notFound('Prescription not found');
  const byId = order.order.find((i) => i.id === params.orderId);
  const targets = byId ? [byId] : order.order.filter((i) => i.status === 'receive');
  if (targets.length === 0) throw bad('No dispensed item to complete');
  const t = nowIso();
  targets.forEach((i) => { i.status = 'complete'; i.updatedAt = t; });
  order.updatedAt = t;
  if (order.order.every((i) => i.status === 'complete')) order.status = 'complete';
  return ok('Order status updated to complete', 'Order status updated to complete');
});
route('GET', '/dispense/:prescriptionId', true, ({ params }) => {
  const order = db.orders.get(params.prescriptionId);
  if (!order) throw notFound('Prescription not found');
  db.currentOrderId = order.id;
  return ok(pubOrder(order), 'Success');
});

// --- refill / stock ---
route('GET', '/group-inventory/stock', true, () => ok([...db.inventories].sort((a, b) => a.position - b.position).map(pubRefill)));
route('PATCH', '/group-inventory/stock/:inventoryId', true, ({ params, body }) => {
  const inv = findOr404(db.inventories, params.inventoryId, 'Inventory');
  const qty = toInt(body.inventoryQty);
  if (qty === null || qty < 0) throw bad('inventoryQty must be a non-negative integer');
  inv.qty = qty;
  touch(inv);
  return ok(pubInventory(inv), 'Stock updated');
});

// --- users ---
route('GET', '/users', true, () => ok(db.users.map(pubUser)));
route('POST', '/users', true, ({ fields, files }) => {
  requireFields(fields, ['username', 'password', 'display', 'role']);
  if (!ROLES.includes(fields.role)) throw bad(`role must be one of ${ROLES.join(', ')}`);
  if (db.users.some((u) => u.username === fields.username)) throw conflict('Username already exists');
  const t = nowIso();
  const user = {
    id: uid(), username: fields.username, password: fields.password, display: fields.display,
    picture: files.image ? storeUpload('users', files.image) : '/uploads/users/super.png',
    role: fields.role, status: true, comment: null, createdAt: t, updatedAt: t, biometrics: [],
  };
  if (fields.biometrics) {
    let list;
    try { list = JSON.parse(fields.biometrics); } catch { throw bad('biometrics must be valid JSON'); }
    if (!Array.isArray(list)) throw bad('biometrics must be an array');
    for (const b of list) {
      if (!b || !b.featureData) continue;
      user.biometrics.push({ id: uid(), userId: user.id, type: 'FINGERPRINT', description: b.description || 'Fingerprint', createdAt: t, featureData: b.featureData });
    }
  }
  db.users.push(user);
  return ok(pubUser(user), 'User created', 201);
});
route('PATCH', '/users/:userId', true, ({ params, fields, files }) => {
  const user = findOr404(db.users, params.userId, 'User');
  if (fields.role !== undefined && !ROLES.includes(fields.role)) throw bad(`role must be one of ${ROLES.join(', ')}`);
  if (fields.username !== undefined && db.users.some((u) => u !== user && u.username === fields.username)) throw conflict('Username already exists');
  for (const k of ['username', 'display', 'role']) if (fields[k] !== undefined) user[k] = fields[k];
  if (fields.password) user.password = fields.password;
  if (fields.status !== undefined) user.status = toBool(fields.status);
  if (files.image) user.picture = storeUpload('users', files.image);
  touch(user);
  return ok(pubUser(user), 'User updated');
});
route('DELETE', '/users/:userId', true, ({ params, user }) => {
  const target = findOr404(db.users, params.userId, 'User');
  if (target.id === user.id) throw bad('You cannot delete your own account');
  db.users = db.users.filter((u) => u !== target);
  return ok('User deleted', 'User deleted');
});

// --- drugs ---
route('GET', '/drugs', true, () => ok(db.drugs.map(pubDrug)));
route('GET', '/drugs/exist', true, () => ok(db.groups.map((g) => ({ drugId: g.drugId }))));
route('POST', '/drugs', true, ({ fields, files }) => {
  const data = drugFromFields(fields, null);
  if (db.drugs.some((d) => d.drugCode === data.drugCode)) throw conflict('Drug code already exists');
  const t = nowIso();
  const drug = {
    id: uid(), weight: 0, status: true, comment: null, ...data,
    picture: files.image ? storeUpload('drugs', files.image) : '/uploads/drugs/para500.png', createdAt: t, updatedAt: t,
  };
  db.drugs.push(drug);
  return ok(pubDrug(drug), 'Drug created', 201);
});
route('PATCH', '/drugs/:drugId', true, ({ params, fields, files }) => {
  const drug = findOr404(db.drugs, params.drugId, 'Drug');
  const data = drugFromFields(fields, drug);
  if (data.drugCode && db.drugs.some((d) => d !== drug && d.drugCode === data.drugCode)) throw conflict('Drug code already exists');
  Object.assign(drug, data);
  if (files.image) drug.picture = storeUpload('drugs', files.image);
  touch(drug);
  return ok(pubDrug(drug), 'Drug updated');
});
route('DELETE', '/drugs/:drugId', true, ({ params }) => {
  const drug = findOr404(db.drugs, params.drugId, 'Drug');
  if (db.groups.some((g) => g.drugId === drug.id)) throw conflict('Drug is used by a group inventory');
  db.drugs = db.drugs.filter((d) => d !== drug);
  return ok('Drug deleted', 'Drug deleted');
});

// --- machines ---
function machineFromBody(body, existing) {
  if (!existing) requireFields(body, ['machineName', 'location', 'capacity']);
  const out = {};
  for (const k of ['machineName', 'location']) if (body[k] !== undefined) out[k] = body[k];
  if (body.capacity !== undefined) {
    const c = toInt(body.capacity);
    if (c === null || c < 0) throw bad('capacity must be a non-negative integer');
    out.capacity = c;
  }
  if (body.status !== undefined) out.status = toBool(body.status);
  if (body.comment !== undefined) out.comment = body.comment === '' ? null : body.comment;
  return out;
}
route('GET', '/machine', true, () => ok(db.machines.map(pubMachine)));
route('POST', '/machine', true, ({ body }) => {
  const t = nowIso();
  const m = { id: uid(), status: true, comment: null, ...machineFromBody(body, null), createdAt: t, updatedAt: t };
  db.machines.push(m);
  return ok(pubMachine(m), 'Machine created', 201);
});
route('PATCH', '/machine/:machineId', true, ({ params, body }) => {
  const m = findOr404(db.machines, params.machineId, 'Machine');
  Object.assign(m, machineFromBody(body, m));
  touch(m);
  return ok(pubMachine(m), 'Machine updated');
});
route('DELETE', '/machine/:machineId', true, ({ params }) => {
  const m = findOr404(db.machines, params.machineId, 'Machine');
  if (db.inventories.some((i) => i.machineId === m.id)) throw conflict('Machine still has inventory positions');
  db.machines = db.machines.filter((x) => x !== m);
  return ok('Machine deleted', 'Machine deleted');
});

// --- inventory ---
function inventoryFromBody(body, existing) {
  if (!existing) requireFields(body, ['position', 'min', 'max', 'machineId']);
  const out = {};
  for (const k of ['position', 'min', 'max']) {
    if (body[k] === undefined) continue;
    const n = toInt(body[k]);
    if (n === null || n < 0) throw bad(`${k} must be a non-negative integer`);
    out[k] = n;
  }
  const min = out.min ?? (existing && existing.min);
  const max = out.max ?? (existing && existing.max);
  if (min !== undefined && max !== undefined && max < min) throw bad('max must be greater than or equal to min');
  if (body.machineId !== undefined) {
    if (!db.machines.some((m) => m.id === body.machineId)) throw notFound('Machine not found');
    out.machineId = body.machineId;
  }
  if (body.status !== undefined) out.status = toBool(body.status);
  if (body.comment !== undefined) out.comment = body.comment === '' ? null : body.comment;
  if (out.position !== undefined && db.inventories.some((i) => i !== existing && i.position === out.position)) throw conflict('Position already exists');
  return out;
}
route('GET', '/inventory', true, () => ok([...db.inventories].sort((a, b) => a.position - b.position).map(pubInventory)));
route('GET', '/inventory/exist', true, () => ok(db.groups.flatMap((g) => g.inventoryIds.map((inventoryId) => ({ inventoryId })))));
route('POST', '/inventory', true, ({ body }) => {
  const t = nowIso();
  const inv = { id: uid(), qty: 0, status: true, comment: null, ...inventoryFromBody(body, null), createdAt: t, updatedAt: t };
  db.inventories.push(inv);
  return ok(pubInventory(inv), 'Inventory created', 201);
});
route('PATCH', '/inventory/:inventoryId', true, ({ params, body }) => {
  const inv = findOr404(db.inventories, params.inventoryId, 'Inventory');
  Object.assign(inv, inventoryFromBody(body, inv));
  touch(inv);
  return ok(pubInventory(inv), 'Inventory updated');
});
route('DELETE', '/inventory/:inventoryId', true, ({ params }) => {
  const inv = findOr404(db.inventories, params.inventoryId, 'Inventory');
  if (groupOfInventory(inv.id)) throw conflict('Inventory position is used by a group');
  db.inventories = db.inventories.filter((i) => i !== inv);
  return ok('Inventory deleted', 'Inventory deleted');
});

// --- group inventory ---
route('GET', '/group-inventory', true, () => ok(db.groups.map(pubGroup)));
route('POST', '/group-inventory', true, ({ body }) => {
  const g = { id: uid(), drugId: null, groupMin: 0, groupMax: 0, inventoryIds: [] };
  setGroupFromBody(g, body);
  db.groups.push(g);
  return ok('Group created', 'Group created', 201);
});
route('PATCH', '/group-inventory/:groupId', true, ({ params, body }) => {
  const g = findOr404(db.groups, params.groupId, 'Group');
  setGroupFromBody(g, body);
  return ok('Group updated', 'Group updated');
});
route('DELETE', '/group-inventory/:groupId', true, ({ params }) => {
  const g = findOr404(db.groups, params.groupId, 'Group');
  db.groups = db.groups.filter((x) => x !== g);
  return ok('Group deleted', 'Group deleted');
});

// --- reports ---
route('GET', '/reports/below-min-max', true, () => {
  const rows = [];
  for (const i of [...db.inventories].sort((a, b) => a.position - b.position)) {
    const g = groupOfInventory(i.id);
    const d = g && drugOf(g.drugId);
    if (d && (i.qty < i.min || i.qty > i.max)) rows.push(pubMinMax(i, d));
  }
  return ok(rows);
});

// --- fingerprint config ---
route('GET', '/config/user', true, () => ok(db.users.filter((u) => u.status).flatMap((u) => u.biometrics.map((b) => ({ id: b.id, userName: u.username, featureData: b.featureData })))));
route('GET', '/config/fingerprint/:userId', true, ({ params }) => ok(findOr404(db.users, params.userId, 'User').biometrics.map(pubFingerprint)));
route('POST', '/config/fingerprint', true, ({ body }) => {
  requireFields(body, ['userId', 'featureData']);
  const user = findOr404(db.users, body.userId, 'User');
  user.biometrics.push({ id: uid(), userId: user.id, type: 'FINGERPRINT', description: body.description || 'Fingerprint', createdAt: nowIso(), featureData: body.featureData });
  touch(user);
  return ok('Fingerprint added', 'Fingerprint added', 201);
});
function findBio(bioId) {
  for (const u of db.users) {
    const b = u.biometrics.find((x) => x.id === bioId);
    if (b) return { user: u, bio: b };
  }
  throw notFound('Fingerprint not found');
}
route('PATCH', '/config/fingerprint/:bioId', true, ({ params, body }) => {
  requireFields(body, ['description']);
  findBio(params.bioId).bio.description = body.description;
  return ok('Fingerprint updated', 'Fingerprint updated');
});
route('DELETE', '/config/fingerprint/:bioId', true, ({ params }) => {
  const { user, bio } = findBio(params.bioId);
  user.biometrics = user.biometrics.filter((b) => b !== bio);
  return ok('Fingerprint deleted', 'Fingerprint deleted');
});

// --- mock-only helpers (no auth, not part of the real API) ---
route('POST', '/__mock/reset', false, () => {
  db = seedDb();
  return ok('reset', 'Mock data reset to seed');
});
route('POST', '/__mock/prescription', false, ({ query }) => {
  seedOrders(db, query.get('fresh') === '1');
  return ok(pubOrder(db.orders.get('1')), 'Prescription restored');
});
route('GET', '/health', false, () => ok({ status: 'ok', users: db.users.length, drugs: db.drugs.length, inventories: db.inventories.length }));

// ---------------------------------------------------------------------------
// HTTP server
// ---------------------------------------------------------------------------
function sendJson(res, status, message, data) {
  const payload = JSON.stringify({ message, success: status < 400, data: data === undefined ? null : data });
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Content-Length': Buffer.byteLength(payload) });
  res.end(payload);
}
function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => resolve(Buffer.concat(chunks)));
    req.on('error', reject);
  });
}

const server = http.createServer(async (req, res) => {
  const started = Date.now();
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  res.on('finish', () => {
    console.log(`${new Date().toISOString().slice(11, 19)} ${req.method.padEnd(6)} ${url.pathname} -> ${res.statusCode} (${Date.now() - started}ms)`);
  });

  try {
    // Static images
    if (req.method === 'GET' && url.pathname.startsWith('/uploads/')) {
      const img = images.get(decodeURIComponent(url.pathname));
      if (!img) return sendJson(res, 404, 'File not found');
      res.writeHead(200, { 'Content-Type': img.type, 'Content-Length': img.data.length, 'Cache-Control': 'no-cache' });
      return res.end(img.data);
    }
    if (url.pathname === '/' || url.pathname === '/api' || url.pathname === '/api/') {
      return sendJson(res, 200, 'wardStock mock API', { baseUrl: '/api/', port: PORT });
    }

    let path = url.pathname;
    if (path === '/health' || path.startsWith('/__mock/')) { /* served without /api prefix */ }
    else if (path.startsWith('/api/')) path = path.slice(4);
    else return sendJson(res, 404, 'Route not found');

    let matched = null;
    let methodMismatch = false;
    for (const r of routes) {
      const m = r.re.exec(path);
      if (!m) continue;
      if (r.method !== req.method) { methodMismatch = true; continue; }
      matched = { r, m };
      break;
    }
    if (!matched) return sendJson(res, methodMismatch ? 405 : 404, methodMismatch ? 'Method not allowed' : 'Route not found');

    const { r, m } = matched;
    let user = null;
    if (r.auth) {
      const auth = req.headers.authorization || '';
      const bearer = /^Bearer\s+(.+)$/i.exec(auth);
      user = bearer ? verifyToken(bearer[1].trim()) : null;
      if (!user) return sendJson(res, 401, 'Unauthorized: missing or invalid token');
      if (!user.status) return sendJson(res, 403, 'User is inactive');
    }

    const params = {};
    r.keys.forEach((k, i) => { params[k] = decodeURIComponent(m[i + 1]); });

    const raw = ['POST', 'PATCH', 'PUT'].includes(req.method) ? await readBody(req) : Buffer.alloc(0);
    const ct = req.headers['content-type'] || '';
    let body = {}, fields = {}, files = {};
    if (/multipart\/form-data/i.test(ct)) {
      ({ fields, files } = parseMultipart(raw, ct));
      for (const k of Object.keys(files)) if (!files[k].data.length) delete files[k];
      body = fields;
    } else if (raw.length) {
      try { body = JSON.parse(raw.toString('utf8')); } catch { throw bad('Invalid JSON body'); }
      if (body === null || typeof body !== 'object') throw bad('Invalid JSON body');
    }

    const result = r.handler({ params, body, fields, files, query: url.searchParams, user });
    sendJson(res, result.status, result.message, result.data);
  } catch (e) {
    if (e instanceof HttpError) return sendJson(res, e.status, e.message);
    console.error(e);
    sendJson(res, 500, 'Internal server error');
  }
});

server.listen(PORT, HOST, () => {
  console.log(`wardStock mock API listening on http://${HOST}:${PORT}/api/ (emulator: http://10.0.2.2:${PORT}/api/)`);
  console.log('Accounts (password 1234): ' + db.users.map((u) => `${u.username}[${u.role}]`).join(', '));
});
