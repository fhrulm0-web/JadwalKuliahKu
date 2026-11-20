import fs from 'node:fs';

const secret = fs.readFileSync('C:/Users/fahrul/.figma-local-mcp/secret', 'utf8').trim();

export async function runFigma(code, timeout = 60000) {
  const res = await fetch('http://127.0.0.1:3947/rpc', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'x-figma-local-secret': secret },
    body: JSON.stringify({ method: 'run', params: { code }, timeout }),
    signal: AbortSignal.timeout(timeout + 5000),
  });
  if (!res.ok) {
    const txt = await res.text();
    throw new Error(`RPC failed ${res.status}: ${txt}`);
  }
  const json = await res.json();
  if (json.error) throw new Error(json.error);
  return json.result;
}

if (process.argv[2]) {
  const code = fs.readFileSync(process.argv[2], 'utf8');
  runFigma(code)
    .then((r) => {
      console.log('RESULT:', JSON.stringify(r.result, null, 2));
      if (r.logs && r.logs.length) console.log('LOGS:', r.logs.join('\n'));
    })
    .catch((err) => {
      console.error('ERROR:', err);
      process.exit(1);
    });
}
