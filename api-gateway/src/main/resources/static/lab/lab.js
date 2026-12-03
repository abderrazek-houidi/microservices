/* Achat Test Lab: runs each test scenario through the API Gateway and renders the result. */
'use strict';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const shortId = (id) => String(id || '').replace(/:(\d+)$/, '').split(':').slice(-1)[0].slice(0, 12);

/* ------------------------------------------------------------------ login (gateway security) */
const AUTH_KEY = 'achat-auth';
const storage = {
  get() { try { return sessionStorage.getItem(AUTH_KEY); } catch { return null; } },
  set(v) { try { v ? sessionStorage.setItem(AUTH_KEY, v) : sessionStorage.removeItem(AUTH_KEY); } catch { /* private mode */ } },
};

/** Asks for credentials (write requests need a login on the gateway). Resolves true when entered.
 *  Parallel requests that get a 401 share the same prompt. */
let pendingLogin = null;
function askLogin(failedBefore) {
  if (!pendingLogin) pendingLogin = openLoginDialog(failedBefore).finally(() => { pendingLogin = null; });
  return pendingLogin;
}

function openLoginDialog(failedBefore) {
  const dialog = document.getElementById('login-dialog');
  const form = document.getElementById('login-form');
  document.getElementById('login-error').classList.toggle('hidden', !failedBefore);
  return new Promise((resolve) => {
    const done = (ok) => {
      form.removeEventListener('submit', onSubmit);
      document.getElementById('login-cancel').removeEventListener('click', onCancel);
      dialog.close();
      refreshLoginButton();
      resolve(ok);
    };
    const onSubmit = (e) => {
      e.preventDefault();
      const data = new FormData(form);
      storage.set('Basic ' + btoa(`${data.get('username')}:${data.get('password')}`));
      done(true);
    };
    const onCancel = () => done(false);
    form.addEventListener('submit', onSubmit);
    document.getElementById('login-cancel').addEventListener('click', onCancel);
    dialog.showModal();
    form.password.focus();
  });
}

function refreshLoginButton() {
  const btn = document.getElementById('login-btn');
  const auth = storage.get();
  btn.textContent = auth ? `${atob(auth.slice(6)).split(':')[0]} · log out` : 'Log in';
}

document.getElementById('login-btn').addEventListener('click', async () => {
  if (storage.get()) storage.set(null); else await askLogin(false);
  refreshLoginButton();
});

/* ------------------------------------------------------------------ http */
async function req(method, url, body, retried = false) {
  const t0 = performance.now();
  let status = 0, json = null, text = '', instance = null;
  try {
    const headers = body ? { 'Content-Type': 'application/json' } : {};
    const auth = storage.get();
    if (auth) headers.Authorization = auth;
    const res = await fetch(url, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
    });
    if (res.status === 401 && !retried) {
      // Protected by the gateway: ask for a login once, then replay the request.
      const hadCredentials = !!auth;
      if (hadCredentials) storage.set(null);
      if (await askLogin(hadCredentials)) return req(method, url, body, true);
    }
    status = res.status;
    instance = res.headers.get('X-Instance');
    text = await res.text();
    try { json = text ? JSON.parse(text) : null; } catch { json = null; }
  } catch (e) {
    text = String(e);
  }
  return { method, url, status, ms: Math.round(performance.now() - t0), json, text, instance };
}
const get = (u) => req('GET', u);
const post = (u, b) => req('POST', u, b);
const put = (u, b) => req('PUT', u, b);
const del = (u) => req('DELETE', u);

/* ------------------------------------------------------------------ live panels */
async function refreshInstances() {
  const box = document.getElementById('instances');
  const r = await get('/lab-api/instances');
  if (!Array.isArray(r.json)) { box.innerHTML = '<p class="muted">Gateway not reachable.</p>'; return; }
  box.innerHTML = r.json.map((i) => {
    const s = i.status;
    const cls = s === 'UP' ? 'ok' : s === 'UNREACHABLE' || s === 'DOWN' ? 'bad' : 'warn';
    const db = i.db ? `<span class="state ${i.db === 'UP' ? 'ok' : 'bad'}">DB ${esc(i.db)}</span>` : '';
    return `<div class="tile ${cls}">
      <div class="name">${esc(i.service)}</div>
      <div class="meta" title="${esc(i.instance)}">${esc(i.instance)}</div>
      <div class="row"><span class="state ${cls}">${esc(s)}</span>${db}</div>
    </div>`;
  }).join('') || '<p class="muted">No instance registered yet.</p>';
}

