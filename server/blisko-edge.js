#!/usr/bin/env node
'use strict';

// Vmeseges edge relay (plik: blisko-edge.js) - lekki węzeł brzegowy, zero zależności.
// Przekazuje ruch TCP przez tunel do centralnego huba (blisko-server.js), dzięki czemu
// użytkownicy łączą się z najbliższym geograficznie węzłem, a konto i wiadomości są wspólne.
// Usage: node server/blisko-edge.js --port 42102 --hub hub.example.com:42102 [--name "Warszawa"] [--verbose]
// Env:   EDGE_PORT, EDGE_HUB, EDGE_NAME

const net = require('net');

const APP = 'blisko';
const args = process.argv.slice(2);
function arg(name, fallback) {
  const i = args.indexOf('--' + name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
}
const PORT = parseInt(arg('port', process.env.EDGE_PORT || '42102'), 10);
const HUB_RAW = arg('hub', process.env.EDGE_HUB || '127.0.0.1:42102');
const NAME = arg('name', process.env.EDGE_NAME || 'Węzeł brzegowy');
const VERBOSE = args.includes('--verbose');
const TTY = !!process.stdout.isTTY;

const lastColon = HUB_RAW.lastIndexOf(':');
const HUB_HOST = lastColon > 0 ? HUB_RAW.slice(0, lastColon) : HUB_RAW;
const HUB_PORT = lastColon > 0 ? parseInt(HUB_RAW.slice(lastColon + 1), 10) : 42102;
const HUB_TIMEOUT_MS = 6000;

let active = 0;

function log(...a) {
  if (!VERBOSE) return;
  console.log(new Date().toISOString().slice(11, 19), ...a);
}
function paint(code, text) {
  return TTY ? '\x1b[' + code + 'm' + text + '\x1b[0m' : text;
}
function drawPanel() {
  const line = '─'.repeat(54);
  const out = [];
  if (TTY) process.stdout.write('\x1b[2J\x1b[H');
  out.push('');
  out.push(paint('35;1', '  ┌' + line + '┐'));
  out.push(paint('35;1', '  │') + '                  ' + paint('35;1', 'V M E S E G E S') + '  ' + paint('1', 'WĘZEŁ') + '            ' + paint('35;1', '│'));
  out.push(paint('35;1', '  ├' + line + '┤'));
  out.push('   Status         ' + paint('32;1', '● DZIAŁA'));
  out.push('   Nazwa          ' + paint('1', NAME));
  out.push('   Port TCP       ' + paint('1', String(PORT)));
  out.push('   Hub            ' + paint('1', HUB_HOST + ':' + HUB_PORT));
  out.push('   Połączenia     ' + paint('1', String(active)));
  out.push(paint('35;1', '  ├' + line + '┤'));
  out.push(paint('2', '   Przekazuje ruch do huba — konta i wiadomości są wspólne.'));
  out.push(paint('2', '   Zostaw to okno otwarte — zamknięcie = wyłączenie węzła.'));
  out.push(paint('35;1', '  └' + line + '┘'));
  out.push('');
  console.log(out.join('\n'));
  process.title = 'Vmeseges Węzeł  •  ' + NAME + '  •  ' + active + ' połączeń';
}

const server = net.createServer((client) => {
  client.setNoDelay(true);
  client.setKeepAlive(true, 15000);
  active++;

  const hub = net.createConnection({ host: HUB_HOST, port: HUB_PORT });
  hub.setNoDelay(true);
  hub.setKeepAlive(true, 15000);
  let connected = false;
  let closed = false;

  const hubTimer = setTimeout(() => {
    if (!connected) {
      log('hub timeout', HUB_HOST + ':' + HUB_PORT);
      try {
        client.write(JSON.stringify({ app: APP, t: 'error', error: 'Węzeł nie może połączyć się z serwerem centralnym' }) + '\n');
      } catch (e) {
        /* ignore */
      }
      hub.destroy();
      client.destroy();
    }
  }, HUB_TIMEOUT_MS);

  hub.on('connect', () => {
    connected = true;
    clearTimeout(hubTimer);
    log('connected ->', HUB_HOST + ':' + HUB_PORT);
    client.pipe(hub);
  });
  hub.on('data', (chunk) => {
    if (!client.destroyed && client.writable) client.write(chunk);
  });
  hub.on('error', (err) => {
    log('hub error:', err && err.message);
    if (!connected) {
      try {
        client.write(JSON.stringify({ app: APP, t: 'error', error: 'Węzeł nie może połączyć się z serwerem centralnym' }) + '\n');
      } catch (e) {
        /* ignore */
      }
    }
    hub.destroy();
    client.destroy();
  });
  hub.on('close', () => {
    if (!client.destroyed) client.end();
  });
  client.on('error', () => {
    hub.destroy();
  });
  client.on('close', () => {
    if (closed) return;
    closed = true;
    clearTimeout(hubTimer);
    active--;
    log('closed | active:', active);
    hub.end();
    drawPanel();
  });
});

server.on('error', (err) => {
  console.error('Błąd węzła:', err && err.message);
  process.exit(1);
});

server.listen(PORT, '0.0.0.0', () => {
  drawPanel();
  log('edge listening on', PORT, '-> hub', HUB_HOST + ':' + HUB_PORT);
});

process.on('SIGINT', () => process.exit(0));
process.on('SIGTERM', () => process.exit(0));
