/*
 * Nixie tube readout, pilot lamps, step lens bank, and battery trigger logic.
 *
 * Nixie anatomy per tube (built once, updated surgically so only changed digits
 * ignite):
 *  - 10 stacked wire cathode numerals at slightly different scales simulating
 *    physical stack depth inside the glass envelope. Scale depth order mirrors
 *    real IN-18 cathode stacking rather than numeric order.
 *  - Only the active digit's cathode gets `.lit` (glowing plasma stroke + halo).
 *  - Leading zero suppression: hundreds cathode unlit below 100, tens unlit below
 *    10. Unlit tubes still show their faint wire cathode stack and mesh grid.
 *  - Anode mesh, glass highlights and Bakelite socket sit in separate layers above.
 */
'use strict';

// Depth rank of digits 0..9 in an IN-18 style cathode stack (front-most = 0).
const CATHODE_STACK_ORDER = [6, 7, 5, 8, 4, 3, 9, 0, 2, 1];

const lastRenderedDigits = [null, null, null];
const lastLitFlags = [null, null, null];
const nixieTubeEls = [];

function buildNixieBank() {
  const bank = $('#nixie-bank');
  bank.innerHTML = '';
  for (let pos = 0; pos < 3; pos++) {
    const tube = document.createElement('div');
    tube.className = 'nixie-tube is-lit';
    const cathodes = [];
    for (let d = 0; d <= 9; d++) {
      // Find position of digit d in physical stack order -> scale factor.
      const stackIdx = CATHODE_STACK_ORDER.indexOf(d);
      const scale = (1.05 - stackIdx * 0.018).toFixed(3);
      cathodes.push(`<span style="--cs:${scale}" data-digit="${d}">${d}</span>`);
    }
    tube.innerHTML = `
      <div class="nixie-halo"></div>
      <div class="nixie-glass">
        <div class="nixie-cathodes">${cathodes.join('')}</div>
        <div class="nixie-mesh"></div>
        <div class="nixie-shine"></div>
      </div>
      <div class="nixie-collar"></div>
      <div class="nixie-socket"></div>
    `;
    bank.appendChild(tube);
    nixieTubeEls.push(tube);
  }
}

function renderNixies() {
  const lvl = state.level;
  const digits = [Math.floor(lvl / 100) % 10, Math.floor(lvl / 10) % 10, lvl % 10];
  const litFlags = [lvl >= 100, lvl >= 10, true];

  for (let i = 0; i < 3; i++) {
    const tube = nixieTubeEls[i];
    if (!tube) continue;
    const changed = lastRenderedDigits[i] !== digits[i] || lastLitFlags[i] !== litFlags[i];
    if (!changed) continue;

    tube.querySelectorAll('.nixie-cathodes span').forEach(span => {
      const d = Number(span.dataset.digit);
      span.classList.toggle('lit', litFlags[i] && d === digits[i]);
    });
    tube.classList.toggle('is-lit', litFlags[i]);

    if (lastLitFlags[i] !== null) {
      tube.classList.remove('is-igniting');
      void tube.offsetWidth; // restart ignition keyframe cleanly
      tube.classList.add('is-igniting');
      clearTimeout(tube._igTimer);
      tube._igTimer = setTimeout(() => tube.classList.remove('is-igniting'), 260);
    }

    lastRenderedDigits[i] = digits[i];
    lastLitFlags[i] = litFlags[i];
  }
}

function currentOutputCode() {
  if (state.outputMode === 'TTS') return state.ttsLang === 'JA' ? 'TTS-JA' : 'TTS-EN';
  if (state.outputMode === 'AUDIO_FILE') return state.customAudio ? 'FILE' : 'CHIME';
  const n = enabledCount();
  return n === 0 ? 'TTS-EN' : `PK-${String(n).padStart(2, '0')}`;
}

function nearestStep() {
  return Math.min(100, Math.max(10, Math.round(state.level / 10) * 10));
}

function renderMonitor() {
  renderNixies();

  const serviceAlive = state.monitoring && state.serviceRunning;
  $('#lamp-run').classList.toggle('is-on', serviceAlive);
  $('#lamp-chg').classList.toggle('is-on', state.isCharging);
  $('#lamp-hold').classList.toggle('is-on', state.paused);
  $('#bolt-badge').hidden = !state.isCharging;

  $('#out-code').textContent = currentOutputCode();
  $('#sys-state').textContent = state.paused ? 'PAUSED' : serviceAlive ? 'ACTIVE' : 'STANDBY';

  $$('#lens-bar span').forEach((seg, i) => {
    seg.classList.toggle('lit', state.level >= (i + 1) * 10);
  });

  $$('#step-button-bank .ill-step-btn').forEach(btn => {
    const reached = state.level >= Number(btn.dataset.step);
    btn.classList.toggle('is-lit', reached);
    btn.classList.toggle('is-chg-lit', state.isCharging);
  });

  $('#test-step-tag').textContent = `${nearestStep()}%`;
}

function flashStepButton(step) {
  const btn = $(`#step-button-bank .ill-step-btn[data-step="${step}"]`);
  if (!btn) return;
  btn.classList.add('is-pressed');
  clearTimeout(btn._pt);
  btn._pt = setTimeout(() => btn.classList.remove('is-pressed'), 220);
}

// Manual preview always plays regardless of pause/mute state (mirrors app).
function previewStep(level) {
  audio.keyClick();
  audio.chime(level, state.isCharging);
  flashStepButton(level);
}

// Pure trigger evaluator: passive boundary crossing + direction toggles + 2 min cooldown.
// Never fires on initial state; on multi-step jumps announces boundary closest to `next`.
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
  renderMonitor();
  evaluateAndMaybeAnnounce(prev, clamped);
}

function buildStepBank() {
  $('#step-button-bank').innerHTML = STEPS.map(step => `
    <button class="ill-step-btn" data-step="${step}" aria-label="Preview ${step} percent announcement">
      <span class="isb-bezel"><span class="isb-dome"></span></span>
      <span class="phenolic-label-sm isb-tag">${step}</span>
    </button>
  `).join('');
  $$('#step-button-bank .ill-step-btn').forEach(btn => {
    btn.addEventListener('click', () => previewStep(Number(btn.dataset.step)));
  });
}
