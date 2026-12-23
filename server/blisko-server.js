#!/usr/bin/env node
'use strict';

// Vmeseges relay server (plik: blisko-server.js) - zero dependencies, runs with plain Node.js.
// Usage: node server/blisko-server.js [--port 42102] [--password twoje-haslo] [--verbose]
// Env:   BLISKO_PORT, BLISKO_PASSWORD
// Logs are off by default; pass --verbose to print connection/message events.

const net = require('net');
const os = require('os');
const dgram = require('dgram');
const http = require('http');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const APP = 'blisko';
const args = process.argv.slice(2);
function arg(name, fallback) {
  const i = args.indexOf('--' + name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
}
const PORT = parseInt(arg('port', process.env.BLISKO_PORT || '42102'), 10);
const PASSWORD = arg('password', process.env.BLISKO_PASSWORD || '');
const SERVER_NAME = arg('name', process.env.BLISKO_NAME || 'Serwer główny');
const SERVER_REGION = arg('region', process.env.BLISKO_REGION || 'Globalny');
const VERBOSE = args.includes('--verbose');
const TTY = !!process.stdout.isTTY;

const clients = new Map(); // id -> { id, name, status, avatar, socket }
const pending = new Map(); // toId -> [msg]
const msgSender = new Map(); // msgId -> fromId

function log(...a) {
  if (!VERBOSE) return;
  console.log(new Date().toISOString().slice(11, 19), ...a);
}
function send(socket, obj) {
  if (!socket || socket.destroyed || !socket.writable) return;
  try {
    socket.write(JSON.stringify(obj) + '\n');
  } catch (e) {
    /* ignore */
  }
}
function peerInfo(c) {
  return { id: c.id, name: c.name, status: c.status, avatar: c.avatar, avatarImg: c.avatarImg || '' };
}

// ---------- konta (prawdziwe logowanie) ----------

const ACCOUNTS_FILE = path.join(__dirname, 'accounts.json');
const MAX_AVATAR_CHARS = 200000;

function loadAccounts() {
  try {
    const arr = JSON.parse(fs.readFileSync(ACCOUNTS_FILE, 'utf8'));
    const out = new Map();
    if (Array.isArray(arr)) {
      for (const acc of arr) {
        if (acc && acc.id && acc.identifier) out.set(accountKey(acc.method, acc.identifier), acc);
      }
    }
    return out;
  } catch (e) {
    return new Map();
  }
}
function saveAccounts() {
  try {
    fs.writeFileSync(ACCOUNTS_FILE, JSON.stringify([...accounts.values()], null, 2));
  } catch (e) {
    /* ignore */
  }
}
function accountKey(method, identifier) {
  const raw = String(identifier || '').trim();
  if (method === 'PHONE') return 'p:' + raw.replace(/\D/g, '');
  return 'e:' + raw.toLowerCase();
}
function findAccount(identifier) {
  const raw = String(identifier || '').trim();
  if (!raw) return null;
  if (raw.includes('@')) return accounts.get('e:' + raw.toLowerCase()) || null;
  const digits = raw.replace(/\D/g, '');
  return accounts.get('p:' + digits) || accounts.get('e:' + raw.toLowerCase()) || null;
}
function hashPassword(password, salt) {
  return crypto.scryptSync(String(password), salt, 32).toString('hex');
}
function validIdentifier(method, identifier) {
  const id = String(identifier || '').trim();
  if (method === 'PHONE') return id.replace(/\D/g, '').length >= 9;
  return /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(id);
}
function newToken(acc) {
  const token = crypto.randomBytes(24).toString('hex');
  acc.tokens = Array.isArray(acc.tokens) ? acc.tokens : [];
  acc.tokens.push(token);
  if (acc.tokens.length > 8) acc.tokens = acc.tokens.slice(-8);
  return token;
}
function authPayload(acc, token) {
  return {
    app: APP,
    t: 'auth',
    ok: true,
    id: acc.id,
    name: acc.name,
    method: acc.method,
    identifier: acc.identifier,
    status: acc.status || '',
    avatar: Number(acc.avatar || 0),
    avatarImg: acc.avatarImg || '',
    token,
  };
}
function failAuth(socket, error) {
  send(socket, { app: APP, t: 'error', error, fatal: true });
  try {
    socket.end();
  } catch (e) {
    /* ignore */
  }
}

let accounts = loadAccounts();

function attachClient(socket, acc, key) {
  const id = acc.id;
  const old = clients.get(id);
  if (old && old.socket !== socket) {
    try {
      old.socket.destroy();
    } catch (e) {
      /* ignore */
    }
  }
  const client = {
    id,
    name: acc.name || 'Nieznany',
    status: acc.status || '',
    avatar: Number(acc.avatar || 0),
    avatarImg: acc.avatarImg || '',
    socket,
    accountKey: key,
  };
  clients.set(id, client);
  log('login', client.name, '(' + id.slice(0, 8) + ')', '| online:', clients.size);
  send(socket, {
    app: APP,
    t: 'peers',
    list: [...clients.values()].filter((c) => c.id !== id).map(peerInfo),
  });
  broadcast({ app: APP, t: 'peer', peer: peerInfo(client) }, id);
  const queued = pending.get(id);
  if (queued && queued.length) {
    pending.delete(id);
    queued.forEach((m) => send(socket, m));
    log('delivered', queued.length, 'queued msg(s) to', client.name);
  }
  drawPanel();
  return client;
}

function handleAuth(socket, o) {
  if (PASSWORD && String(o.sp || '') !== PASSWORD) {
    failAuth(socket, 'Nieprawidłowe hasło serwera');
    return null;
  }
  const mode = String(o.mode || '');
  const avatarImg = typeof o.avatarImg === 'string' && o.avatarImg.length <= MAX_AVATAR_CHARS ? o.avatarImg : '';
  if (mode === 'register') {
    const method = o.method === 'EMAIL' ? 'EMAIL' : 'PHONE';
    const identifier = String(o.identifier || '').trim();
    const name = String(o.name || '').trim().slice(0, 40);
    const pass = String(o.pass || '');
    if (name.length < 2) return failAuth(socket, 'Podaj imię lub pseudonim (min. 2 znaki)'), null;
    if (!validIdentifier(method, identifier)) return failAuth(socket, method === 'PHONE' ? 'Podaj poprawny numer telefonu' : 'Podaj poprawny adres e-mail'), null;
    if (pass.length < 4) return failAuth(socket, 'Hasło musi mieć co najmniej 4 znaki'), null;
    const key = accountKey(method, identifier);
    if (accounts.has(key)) return failAuth(socket, 'Konto z tym adresem już istnieje — zaloguj się'), null;
    const salt = crypto.randomBytes(16).toString('hex');
    const acc = {
      id: crypto.randomUUID(),
      name,
      method,
      identifier,
      salt,
      hash: hashPassword(pass, salt),
      status: String(o.status || '').trim().slice(0, 80),
      avatar: Number(o.avatar || 0),
      avatarImg,
      tokens: [],
      createdAt: Date.now(),
    };
    accounts.set(key, acc);
    const token = newToken(acc);
    saveAccounts();
    log('register', name, '(' + identifier + ')');
    send(socket, authPayload(acc, token));
    return attachClient(socket, acc, key);
  }
  if (mode === 'login') {
    const acc = findAccount(o.identifier);
    if (!acc) return failAuth(socket, 'Nie znaleziono konta — zarejestruj się'), null;
    if (hashPassword(o.pass, acc.salt) !== acc.hash) return failAuth(socket, 'Nieprawidłowe hasło'), null;
    const token = newToken(acc);
    saveAccounts();
    send(socket, authPayload(acc, token));
    return attachClient(socket, acc, accountKey(acc.method, acc.identifier));
  }
  if (mode === 'token') {
    const id = String(o.id || '');
    const token = String(o.token || '');
    let key = null;
    let acc = null;
    for (const [k, a] of accounts) {
      if (a.id === id) {
        key = k;
        acc = a;
        break;
      }
    }
    if (!acc || !Array.isArray(acc.tokens) || !acc.tokens.includes(token)) {
      failAuth(socket, 'Sesja wygasła — zaloguj się ponownie');
      return null;
    }
    const nm = String(o.name || '').trim();
    if (nm.length >= 2) acc.name = nm.slice(0, 40);
    acc.status = String(o.status || '').slice(0, 80);
    acc.avatar = Number(o.avatar || 0);
    if (typeof o.avatarImg === 'string' && o.avatarImg.length <= MAX_AVATAR_CHARS) acc.avatarImg = o.avatarImg;
    saveAccounts();
    send(socket, authPayload(acc, token));
    return attachClient(socket, acc, key);
  }
  failAuth(socket, 'Nieznany tryb logowania');
  return null;
}
function broadcast(obj, exceptId) {
  for (const [id, c] of clients) {
    if (id !== exceptId) send(c.socket, obj);
  }
}

function handleLine(client, line) {
  let o;
  try {
    o = JSON.parse(line);
  } catch (e) {
    return;
  }
  if (!o || o.app !== APP) return;

  switch (o.t) {
    case 'msg': {
      const id = String(o.id || '');
      const to = String(o.to || '');
      if (!id || !to) return;
      const msg = {
        app: APP,
        t: 'msg',
        id,
        from: client.id,
        name: client.name,
        avatar: client.avatar,
        avatarImg: client.avatarImg || '',
        text: String(o.text == null ? '' : o.text),
        ts: Number(o.ts) || Date.now(),
      };
      if (o.kind && o.kind !== 'text') msg.kind = String(o.kind);
      if (typeof o.data === 'string' && o.data) msg.data = o.data;
      if (o.mime) msg.mime = String(o.mime);
      if (o.fname) msg.fname = String(o.fname);
      if (o.size) msg.size = Number(o.size) || 0;
      if (o.dur) msg.dur = Number(o.dur) || 0;
      msgSender.set(id, client.id);
      if (msgSender.size > 5000) {
        msgSender.delete(msgSender.keys().next().value);
      }
      const target = clients.get(to);
      if (target) {
        send(target.socket, msg);
      } else {
        const q = pending.get(to) || [];
        q.push(msg);
        pending.set(to, q);
      }
      send(client.socket, { app: APP, t: 'ack', id });
      log('msg', client.name, '->', target ? target.name : to + ' (offline, queued)');
      break;
    }
    case 'read': {
      const from = client.id;
      const ids = Array.isArray(o.ids) ? o.ids.map(String) : [];
      const bySender = new Map();
      for (const id of ids) {
        const s = msgSender.get(id);
        if (s && s !== from) {
          if (!bySender.has(s)) bySender.set(s, []);
          bySender.get(s).push(id);
        }
      }
      for (const [s, list] of bySender) {
        const c = clients.get(s);
        if (c) send(c.socket, { app: APP, t: 'read', from, ids: list });
      }
      break;
    }
    case 'typing': {
      const target = clients.get(String(o.to || ''));
      if (target) {
        send(target.socket, { app: APP, t: 'typing', from: client.id, on: !!o.on });
      }
      break;
    }
    case 'ping':
      send(client.socket, { app: APP, t: 'pong', name: SERVER_NAME, region: SERVER_REGION, hub: true, online: clients.size });
      break;
    case 'profile': {
      const nm = String(o.name || client.name || 'Nieznany').trim();
      if (nm.length >= 2) client.name = nm.slice(0, 40);
      client.status = String(o.status || '').slice(0, 80);
      client.avatar = Number(o.avatar || 0);
      if (typeof o.avatarImg === 'string' && o.avatarImg.length <= MAX_AVATAR_CHARS) client.avatarImg = o.avatarImg;
      const acc = client.accountKey ? accounts.get(client.accountKey) : null;
      if (acc) {
        acc.name = client.name;
        acc.status = client.status;
        acc.avatar = client.avatar;
        acc.avatarImg = client.avatarImg || '';
        saveAccounts();
      }
      broadcast({ app: APP, t: 'peer', peer: peerInfo(client) }, client.id);
      send(client.socket, { app: APP, t: 'ok' });
      break;
    }
    case 'logout': {
      const tok = String(o.token || '');
      if (tok) {
        let changed = false;
        for (const acc of accounts.values()) {
          if (Array.isArray(acc.tokens) && acc.tokens.includes(tok)) {
            acc.tokens = acc.tokens.filter((t) => t !== tok);
            changed = true;
          }
        }
        if (changed) saveAccounts();
      }
      break;
    }
    case 'bye':
      try {
        client.socket.end();
      } catch (e) {
        /* ignore */
      }
      break;
    default:
      break;
  }
}

// ---------- UPnP: automatyczne przekierowanie portu na routerze (plug & play) ----------

function lanIPv4() {
  const nets = os.networkInterfaces();
  for (const name of Object.keys(nets)) {
    for (const ni of nets[name] || []) {
      if (ni.family === 'IPv4' && !ni.internal) return { address: ni.address, name };
    }
  }
  return null;
}

function httpRequest(url, options, body, timeoutMs) {
  return new Promise((resolve, reject) => {
    let u;
    try {
      u = new URL(url);
    } catch (e) {
      reject(e);
      return;
    }
    const req = http.request(
      {
        hostname: u.hostname,
        port: u.port || 80,
        path: u.pathname + u.search,
        method: (options && options.method) || 'GET',
        headers: (options && options.headers) || {},
        timeout: timeoutMs || 2500,
      },
      (res) => {
        let data = '';
        res.setEncoding('utf8');
        res.on('data', (c) => {
          data += c;
        });
        res.on('end', () => resolve({ status: res.statusCode, body: data }));
      }
    );
    req.on('timeout', () => req.destroy(new Error('timeout')));
    req.on('error', reject);
    if (body) req.write(body);
    req.end();
  });
}

function ssdpLocations(timeoutMs) {
  return new Promise((resolve) => {
    const found = new Set();
    const sock = dgram.createSocket('udp4');
    const search = Buffer.from(
      'M-SEARCH * HTTP/1.1\r\n' +
        'HOST: 239.255.255.250:1900\r\n' +
        'MAN: "ssdp:discover"\r\n' +
        'MX: 2\r\n' +
        'ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n'
    );
    const timer = setTimeout(() => {
      try {
        sock.close();
      } catch (e) {
        /* ignore */
      }
      resolve([...found]);
    }, timeoutMs || 2500);
    sock.on('message', (buf) => {
      const text = buf.toString('utf8');
      const m = /^location:\s*(.+)$/im.exec(text);
      if (m) found.add(m[1].trim());
    });
    sock.on('error', () => {
      clearTimeout(timer);
      try {
        sock.close();
      } catch (e) {
        /* ignore */
      }
      resolve([...found]);
    });
    sock.bind(() => {
      try {
        sock.setBroadcast(true);
        sock.send(search, 0, search.length, 1900, '239.255.255.250', () => {});
      } catch (e) {
        clearTimeout(timer);
        resolve([]);
      }
    });
  });
}

function parseUpnpServices(xml, location) {
  const out = [];
  const baseMatch = /<URLBase>\s*([^<]+?)\s*<\/URLBase>/i.exec(xml);
  let base;
  try {
    base = baseMatch ? new URL(baseMatch[1]) : new URL(location);
  } catch (e) {
    return out;
  }
  const re = /<service>([\s\S]*?)<\/service>/gi;
  let m;
  while ((m = re.exec(xml))) {
    const block = m[1];
    const st = /<serviceType>\s*([^<]+?)\s*<\/serviceType>/i.exec(block);
    const cu = /<controlURL>\s*([^<]+?)\s*<\/controlURL>/i.exec(block);
    if (!st || !cu) continue;
    const type = st[1];
    if (!/WAN(IP|PPP)Connection/i.test(type)) continue;
    let control;
    try {
      control = new URL(cu[1], base);
    } catch (e) {
      continue;
    }
    out.push({ type, host: control.hostname, port: control.port || 80, path: control.pathname + control.search });
  }
  return out;
}

function soapCall(svc, action, serviceType, inner, timeoutMs) {
  const body =
    '<?xml version="1.0"?>\r\n' +
    '<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">' +
    '<s:Body><u:' + action + ' xmlns:u="' + serviceType + '">' + inner + '</u:' + action + '></s:Body></s:Envelope>';
  return httpRequest(
    'http://' + svc.host + ':' + svc.port + svc.path,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'text/xml; charset="utf-8"',
        'Content-Length': Buffer.byteLength(body),
        'SOAPAction': '"' + serviceType + '#' + action + '"',
      },
    },
    body,
    timeoutMs
  );
}

