// CSV feed for Google Sheets IMPORTDATA. Auth: secret ?key= checked inside public.sheet_feed.
const TABS = new Set(['attendance','tasks','sales','purchase','stock','field','agent','email','whatsapp']);
Deno.serve(async (req) => {
  const u = new URL(req.url);
  const key = u.searchParams.get('key') || '';
  const tab = u.searchParams.get('tab') || '';
  if (!TABS.has(tab) || key.length < 20) return new Response('bad request', {status: 400});
  const r = await fetch(Deno.env.get('SUPABASE_URL') + '/rest/v1/rpc/sheet_feed', {
    method: 'POST',
    headers: {'Content-Type': 'application/json', 'apikey': Deno.env.get('SUPABASE_SERVICE_ROLE_KEY'), 'Authorization': 'Bearer ' + Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')},
    body: JSON.stringify({p_key: key, p_tab: tab})
  });
  if (!r.ok) return new Response(r.status === 400 || r.status === 403 ? 'forbidden' : 'error', {status: r.status === 400 ? 403 : 500});
  const csv = await r.json();
  return new Response(csv, {headers: {'Content-Type': 'text/csv; charset=utf-8', 'Cache-Control': 'no-store'}});
});
