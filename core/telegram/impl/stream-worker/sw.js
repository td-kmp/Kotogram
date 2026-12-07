// Adapted from Telegram Web A's serviceWorker/progressive.ts: a media element's Range requests become parts of a
// TDLib file, which the page that runs TDLib downloads and reads.
const PART_SIZE = 512 * 1024;
const PART_TIMEOUT = 60_000;
const PATH = 'kotogram-stream/';
const SECURITY_HEADERS = [
  ['Content-Security-Policy', 'sandbox'],
  ['X-Content-Type-Options', 'nosniff'],
];

self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));
// Copied from Web A's service.worker.ts: a page the worker doesn't control yet asks to be claimed.
self.addEventListener('message', (event) => {
  if (event.data?.type === 'claimClient') event.waitUntil(self.clients.claim());
});
self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  const base = new URL(PATH, self.registration.scope);
  if (url.origin !== base.origin || !url.pathname.startsWith(base.pathname)) return;
  event.respondWith(respond(event, url, url.pathname.slice(base.pathname.length)));
});

async function respond(event, url, rest) {
  const [account, fileId] = rest.split('/');
  const size = Number(url.searchParams.get('size')) || 0;
  const mime = url.searchParams.get('mime') || 'application/octet-stream';
  const range = /^bytes=(\d+)-(\d+)?$/.exec(event.request.headers.get('range') || '');
  const start = range ? Number(range[1]) : 0;
  let end = range && range[2] ? Number(range[2]) : start + PART_SIZE - 1;
  if (end - start + 1 > PART_SIZE) end = start + PART_SIZE - 1;
  if (size) end = Math.min(end, size - 1);
  // Copied from Web A: Safari asks for the first two bytes before it plays, and the size answers that.
  if (start === 0 && end === 1 && size) return partial(new Uint8Array(2).buffer, 0, 1, size, mime);
  const client = await self.clients.get(event.clientId);
  if (!client) return new Response('No page runs TDLib', { status: 503 });
  try {
    const part = await requestPart(client, { account, fileId: Number(fileId), start, end });
    return partial(part.data, part.start, part.end, part.size, mime);
  } catch (e) {
    return new Response(String(e?.message ?? e), { status: 500 });
  }
}

function partial(data, start, end, size, mime) {
  return new Response(data, {
    status: 206,
    statusText: 'Partial Content',
    headers: [
      ['Content-Range', `bytes ${start}-${end}/${size}`],
      ['Accept-Ranges', 'bytes'],
      ['Content-Length', String(end - start + 1)],
      ['Content-Type', mime],
      ...SECURITY_HEADERS,
    ],
  });
}

function requestPart(client, request) {
  return new Promise((resolve, reject) => {
    const channel = new MessageChannel();
    const timeout = setTimeout(() => reject(new Error('The page did not answer')), PART_TIMEOUT);
    channel.port1.onmessage = ({ data }) => {
      clearTimeout(timeout);
      if (data.error) reject(new Error(data.error));
      else resolve(data);
    };
    client.postMessage({ kotogramStreamPart: request }, [channel.port2]);
  });
}