async function upnpOpen(port) {
  const lan = lanIPv4();
  if (!lan) return null;
  const locations = await ssdpLocations(2500);
  for (const loc of locations) {
    let xml;
    try {
      xml = (await httpRequest(loc, {}, null, 2500)).body;
    } catch (e) {
      continue;
    }
    const services = parseUpnpServices(xml, loc);
    for (const svc of services) {
      try {
        const inner =
          '<NewRemoteHost></NewRemoteHost>' +
          '<NewExternalPort>' + port + '</NewExternalPort>' +
          '<NewProtocol>TCP</NewProtocol>' +
          '<NewInternalPort>' + port + '</NewInternalPort>' +
          '<NewInternalClient>' + lan.address + '</NewInternalClient>' +
          '<NewEnabled>1</NewEnabled>' +
          '<NewPortMappingDescription>Vmeseges</NewPortMappingDescription>' +
          '<NewLeaseDuration>0</NewLeaseDuration>';
        await soapCall(svc, 'AddPortMapping', svc.type, inner, 3000);
        let extIp = '';
        try {
          const r = await soapCall(svc, 'GetExternalIPAddress', svc.type, '', 3000);
          const ipm = /<NewExternalIPAddress>\s*([^<]+?)\s*<\/NewExternalIPAddress>/i.exec(r.body);
          if (ipm) extIp = ipm[1];
        } catch (e) {
          /* ignore */
        }
        return { ip: extIp, lan: lan.address, lanName: lan.name, svc };
      } catch (e) {
        /* try next service / router */
      }
    }
  }
  return null;
}

