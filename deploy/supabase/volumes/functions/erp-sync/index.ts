// Sahara Bazaar: pulls daily data from the ERP (eFacto) API using the saved settings and
// stores it through the same api_erp_import_products function the CSV import uses.
// The caller must be a logged-in Owner/Manager (checked by the database functions).
const cors = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
};
const FIELDS = ['product_code','product_name','category','qty_sold','sales_amt','cost_amt','gst_out','qty_purchased','purchase_amt','gst_in','closing_qty','closing_value'];
const NUM = new Set(FIELDS.slice(3));
const getPath = (o: any, p: string) => (p ? p.split('.').reduce((a, k) => (a == null ? a : a[k]), o) : o);
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), { status: s, headers: { ...cors, 'Content-Type': 'application/json' } });
const isoOk = (d: unknown) => typeof d === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(d);

Deno.serve(async (req: Request) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: cors });
  try {
    const { token, from, to } = await req.json();
    if (!token || !isoOk(from) || !isoOk(to)) return json({ ok: false, error: 'token, from, to (YYYY-MM-DD) required' }, 400);
    const base = Deno.env.get('SUPABASE_URL')!, anon = Deno.env.get('SUPABASE_ANON_KEY')!;
    const rpc = async (fn: string, args: Record<string, unknown>) => {
      const r = await fetch(`${base}/rest/v1/rpc/${fn}`, {
        method: 'POST',
        headers: { apikey: anon, Authorization: `Bearer ${anon}`, 'Content-Type': 'application/json' },
        body: JSON.stringify({ p_token: token, ...args }),
      });
      const t = await r.text();
      if (!r.ok) throw new Error(t.includes('FORBIDDEN') ? 'FORBIDDEN' : t.includes('SESSION_INVALID') ? 'SESSION_INVALID' : t.slice(0, 300));
      return JSON.parse(t);
    };

    const cfg = await rpc('api_erp_get_config', {});
    if (!cfg.base_url || !cfg.daily_path) return json({ ok: false, error: 'ERP API settings are not filled yet (base_url / daily_path).' }, 400);
    if (!/^https:\/\//i.test(cfg.base_url)) return json({ ok: false, error: 'base_url must start with https://' }, 400);
    const secret = Deno.env.get('ERP_API_KEY');
    if (cfg.auth_header && !secret) return json({ ok: false, error: 'Edge Function secret ERP_API_KEY is not set.' }, 400);

    const days: string[] = [];
    for (let d = new Date(from + 'T00:00:00Z'); d <= new Date(to + 'T00:00:00Z') && days.length < 32; d.setUTCDate(d.getUTCDate() + 1)) days.push(d.toISOString().slice(0, 10));
    if (!days.length) return json({ ok: false, error: 'empty date range' }, 400);

    const map: Record<string, string> = cfg.field_map || {};
    const results: any[] = [];
    for (const day of days) {
      try {
        const u = new URL(cfg.base_url.replace(/\/$/, '') + '/' + String(cfg.daily_path).replace(/^\//, '').replace('{date}', day));
        if (cfg.date_param && !String(cfg.daily_path).includes('{date}')) u.searchParams.set(cfg.date_param, day);
        const headers: Record<string, string> = { Accept: 'application/json' };
        if (cfg.auth_header && secret) headers[cfg.auth_header] = (cfg.auth_prefix ?? '') + secret;
        const r = await fetch(u.toString(), { headers });
        const txt = await r.text();
        if (!r.ok) { results.push({ date: day, error: `ERP ने HTTP ${r.status} दिया`, detail: txt.slice(0, 200) }); continue; }
        const j = JSON.parse(txt);
        let rows = getPath(j, cfg.rows_path || '');
        if (!Array.isArray(rows)) rows = Array.isArray(j) ? j : (j.data ?? j.rows ?? j.items ?? []);
        if (!Array.isArray(rows)) { results.push({ date: day, error: 'पंक्तियों की लिस्ट नहीं मिली — rows_path जाँचें' }); continue; }
        const out = rows.map((row: any) => {
          const o: Record<string, unknown> = { date: day };
          for (const f of FIELDS) {
            const src = map[f] || f; let v = row?.[src];
            if (v === undefined || v === null || v === '') continue;
            if (NUM.has(f)) { v = Number(String(v).replace(/,/g, '')); if (Number.isNaN(v)) continue; }
            o[f] = v;
          }
          return o;
        }).filter((o: any) => o.product_code || o.product_name).map((o: any) => ({ ...o, product_code: o.product_code ?? o.product_name }));
        let imported = 0;
        for (let i = 0; i < out.length; i += 2500) imported += (await rpc('api_erp_import_products', { p_rows: out.slice(i, i + 2500) })).rows;
        results.push({ date: day, fetched: rows.length, imported });
      } catch (e) { results.push({ date: day, error: String((e as Error).message || e).slice(0, 200) }); }
    }
    return json({ ok: results.every((r) => !r.error), results });
  } catch (e) {
    const m = String((e as Error).message || e);
    return json({ ok: false, error: m === 'FORBIDDEN' ? 'सिर्फ़ मालिक/मैनेजर सिंक कर सकते हैं' : m === 'SESSION_INVALID' ? 'फिर से लॉगिन करें' : m }, m === 'FORBIDDEN' ? 403 : 500);
  }
});