const CB_CLASS = { CLOSED: 'ok', HALF_OPEN: 'warn', OPEN: 'bad', FORCED_OPEN: 'bad', DISABLED: 'info' };
let lastBreakers = [];
async function refreshBreakers() {
  const box = document.getElementById('breakers');
  const r = await get('/lab-api/resilience');
  if (!Array.isArray(r.json)) return;
  lastBreakers = r.json;
  const tiles = [];
  for (const inst of r.json) {
    for (const [name, cb] of Object.entries(inst.circuitBreakers || {})) {
      const cls = CB_CLASS[cb.state] || 'info';
      const rate = cb.failureRate && !String(cb.failureRate).startsWith('-') ? cb.failureRate : 'n/a';
      tiles.push(`<div class="tile ${cls}">
        <div class="name">${esc(inst.service)} &rarr; ${esc(name)}</div>
        <div class="meta" title="${esc(inst.instance)}">${esc(inst.instance)}</div>
        <div class="row"><span class="state ${cls}">${esc(cb.state)}</span>
          <span class="mono">fail ${esc(rate)} &middot; ${esc(cb.bufferedCalls)} calls</span></div>
      </div>`);
    }
    for (const [name, rl] of Object.entries(inst.rateLimiters || {})) {
      tiles.push(`<div class="tile info">
        <div class="name">${esc(inst.service)} &middot; rate limiter ${esc(name)}</div>
        <div class="meta">${esc(inst.instance)}</div>
        <div class="row"><span class="state info">${esc(rl.availablePermissions)} / 5 permits</span>
          <span class="mono">${esc(rl.numberOfWaitingThreads)} waiting</span></div>
      </div>`);
    }
  }
  box.innerHTML = tiles.join('') || '<p class="muted">No circuit breaker yet.</p>';
}

async function liveLoop() {
  for (;;) {
    await Promise.all([refreshInstances(), refreshBreakers()]).catch(() => {});
    await sleep(2000);
  }
}

/* ------------------------------------------------------------------ output helpers */
class Out {
  constructor(el) { this.el = el; this.el.innerHTML = ''; this.logBody = null; this.n = 0; this.maxMs = 1000; }

  html(h) { this.el.insertAdjacentHTML('beforeend', h); return this.el.lastElementChild; }

  step(text, cls = '') { return this.html(`<div class="step ${cls}">${text}</div>`); }

  logTable() {
    const box = this.html(`<div class="scroll"><table class="log">
      <colgroup><col class="c-n"><col class="c-req"><col class="c-status"><col class="c-ms"><col class="c-inst"><col></colgroup>
      <thead><tr><th>#</th><th>Request</th><th>HTTP</th><th>Time</th><th class="inst">Instance</th><th>Result</th></tr></thead>
      <tbody></tbody></table></div>`);
    this.logBody = box.querySelector('tbody');
    return this;
  }

  /** Adds a request to the log table; `note` is the interesting part of the answer. */
  req(r, note = '') {
    if (!this.logBody) this.logTable();
    this.n += 1;
    this.maxMs = Math.max(this.maxMs, r.ms);
    const cls = r.status >= 500 || r.status === 0 ? 's5' : r.status >= 400 ? 's4' : 's2';
    const path = r.url.replace(/^\/api/, '');
    const w = Math.max(2, Math.round((r.ms / Math.max(this.maxMs, 6000)) * 60));
    this.logBody.insertAdjacentHTML('beforeend', `<tr>
      <td class="mono">${this.n}</td>
      <td class="mono" title="${esc(r.method + ' ' + r.url)}">${esc(r.method)} ${esc(path)}</td>
      <td><span class="code ${cls}">${r.status || 'ERR'}</span></td>
      <td><span class="msbar"><i style="width:${w}px"></i><span class="mono">${r.ms} ms</span></span></td>
      <td class="mono inst" title="${esc(r.instance)}">${esc(shortId(r.instance))}</td>
      <td title="${esc(note)}">${esc(note)}</td></tr>`);
    this.logBody.parentElement.parentElement.scrollTop = 1e9;
  }

