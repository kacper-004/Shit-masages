#!/usr/bin/env node
'use strict';

// Blisko relay server - zero dependencies, runs with plain Node.js.
// Usage: node server/blisko-server.js [--port 42102] [--password twoje-haslo]
// Env:   BLISKO_PORT, BLISKO_PASSWORD

const net = require('net');
const os = require('os');
const dgram = require('dgram');
const http = require('http');

const APP = 'blisko';
const args = process.argv.slice(2);
function arg(name, fallback) {
  const i = args.indexOf('--' + name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
}
const PORT = parseInt(arg('port', process.env.BLISKO_PORT || '42102'), 10);
const PASSWORD = arg('password', process.env.BLISKO_PASSWORD || '');

const clients = new Map(); // id -> { id, name, status, avatar, socket }
const pending = new Map(); // toId -> [msg]
const msgSender = new Map(); // msgId -> fromId

function log(...a) {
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
  return { id: c.id, name: c.name, status: c.status, avatar: c.avatar };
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
      send(client.socket, { app: APP, t: 'pong' });
      break;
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
          '<NewPortMappingDescription>Blisko</NewPortMappingDescription>' +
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
        if (!o || o.app !== APP || o.t !== 'login') continue;
        if (PASSWORD && String(o.password || '') !== PASSWORD) {
          send(socket, { app: APP, t: 'error', error: 'Nieprawidłowe hasło serwera' });
          socket.end();
          return;
        }
        const id = String(o.id || '');
        if (!id) {
          socket.end();
          return;
        }
        const old = clients.get(id);
        if (old && old.socket !== socket) {
          try {
            old.socket.destroy();
          } catch (e) {
            /* ignore */
          }
        }
        client = {
          id,
          name: String(o.name || 'Nieznany'),
          status: String(o.status || ''),
          avatar: Number(o.avatar || 0),
          socket,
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
    }
    client = null;
  };
  socket.on('close', cleanup);
  socket.on('error', cleanup);
});

server.listen(PORT, '0.0.0.0', () => {
  console.log('==============================================');
  console.log('  Blisko - serwer relay');
  console.log('==============================================');
  console.log('  Port TCP: ' + PORT + (PASSWORD ? '  (hasło: ustawione)' : '  (bez hasła)'));
  const nets = os.networkInterfaces();
  for (const name of Object.keys(nets)) {
    for (const ni of nets[name] || []) {
      if (ni.family === 'IPv4' && !ni.internal) {
        console.log('  Adres:    ' + ni.address + ':' + PORT + '  (' + name + ')');
      }
    }
  }
  console.log('  W aplikacji: Ustawienia -> Siec -> Serwer, wpisz adres i port.');
  console.log('  W internecie przekieruj port TCP na routerze lub uzyj tunelu (np. Tailscale).');
  console.log('==============================================');

  upnpOpen(PORT)
    .then((m) => {
      if (!m) {
        console.log('  [UPnP] Nie udalo sie automatycznie otworzyc portu na routerze.');
        console.log('  [UPnP] Przekieruj TCP ' + PORT + ' recznie lub uzyj ngrok/Tailscale.');
        return;
      }
      activeMapping = m;
      console.log('==============================================');
      console.log('  [UPnP] Port TCP ' + PORT + ' przekierowany na ' + m.lan + ' (' + m.lanName + ')');
      if (m.ip) {
        const isPrivate = /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.|100\.(6[4-9]|[7-9]\d|1[01]\d|12[0-7])\.|127\.)/.test(m.ip);
        console.log('  ZDALNY ADRES: ' + m.ip + ':' + PORT);
        if (isPrivate) {
          console.log('  UWAGA: router pokazuje prywatny adres zewnetrzny (' + m.ip + ').');
          console.log('  To podwojny NAT lub CGNAT - z internetu ten adres moze byc nieosiagalny.');
          console.log('  Sprawdz dzialanie na danych mobilnych. Jesli nie laczy - uzyj ngrok tcp ' + PORT);
          console.log('  albo Tailscale (dziala zawsze, nawet za CGNAT).');
        } else {
          console.log('  Wpisz go w aplikacji (Ustawienia -> Siec -> Serwer) - zadziala tez poza domem,');
          console.log('  na danych mobilnych i w kazdej innej sieci Wi-Fi.');
          console.log('  Uwaga: adres moze sie zmienic po restarcie routera - wtedy przepisz go z tutaj.');
        }
      } else {
        console.log('  [UPnP] Port otwarty, ale router nie podal zewnetrznego IP.');
      }
      console.log('==============================================');
    })
    .catch(() => {});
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
