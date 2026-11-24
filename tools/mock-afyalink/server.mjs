/**
 * Mock AfyaLink server for local development and contract tests.
 *
 * It ONLY replays responses recorded from the real DHA sandbox (or copied verbatim from DHA docs).
 * It never makes up a response: an unrecorded request returns 501 so the gap is obvious.
 *
 * Recording format (recordings/*.json):
 *   { "source": "where this came from (sandbox date / doc section)",
 *     "request":  { "method": "GET", "path": "/exact/path", "query": { "optional": "match" },
 *                   "headers": { "optional-lowercase-name": "must match" } },
 *     "response": { "status": 200, "headers": {}, "body": {...} } }
 *
 * Recordings must be scrubbed of real patient data before commit.
 */
import { createServer } from 'node:http';
import { readdirSync, readFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const dir = join(dirname(fileURLToPath(import.meta.url)), 'recordings');
const port = Number(process.env.PORT ?? 4010);

function loadRecordings() {
  return readdirSync(dir)
    .filter((f) => f.endsWith('.json'))
    .map((f) => ({ file: f, ...JSON.parse(readFileSync(join(dir, f), 'utf8')) }));
}

function matches(rec, method, url, headers) {
  if (rec.request.method.toUpperCase() !== method) return false;
  if (rec.request.path !== url.pathname) return false;
  const queryOk = Object.entries(rec.request.query ?? {}).every(
    ([k, v]) => url.searchParams.get(k) === v,
  );
  return (
    queryOk &&
    Object.entries(rec.request.headers ?? {}).every(([k, v]) => headers[k.toLowerCase()] === v)
  );
}

createServer((req, res) => {
  const url = new URL(req.url ?? '/', `http://localhost:${port}`);
  if (url.pathname === '/__health') {
    res.writeHead(200, { 'content-type': 'application/json' }).end('{"status":"ok"}');
    return;
  }
  const rec = loadRecordings().find((r) => matches(r, req.method ?? 'GET', url, req.headers));
  if (!rec) {
    res.writeHead(501, { 'content-type': 'application/json' }).end(
      JSON.stringify({
        error: 'no-recording',
        hint: 'TODO(DHA-SPEC): record this call from the DHA sandbox',
        method: req.method,
        path: url.pathname,
      }),
    );
    return;
  }
  res.writeHead(rec.response.status, {
    'content-type': 'application/json',
    ...rec.response.headers,
  });
  res.end(JSON.stringify(rec.response.body));
}).listen(port, () =>
  console.log(`mock-afyalink listening on :${port} (${loadRecordings().length} recordings)`),
);