  bars(title, entries, cls = '') {
    const max = Math.max(1, ...entries.map(([, v]) => v));
    const rows = entries.map(([label, v, c]) => `<div class="bar">
      <span class="label" title="${esc(label)}">${esc(label)}</span>
      <span class="track"><span class="fill ${c || cls}" style="width:${(v / max) * 100}%"></span></span>
      <span class="val">${v}</span></div>`).join('');
    return this.html(`<div class="bars"><div class="bar-title">${esc(title)}</div>${rows}</div>`);
  }

  timeline() {
    const wrap = this.html(`<div><div class="timeline"></div>
      <div class="legend"><span><b style="background:var(--bad)"></b>failing / degraded</span>
      <span><b style="background:var(--warn)"></b>partial</span><span><b style="background:var(--ok)"></b>healthy</span>
      <span>one square = one check (~1 s)</span></div></div>`);
    const line = wrap.querySelector('.timeline');
    return { add: (cls, title) => line.insertAdjacentHTML('beforeend', `<span class="${cls}" title="${esc(title)}"></span>`) };
  }

  result(pass, text) { return this.step(`<span class="result">${pass ? 'PASS' : 'FAIL'}: </span>${esc(text)}`, pass ? 'ok' : 'bad'); }
}

/* ------------------------------------------------------------------ shared scenario helpers */
const PRODUCT = '/api/produits/3'; // product 3 is linked to a stock
const stockNote = (r) => r.json?.stockStatus === 'AVAILABLE'
  ? `stock: ${r.json.stock?.libelleStock} (qty ${r.json.stock?.qte})`
  : r.json?.stockStatus ? `${r.json.stockStatus}: ${r.json.stockMessage || ''}` : (r.json?.detail || r.json?.message || r.text.slice(0, 120));

async function resetChaos() {
  await Promise.all([del('/api/chaos/stock'), del('/api/chaos/product/network')]);
}

/** Clean start: no simulated failure and every circuit breaker CLOSED with empty statistics. */
async function cleanStart(out) {
  await resetChaos();
  const r = await post('/lab-api/circuitbreakers/reset');
  await sleep(1100); // let the rate limiter window (1 s) refill after a previous burst
  out?.step(`Clean start: chaos off, ${(r.json || []).length} circuit breakers reset to CLOSED.`);
}

/** Polls product 3 until its stock comes back (circuit breakers closed again). */
async function waitStockAvailable(out, maxSeconds = 40) {
  const t0 = performance.now();
  for (let i = 0; i < maxSeconds; i++) {
    const r = await get(PRODUCT);
    if (r.json?.stockStatus === 'AVAILABLE') {
      const s = ((performance.now() - t0) / 1000).toFixed(1);
      out?.step(`Back to normal after ${s} s (circuit breaker HALF_OPEN &rarr; CLOSED).`, 'ok');
      return true;
    }
    await sleep(1000);
  }
  out?.step('Did not recover in time.', 'bad');
  return false;
}

async function dockerEnabled() {
  const r = await get('/lab-api/docker');
  return r.json?.enabled === true;
}

async function promStockCallsByInstance() {
  const q = 'sum by (instance) (http_server_requests_seconds_count{application="stock-service",uri="/stocks/{stockId}"})';
  const r = await get('/lab-api/prometheus?query=' + encodeURIComponent(q));
  const m = {};
  for (const x of r.json?.data?.result || []) m[x.metric.instance] = Number(x.value[1]);
  return m;
}

function countBy(list) {
  const m = new Map();
  for (const x of list) m.set(x, (m.get(x) || 0) + 1);
  return [...m.entries()].sort((a, b) => String(a[0]).localeCompare(String(b[0])));
}

const balanced = (entries, total) => entries.length >= 2 && entries.every(([, v]) => v / total >= 0.3);

