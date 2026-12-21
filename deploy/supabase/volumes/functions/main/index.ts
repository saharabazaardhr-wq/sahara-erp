// Phase 0 placeholder main service for Supabase Edge Runtime.
// Boots with no external imports so the runtime is healthy before any real
// function exists. Phase 2 replaces this with the real router + the 26 functions.
Deno.serve((_req) =>
  new Response(JSON.stringify({ ok: true, phase: 0, service: "edge-runtime" }), {
    headers: { "content-type": "application/json" },
  })
);
