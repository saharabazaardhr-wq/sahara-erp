// Writes the Control Center app files (from api_dl_get JSON) to the web root,
// repointing the cloud Supabase URL + publishable key to the self-hosted VPS ones.
const fs = require('fs'), path = require('path');
const files = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
const out = process.argv[3];

const OLD_URL = 'https://bthjvebqdfqecgifseeo.supabase.co';
const NEW_URL = process.env.PUBLIC_URL;        // https://sb.saharabazaar.co.in
const OLD_KEY = process.env.OLD_KEY;           // sb_publishable_...
const NEW_KEY = process.env.ANON;              // VPS anon JWT

let n = 0;
for (const [name, content] of Object.entries(files)) {
  if (typeof content !== 'string' || name === 'mojs_b64') continue;
  let c = content.split(OLD_URL).join(NEW_URL);
  if (OLD_KEY) c = c.split(OLD_KEY).join(NEW_KEY);
  const p = path.join(out, name);
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, c);
  n++;
}
console.log('[cc] wrote ' + n + ' files, repointed to ' + NEW_URL);