/* ------------------------------------------------------------------ scenarios */
const SCENARIOS = [
  {
    id: 'baseline', group: 'Communication', title: 'Normal call: gateway → product-service → stock-service (Feign)',
    proves: 'The gateway routes through Eureka; product-service calls stock-service with OpenFeign and returns the stock.',
    async run(out) {
      await resetChaos();
      const r = await get(PRODUCT);
      out.req(r, stockNote(r));
      const pass = r.status === 200 && r.json?.stockStatus === 'AVAILABLE';
      return { pass, summary: pass ? `Product "${r.json.libelleProduit}" returned with its stock from stock-service` : 'Unexpected answer' };
    },
  },
  {
    id: 'loadbalancing', group: 'Load balancing', title: 'Spring Cloud LoadBalancer between replicas',
    proves: 'Requests are spread round robin between the 2 replicas of stock-service, both from the gateway and from product-service through OpenFeign.',
    async run(out) {
      const n = 20;
      out.step(`Sending ${n} requests to each service (X-Instance header tells which replica answered)…`);
      const prod = [], stock = [];
      for (let i = 0; i < n; i++) { prod.push((await get('/api/produits/1')).instance); await sleep(130); }
      for (let i = 0; i < n; i++) { stock.push((await get('/api/stocks/1')).instance); await sleep(60); }
      const p = countBy(prod).map(([k, v]) => [k, v]);
      const s = countBy(stock).map(([k, v]) => [k, v]);
      out.bars(`Gateway → product-service (${p.length} replica)`, p);
      out.bars('Gateway → stock-service', s);
      out.step('Measuring Feign calls product-service → stock-service with Prometheus (waits for 2 scrapes)…');
      await sleep(6000);
      const before = await promStockCallsByInstance();
      for (let i = 0; i < n; i++) { await get(PRODUCT); await sleep(130); }
      await sleep(7000);
      const after = await promStockCallsByInstance();
      const f = Object.keys(after).sort().map((k) => [k, Math.round(after[k] - (before[k] || 0))]).filter(([, v]) => v > 0);
      out.bars('product-service → stock-service (OpenFeign)', f);
      const fTotal = f.reduce((a, [, v]) => a + v, 0);
      const pass = balanced(s, n) && balanced(f, Math.max(fTotal, 1));
      return { pass, summary: `gateway → stock ${s.map(([, v]) => v).join('/')}, Feign → stock ${f.map(([, v]) => v).join('/')} (product-service: ${p.length} replica)` };
    },
  },
  {
    id: 'ratelimiter', group: 'Resilience', title: 'Rate limiter: 5 requests / second',
    proves: 'Resilience4j RateLimiter on GET /produits/{id}: 5 requests per second per instance, extra requests are rejected with HTTP 429.',
    async run(out) {
      out.step('Firing 20 requests at the same time…');
      const rs = await Promise.all(Array.from({ length: 20 }, () => get('/api/produits/1')));
      rs.forEach((r) => out.req(r, r.status === 429 ? 'rejected by rate limiter' : r.json?.libelleProduit || ''));
      const ok = rs.filter((r) => r.status === 200).length;
      const limited = rs.filter((r) => r.status === 429).length;
      out.bars('Responses', [['200 accepted', ok, 'ok'], ['429 rate limited', limited, 'bad']]);
      // A burst can straddle the 1 s refresh and get two windows of permits: what matters is that extra requests are rejected.
      const pass = limited > 0 && ok >= 5;
      return { pass, summary: `${ok} accepted, ${limited} rejected with HTTP 429 (limit 5 / s per instance)` };
    },
  },
  {
    id: 'retry', group: 'Resilience', title: 'Retry: 3 attempts, 500 ms apart',
    proves: 'When stock-service fails, the call is retried 3 times with a 500 ms pause before the fallback answers.',
    async run(out) {
      await cleanStart(out);
      await post('/api/chaos/stock?mode=DOWN');
      out.step('stock-service set to answer 503 (simulated outage).', 'warn');
      const r = await get(PRODUCT);
      out.req(r, stockNote(r));
      await sleep(300);
      const ev = (await get('/lab-api/retry-events?service=product-service&limit=6')).json || [];
      const mine = ev.filter((e) => e.instance === r.instance).slice(-3);
      out.html(`<div class="scroll"><table class="log"><thead><tr><th>Retry event</th><th>Attempt</th><th>Time</th><th>Error</th></tr></thead><tbody>${
        mine.map((e) => `<tr><td><span class="state ${e.type === 'RETRY' ? 'warn' : e.type === 'ERROR' ? 'bad' : 'ok'}">${esc(e.type)}</span></td>
          <td class="mono">${esc(e.numberOfAttempts)}</td><td class="mono">${esc(String(e.creationTime).slice(11, 23))}</td>
          <td title="${esc(e.errorMessage)}">${esc(String(e.errorMessage || '').slice(0, 70))}</td></tr>`).join('')}</tbody></table></div>`);
      await resetChaos();
      await waitStockAvailable(out);
      const types = mine.map((e) => e.type).join(',');
      const pass = r.json?.stockStatus === 'UNAVAILABLE' && types === 'RETRY,RETRY,ERROR' && r.ms >= 900 && r.ms < 3000;
      return { pass, summary: `${types} in ${r.ms} ms, then fallback` };
    },
  },
  {
    id: 'availability', group: 'Failure 1', title: 'Service unavailable → circuit breaker opens',
    proves: 'stock-service is down: retries, then the circuit breaker OPENS and the fallback answers immediately; it closes again by itself.',
    async run(out) {
      await cleanStart(out);
      await post('/api/chaos/stock?mode=DOWN');
      out.step('stock-service down (503 on every replica).', 'warn');
      const rs = [];
      for (let i = 0; i < 6; i++) { const r = await get(PRODUCT); rs.push(r); out.req(r, stockNote(r)); await sleep(250); }
      const opened = rs.some((r) => (r.json?.stockMessage || '').includes('OPEN'));
      const allFallback = rs.every((r) => r.status === 200 && r.json?.stockStatus === 'UNAVAILABLE');
      out.step('stock-service back to normal; waiting for the circuit breakers to close…');
      await resetChaos();
      const recovered = await waitStockAvailable(out);
      const pass = opened && allFallback && recovered;
      return { pass, summary: `${rs.length} fallbacks, circuit ${opened ? 'opened' : 'did not open'}, ${recovered ? 'recovered' : 'not recovered'}` };
    },
  },
  {
    id: 'latency', group: 'Failure 2', title: 'Response time above 5 seconds',
    proves: 'stock-service answers after 6 s: the call is cut at 5 s (Feign read timeout) and the fallback answers.',
    async run(out) {
      await cleanStart(out);
      await post('/api/chaos/stock?mode=SLOW&delayMs=6000');
      out.step('stock-service now answers after 6 seconds.', 'warn');
      const r = await get(PRODUCT);
      out.req(r, stockNote(r));
      await resetChaos();
      await waitStockAvailable(out);
      const pass = r.json?.stockStatus === 'UNAVAILABLE' && (r.json?.stockMessage || '').includes('5 seconds') && r.ms >= 4500 && r.ms < 7500;
      return { pass, summary: `fallback after ${(r.ms / 1000).toFixed(1)} s (${r.json?.stockMessage || r.status})` };
    },
  },
  {
    id: 'corrupt', group: 'Failure 3', title: 'Incorrect / corrupted response',
    proves: 'stock-service returns 200 with invalid data (negative quantity, null id): the response is rejected, retried, then the fallback answers.',
    async run(out) {
      await cleanStart(out);
      await post('/api/chaos/stock?mode=CORRUPT');
      const raw = await get('/api/stocks/2');
      out.req(raw, 'raw answer: ' + raw.text.slice(0, 90));
      const r = await get(PRODUCT);
      out.req(r, stockNote(r));
      await resetChaos();
      await waitStockAvailable(out);
      const pass = r.json?.stockStatus === 'UNAVAILABLE' && (r.json?.stockMessage || '').includes('corrupted');
      return { pass, summary: pass ? 'corrupted data detected by validation, fallback returned' : 'corrupted data not detected' };
    },
  },
  {
    id: 'network', group: 'Failure 4', title: 'Misconfigured URL between services',
    proves: 'A wrong stock-service address is pushed into the configuration (same mechanism as the config server + /actuator/refresh): calls fail, fallback answers, fixing the config heals it without restart.',
    async run(out) {
      await cleanStart(out);
      const c = await post('/api/chaos/product/network?url=' + encodeURIComponent('http://stock-servise'));
      out.step(`Configuration now: <span class="mono">clients.stock-service.url-override = ${esc(c.json?.stockServiceUrl)}</span> (on ${1 + (c.json?.propagatedTo?.length || 0)} instances)`, 'warn');
      const r = await get(PRODUCT);
      out.req(r, stockNote(r));
      await del('/api/chaos/product/network');
      out.step('Configuration restored (lb://stock-service).');
      const recovered = await waitStockAvailable(out);
      const pass = r.json?.stockStatus === 'UNAVAILABLE' && (r.json?.stockMessage || '').includes('No instance') && recovered;
      return { pass, summary: pass ? 'wrong URL handled by fallback, healed after config fix' : 'unexpected behaviour' };
    },
  },
  {
    id: 'cqrs', group: 'CQRS / Axon', title: 'Commands, events, projection and queries',
    proves: 'Commands go to ProductAggregate (business rules), events are stored in Axon Server, the projection updates the MySQL read model, queries read it.',
    async run(out) {
      const api = '/api/cqrs/products';
      const code = 'LAB-' + Math.floor(Math.random() * 1e5);
      const c = await post(api, { code, libelle: 'Lab laptop', prix: 1200, quantite: 10, categorie: 'IT' });
      out.req(c, 'CreateProductCommand → ' + (c.json?.productId || c.text));
      const id = c.json?.productId;
      await sleep(700);
      const q1 = await get(`${api}/${id}`);
      out.req(q1, `GetProductByIdQuery → qty ${q1.json?.quantite}, version ${q1.json?.version}`);
      const s1 = await put(`${api}/${id}/stock`, { delta: -4, reason: 'order' });
      out.req(s1, 'UpdateProductStockCommand (-4)');
      const bad = await put(`${api}/${id}/stock`, { delta: -50, reason: 'too much' });
      out.req(bad, 'rejected by aggregate: ' + (bad.json?.detail || ''));
      const badDel = await del(`${api}/${id}`);
      out.req(badDel, 'DeleteProductCommand rejected: ' + (badDel.json?.detail || ''));
      await sleep(700);
      const q2 = await get(`${api}/${id}`);
      out.req(q2, `read model → qty ${q2.json?.quantite}, version ${q2.json?.version}`);
      const ev = await get(`${api}/${id}/events`);
      out.html(`<div class="scroll"><table class="log"><thead><tr><th>#</th><th>Event (Axon Server event store)</th><th>Payload</th></tr></thead><tbody>${
        (ev.json || []).map((e) => `<tr><td class="mono">${e.sequence}</td><td>${esc(e.type)}</td>
          <td class="mono" title="${esc(JSON.stringify(e.payload))}">${esc(JSON.stringify(e.payload).slice(0, 90))}</td></tr>`).join('')}</tbody></table></div>`);
      await put(`${api}/${id}/stock`, { delta: -6, reason: 'clearance' });
      const d = await del(`${api}/${id}`);
      out.req(d, 'DeleteProductCommand (stock now 0)');
      const pass = c.status === 201 && q1.json?.quantite === 10 && bad.status === 400 && badDel.status === 400
        && q2.json?.quantite === 6 && (ev.json || []).length === 2 && d.status === 204;
      return { pass, summary: `${(ev.json || []).length} events stored, read model updated, 2 invalid commands rejected` };
    },
  },
  {
    id: 'business', group: 'Communication', title: 'Business flow across services (facture → product / fournisseur, reglement → facture)',
    proves: 'Invoice lines are priced by product-service, the supplier is checked in fournisseur-service, payments are checked against the invoice in facture-service.',
    async run(out) {
      const f = await post('/api/facture/add-facture', {
        fournisseurId: 1, detailsFacture: [{ produitId: 1, qteCommandee: 10, pourcentageRemise: 10 }, { produitId: 3, qteCommandee: 2 }],
      });
      out.req(f, `invoice ${f.json?.idFacture}: total ${f.json?.montantFacture} (10×5.5 −10% + 2×25 = 99.5)`);
      const pay1 = await post('/api/reglements', { montantPaye: 60, dateReglement: new Date().toISOString().slice(0, 10), factureId: f.json?.idFacture });
      out.req(pay1, `payment 60 → remaining ${pay1.json?.montantRestant}`);
      const over = await post('/api/reglements', { montantPaye: 100, dateReglement: new Date().toISOString().slice(0, 10), factureId: f.json?.idFacture });
      out.req(over, over.json?.detail || '');
      const pay2 = await post('/api/reglements', { montantPaye: 39.5, dateReglement: new Date().toISOString().slice(0, 10), factureId: f.json?.idFacture });
      out.req(pay2, `payment 39.5 → remaining ${pay2.json?.montantRestant}, paid=${pay2.json?.payee}`);
      const unknown = await post('/api/facture/add-facture', { detailsFacture: [{ produitId: 999, qteCommandee: 1 }] });
      out.req(unknown, unknown.json?.detail || '');
      const pass = f.status === 201 && Math.abs(f.json.montantFacture - 99.5) < 0.01 && pay1.json?.montantRestant === 39.5
        && over.status === 409 && pay2.json?.payee === true && unknown.status === 404;
      return { pass, summary: pass ? 'invoice priced via Feign, over-payment refused, invoice fully paid' : 'unexpected answer' };
    },
  },
  {
    id: 'database', group: 'Failure 5', title: 'Database unavailable, then automatic reconnection',
    proves: 'MySQL is stopped: services answer a clean 503 instead of crashing; when MySQL is back they reconnect by themselves (no restart).',
    docker: true,
    async run(out) {
      if (!(await dockerEnabled())) return { pass: false, summary: 'Docker control disabled: run with docker compose' };
      out.step('Stopping the MySQL container…', 'warn');
      const urls = ['/api/produits', '/api/stocks', '/api/fournisseurs', '/api/facture/retrieve-all-factures'];
      const down = [];
      try {
        const stop = await post('/lab-api/docker/mysql/stop');
        if (stop.status !== 200) throw new Error(stop.json?.error || 'stop failed');
        for (const u of urls) { const r = await get(u); down.push(r); out.req(r, r.json?.detail || r.text.slice(0, 80)); }
      } finally {
        out.step('Starting MySQL again (services are NOT restarted)…');
        const start = await post('/lab-api/docker/mysql/start');
        if (start.status !== 200) out.step('Could not start MySQL: ' + esc(start.json?.error || start.status), 'bad');
      }
      const tl = out.timeline();
      const t0 = performance.now();
      let ok = false;
      for (let i = 0; i < 90 && !ok; i++) {
        const rs = await Promise.all(urls.map(get));
        const good = rs.filter((r) => r.status === 200).length;
        tl.add(good === urls.length ? 'ok' : good === 0 ? 'bad' : 'warn', `${good}/${urls.length} OK`);
        ok = good === urls.length;
        if (!ok) await sleep(1000);
      }
      const s = ((performance.now() - t0) / 1000).toFixed(1);
      out.step(ok ? `All services reconnected ${s} s after MySQL restarted.` : 'Not recovered in time.', ok ? 'ok' : 'bad');
      const pass = down.every((r) => r.status === 503) && ok;
      return { pass, summary: `${down.filter((r) => r.status === 503).length}/${urls.length} clean 503 while down, recovered in ${s} s` };
    },
  },
  {
    id: 'crash', group: 'Self-healing', title: 'Service crash → automatic restart and recovery',
    proves: 'Both stock-service processes are killed: product-service keeps answering (fallback), Docker restarts the containers, they re-register in Eureka and calls succeed again.',
    docker: true,
    async run(out) {
      if (!(await dockerEnabled())) return { pass: false, summary: 'Docker control disabled: run with docker compose' };
      await resetChaos();
      const before = (await get('/lab-api/docker/stock-service')).json || [];
      out.step('Killing the main process of every stock-service container…', 'warn');
      const crash = await post('/lab-api/docker/stock-service/crash');
      if (crash.status !== 200) return { pass: false, summary: 'Docker command failed: ' + (crash.json?.error || crash.status) };
      const tl = out.timeline();
      const t0 = performance.now();
      let sawFailure = false, ok = false;
      for (let i = 0; i < 120 && !ok; i++) {
        const r = await get(PRODUCT);
        const avail = r.json?.stockStatus === 'AVAILABLE';
        tl.add(avail ? 'ok' : 'bad', `${((performance.now() - t0) / 1000).toFixed(0)} s: ${stockNote(r)}`);
        if (!avail) sawFailure = true;
        ok = avail && sawFailure;
        if (!ok) await sleep(1000);
      }
      const s = ((performance.now() - t0) / 1000).toFixed(1);
      const after = (await get('/lab-api/docker/stock-service')).json || [];
      out.bars('Container restart count (before → after)', after.map((c) => {
        const b = before.find((x) => x.name === c.name);
        return [`${c.name} (${b ? b.restartCount : '?'} → ${c.restartCount})`, c.restartCount, 'ok'];
      }));
      out.step(ok ? `Self-healed in ${s} s: product-service never failed, it answered with a fallback meanwhile.` : 'Not recovered in time.', ok ? 'ok' : 'bad');
      return { pass: ok, summary: ok ? `restarted by Docker and recovered in ${s} s` : 'not recovered' };
    },
  },
];