async function upnpClose(mapping, port) {
  if (!mapping || !mapping.svc) return;
  try {
    await soapCall(
      mapping.svc,
      'DeletePortMapping',
      mapping.svc.type,
      '<NewRemoteHost></NewRemoteHost><NewExternalPort>' + port + '</NewExternalPort><NewProtocol>TCP</NewProtocol>',
      2000
    );
  } catch (e) {
    /* ignore */
  }
}

let activeMapping = null;

const panel = { ext: 'searching', extIp: '' };

function isPrivateIp(ip) {
  return /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|100\.(6[4-9]|[7-9]\d|1[01]\d|12[0-7])\.|127\.)/.test(ip);
}

function paint(code, text) {
  return TTY ? '\x1b[' + code + 'm' + text + '\x1b[0m' : text;
}

function drawPanel() {
  const lan = lanIPv4();
  const line = '─'.repeat(54);
  const out = [];
  if (TTY) process.stdout.write('\x1b[2J\x1b[H');
  out.push('');
  out.push(paint('36;1', '  ┌' + line + '┐'));
  out.push(paint('36;1', '  │') + '                    ' + paint('36;1', 'V M E S E G E S') + '  ' + paint('1', 'SERWER') + '           ' + paint('36;1', '│'));
  out.push(paint('36;1', '  ├' + line + '┤'));
  out.push('   Status         ' + paint('32;1', '● DZIAŁA'));
  out.push('   Węzeł          ' + paint('1', SERVER_NAME + (SERVER_REGION ? ' • ' + SERVER_REGION : '')));
  out.push('   Port TCP       ' + paint('1', String(PORT)));
  out.push('   Hasło          ' + (PASSWORD ? paint('32', 'ustawione') : paint('2', 'brak')));
  out.push('   Adres w Wi-Fi  ' + (lan ? paint('1', lan.address + ':' + PORT) : paint('2', 'brak sieci')));
  if (panel.ext === 'searching') {
    out.push('   Adres zdalny   ' + paint('2', 'sprawdzam router (UPnP)...'));
  } else if (panel.ext === 'ok' && panel.extIp) {
    const priv = isPrivateIp(panel.extIp);
    out.push('   Adres zdalny   ' + paint(priv ? '33;1' : '32;1', panel.extIp + ':' + PORT) + (priv ? paint('33', '  (CGNAT/podwójny NAT?)') : ''));
  } else if (panel.ext === 'ok') {
    out.push('   Adres zdalny   ' + paint('33', 'port otwarty, brak zewnętrznego IP'));
  } else {
    out.push('   Adres zdalny   ' + paint('2', 'niedostępny — przekieruj port lub użyj ngrok'));
  }
  out.push('   Osoby online   ' + paint('1', String(clients.size)));
  out.push(paint('36;1', '  ├' + line + '┤'));
  out.push(paint('2', '   W aplikacji: ekran logowania lub Ustawienia → Sieć → Serwer'));
  out.push(paint('2', '   Zostaw to okno otwarte — zamknięcie = wyłączenie serwera.'));
  out.push(paint('36;1', '  └' + line + '┘'));
  out.push('');
  console.log(out.join('\n'));
  process.title = 'Vmeseges Serwer  •  online: ' + clients.size;
}

