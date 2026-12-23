#!/usr/bin/env node
'use strict';

// Blisko relay server - zero dependencies, runs with plain Node.js.
// Usage: node server/blisko-server.js [--port 42102] [--password twoje-haslo]
// Env:   BLISKO_PORT, BLISKO_PASSWORD

const net = require('net');
const os = require('os');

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
});