/* ------------------------------------------------------------------ cards */
const cardsEl = document.getElementById('scenarios');
const tpl = document.getElementById('card-template');
const cardOf = {};

for (const sc of SCENARIOS) {
  const node = tpl.content.firstElementChild.cloneNode(true);
  node.querySelector('.group').textContent = sc.group;
  node.querySelector('h3').textContent = sc.title;
  node.querySelector('.proves').textContent = sc.proves + (sc.docker ? ' (stops / starts real containers)' : '');
  node.querySelector('.run').addEventListener('click', () => runScenario(sc));
  cardsEl.appendChild(node);
  cardOf[sc.id] = node;
}

let busy = false;
function setBusy(b) {
  busy = b;
  document.querySelectorAll('button.run, #run-all').forEach((x) => { x.disabled = b; });
}

async function runScenario(sc, { fromRunAll = false } = {}) {
  if (busy && !fromRunAll) return null;
  if (!fromRunAll) setBusy(true);
  const card = cardOf[sc.id];
  const verdict = card.querySelector('.verdict');
  const dur = card.querySelector('.duration');
  const out = new Out(card.querySelector('.output'));
  verdict.className = 'verdict running';
  verdict.textContent = 'running…';
  dur.textContent = '';
  const t0 = performance.now();
  let res;
  try {
    res = await sc.run(out);
  } catch (e) {
    res = { pass: false, summary: 'Error: ' + e };
  }
  const secs = ((performance.now() - t0) / 1000).toFixed(1);
  out.result(res.pass, res.summary);
  verdict.className = 'verdict ' + (res.pass ? 'pass' : 'fail');
  verdict.textContent = res.pass ? 'PASS' : 'FAIL';
  dur.textContent = `${secs} s`;
  if (!fromRunAll) setBusy(false);
  return { ...res, secs };
}

