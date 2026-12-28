/*
 * VC-800 Bench Console — module: monitor.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

// ---------------------------------------------------------------------------
// Analog moving-coil VU meter spring physics
// ---------------------------------------------------------------------------

const vu = { pos: state.level, vel: 0, raf: 0, lastTs: 0 };
const needleEl = $('#vu-needle');

function buildVuScale() {
  const g = $('#vu-ticks');
  let html = '';
  for (let v = 0; v <= 100; v += 2) {
    const a = (-56 + v * 1.12) * Math.PI / 180;
    const sin = Math.sin(a), cos = Math.cos(a);
    const major = v % 10 === 0;
    const r1 = major ? 127 : 133;
    const r2 = 140;
    html += `<line x1="${(160 + r1 * sin).toFixed(2)}" y1="${(185 - r1 * cos).toFixed(2)}" x2="${(160 + r2 * sin).toFixed(2)}" y2="${(185 - r2 * cos).toFixed(2)}" stroke="${v <= 10 || v >= 85 ? '#c43326' : '#24211a'}" stroke-width="${major ? 2.3 : 1.1}" stroke-linecap="round"/>`;
    if (major) {
      const rx = 160 + 110 * sin, ry = 185 - 110 * cos;
      html += `<text x="${rx.toFixed(1)}" y="${ry.toFixed(1)}" dy="3.5" text-anchor="middle" font-family="JetBrains Mono, monospace" font-weight="700" font-size="10" fill="${v <= 10 || v >= 85 ? '#b52b1f' : '#2a271f'}">${v}</text>`;
    }
  }
  g.innerHTML = html;
}

function ensureVuLoop() {
  if (!vu.raf) {
    vu.lastTs = performance.now();
    vu.raf = requestAnimationFrame(tickVu);
  }
}

function tickVu(ts) {
  const rawDt = Math.min(0.04, Math.max(0.001, (ts - vu.lastTs) / 1000));
  vu.lastTs = ts;
  const sub = 4, dt = rawDt / sub;
  const k = 120, c = 9.2; // underdamped moving-coil spring
  for (let i = 0; i < sub; i++) {
    const acc = -k * (vu.pos - state.level) - c * vu.vel;
    vu.vel += acc * dt;
    vu.pos += vu.vel * dt;
  }
  if (vu.pos < -5) { vu.pos = -5; vu.vel *= -0.4; }
  if (vu.pos > 105) { vu.pos = 105; vu.vel *= -0.4; }
  needleEl.style.transform = `rotate(${(-56 + vu.pos * 1.12).toFixed(2)}deg)`;
  if (Math.abs(vu.pos - state.level) < 0.03 && Math.abs(vu.vel) < 0.08) {
    vu.pos = state.level;
    vu.vel = 0;
    needleEl.style.transform = `rotate(${(-56 + vu.pos * 1.12).toFixed(2)}deg)`;
    vu.raf = 0;
    return;
  }
  vu.raf = requestAnimationFrame(tickVu);
}

function kickNeedle(impulse) {
  vu.vel += impulse;
  ensureVuLoop();
}

// ---------------------------------------------------------------------------
// Monitor bay rendering & domain behavior
// ---------------------------------------------------------------------------

function currentOutputCode() {
  if (state.outputMode === 'TTS') return state.ttsLang === 'JA' ? 'TTS:JA' : 'TTS:EN';
  if (state.outputMode === 'AUDIO_FILE') return state.customAudio ? 'FILE' : 'CHIME';
  const n = enabledCount();
  return n === 0 ? 'TTS:EN' : `PK:${String(n).padStart(2, '0')}`;
}

function nextBoundary() {
  const step = state.interval;
  const lvl = state.level;
  if (state.isCharging && state.announceCharging) {
    return Math.min(100, (Math.floor(lvl / step) + 1) * step);
  }
  if (!state.isCharging && state.announceDischarging) {
    const down = (Math.ceil(lvl / step) - 1) * step;
    return Math.max(10, down);
  }
  return lvl;
}

function renderBattery() {
  const lvl = state.level;
  const full = state.isCharging && lvl >= 100;
  const battState = full ? 'FULL' : state.isCharging ? 'CHARGING' : 'DISCHARGING';
  const sysState = state.paused ? 'PAUSED' : (state.monitoring && state.serviceRunning ? 'ACTIVE' : 'STANDBY');
  const ledColor = full ? 'led-emerald' : state.isCharging ? 'led-amber' : 'led-orange';

  $('#vfd-batt-state').textContent = battState;
  $('#vfd-bolt').hidden = !state.isCharging;
  $('#vfd-level').textContent = String(lvl);
  $('#vfd-output').textContent = currentOutputCode();
  $('#vfd-next').textContent = String(nextBoundary());

  const sysEl = $('#vfd-sys-state');
  sysEl.textContent = sysState;
  sysEl.classList.toggle('is-paused', state.paused);

  $$('#vfd-bargraph span').forEach((seg, i) => {
    seg.classList.toggle('lit', lvl >= (i + 1) * 10);
  });

  const serviceAlive = state.monitoring && state.serviceRunning;
  $('#lamp-service').classList.toggle('is-on', serviceAlive);
  $('#lamp-hold').classList.toggle('is-on', state.paused);
  $('#lamp-bank-svc').classList.toggle('is-on', serviceAlive);
  $('#lamp-dnd-mute').classList.toggle('is-on', state.muteDnd);

  $('#test-now-step').textContent = `${Math.min(100, Math.max(10, Math.round(lvl / 10) * 10))}%`;

  $$('#step-keybank .step-key').forEach(key => {
    const step = Number(key.dataset.step);
    const reached = lvl >= step;
    key.classList.toggle('is-reached', reached);
    const led = $('.led', key);
    led.classList.remove('led-emerald', 'led-amber', 'led-orange', 'is-on');
    if (reached) led.classList.add(ledColor, 'is-on');
  });

  ensureVuLoop();
}

// Manual preview — bypasses pause/mute guards per app contract.
function previewStep(level) {
  audio.keyClick();
  audio.chime(level, state.isCharging);
  kickNeedle(170);
  const vfd = $('#vfd-glass');
  vfd.classList.remove('is-flash');
  void vfd.offsetWidth;
  vfd.classList.add('is-flash');
  flashStepKey(level);
}

function flashStepKey(level) {
  const btn = $(`#step-keybank .step-key[data-step="${level}"]`);
  if (!btn) return;
  btn.classList.add('is-pressed');
  clearTimeout(btn._pressTimer);
  btn._pressTimer = setTimeout(() => btn.classList.remove('is-pressed'), 230);
}

// Pure battery trigger evaluation: boundary crossing + direction toggle + 2 min cooldown.
function evaluateAndMaybeAnnounce(prev, next) {
  if (next === prev) return;
  if (!(state.monitoring && state.serviceRunning) || state.paused) return;
  const goingUp = next > prev;
  if (goingUp && !state.announceCharging) return;
  if (!goingUp && !state.announceDischarging) return;

  const step = state.interval;
  const lo = Math.min(prev, next), hi = Math.max(prev, next);
  const crossed = [];
  for (let b = step; b <= 100; b += step) {
    if (goingUp ? (b > lo && b <= hi) : (b < hi && b >= lo)) crossed.push(b);
  }
  if (!crossed.length) return;

  crossed.sort((a, b) => Math.abs(a - next) - Math.abs(b - next));
  const boundary = crossed[0];
  const now = Date.now();
  if (state.lastFired[boundary] && now - state.lastFired[boundary] < 120000) return;

  state.lastFired[boundary] = now;
  previewStep(boundary);
}

function setBatteryLevel(next) {
  const clamped = Math.min(100, Math.max(1, Math.round(next)));
  const prev = state.level;
  state.level = clamped;
  renderBattery();
  evaluateAndMaybeAnnounce(prev, clamped);
}

function buildStepKeybank() {
  $('#step-keybank').innerHTML = STEPS.map(step => `
    <button class="step-key" data-step="${step}" aria-label="Preview ${step} percent announcement">
      <span class="led"></span>
      <span class="step-key-val">${step}</span>
    </button>
  `).join('');

  $$('#step-keybank .step-key').forEach(btn => {
    btn.addEventListener('click', () => previewStep(Number(btn.dataset.step)));
  });
}

// Generic switch updater for [data-setting] bat toggles.