const server = net.createServer((socket) => {
  socket.setNoDelay(true);
  socket.setKeepAlive(true, 15000);

  let client = null;
  let buffer = '';

  socket.on('data', (chunk) => {
    buffer += chunk.toString('utf8');
    let idx;
    while ((idx = buffer.indexOf('\n')) >= 0) {
      const line = buffer.slice(0, idx).trim();
      buffer = buffer.slice(idx + 1);
      if (!line) continue;

      if (!client) {
        let o;
        try {
          o = JSON.parse(line);
        } catch (e) {
          continue;
        }
        if (!o || o.app !== APP) continue;
        if (o.t === 'ping' || o.t === 'info') {
          send(socket, { app: APP, t: 'pong', name: SERVER_NAME, region: SERVER_REGION, hub: true, online: clients.size });
          continue;
        }
        if (o.t !== 'auth') continue;
        const attached = handleAuth(socket, o);
        if (attached) client = attached;
      } else {
        handleLine(client, line);
      }
    }
  });

  const cleanup = () => {
    if (!client) return;
    const id = client.id;
    const cur = clients.get(id);
    if (cur && cur.socket === socket) {
      clients.delete(id);
      broadcast({ app: APP, t: 'bye', id });
      log('logout', cur.name, '| online:', clients.size);
      drawPanel();
    }
    client = null;
  };
  socket.on('close', cleanup);
  socket.on('error', cleanup);
});

server.listen(PORT, '0.0.0.0', () => {
  drawPanel();
  upnpOpen(PORT)
    .then((m) => {
      if (!m) {
        panel.ext = 'none';
        drawPanel();
        return;
      }
      activeMapping = m;
      panel.ext = 'ok';
      panel.extIp = m.ip || '';
      drawPanel();
    })
    .catch(() => {
      panel.ext = 'none';
      drawPanel();
    });
});

let shuttingDown = false;
async function shutdown() {
  if (shuttingDown) return;
  shuttingDown = true;
  await upnpClose(activeMapping, PORT);
  process.exit(0);
}
process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);