document.getElementById('run-all').addEventListener('click', async () => {
  if (busy) return;
  setBusy(true);
  const panel = document.getElementById('summary');
  const body = panel.querySelector('tbody');
  panel.classList.remove('hidden');
  body.innerHTML = '';
  let passed = 0;
  for (const sc of SCENARIOS) {
    body.insertAdjacentHTML('beforeend', `<tr id="sum-${sc.id}"><td>${esc(sc.title)}</td><td><span class="verdict running">running…</span></td><td></td><td></td></tr>`);
    cardOf[sc.id].scrollIntoView({ behavior: 'smooth', block: 'center' });
    const r = await runScenario(sc, { fromRunAll: true });
    if (r.pass) passed++;
    document.getElementById('sum-' + sc.id).innerHTML = `<td>${esc(sc.title)}</td>
      <td><span class="verdict ${r.pass ? 'pass' : 'fail'}">${r.pass ? 'PASS' : 'FAIL'}</span></td>
      <td>${esc(r.summary)}</td><td class="mono">${r.secs} s</td>`;
  }
  body.insertAdjacentHTML('beforeend', `<tr><td><b>Total</b></td><td colspan="3"><b>${passed} / ${SCENARIOS.length} passed</b></td></tr>`);
  panel.scrollIntoView({ behavior: 'smooth' });
  setBusy(false);
});

/* ------------------------------------------------------------------ start */
refreshLoginButton();
(async () => {
  const d = await get('/lab-api/docker');
  const badge = document.getElementById('docker-badge');
  badge.textContent = d.json?.enabled ? 'container control: on' : 'container control: off';
  badge.className = 'pill ' + (d.json?.enabled ? 'ok' : 'bad');
})();
liveLoop();
