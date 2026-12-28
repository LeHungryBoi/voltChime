/*
 * VC-800 Bench Console — module: knobs.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

// ---------------------------------------------------------------------------
// Rotary selector knob (Interval: 10% / 20% detents) & continuous TTS pots
// ---------------------------------------------------------------------------

const INTERVAL_ANGLE = { 10: -52, 20: 52 };
let intervalAngle = INTERVAL_ANGLE[state.interval];

function setIntervalValue(val, makeSound) {
  if (state.interval === val) {
    // Still snap visual angle cleanly.
    intervalAngle = INTERVAL_ANGLE[val];
    $('#interval-knob').style.setProperty('--rot', `${intervalAngle}deg`);
    return;
  }
  state.interval = val;
  intervalAngle = INTERVAL_ANGLE[val];
  $('#interval-knob').style.setProperty('--rot', `${intervalAngle}deg`);
  $('#interval-readout').textContent = `${val}%`;
  $$('.rot-scale-label').forEach(l => l.classList.toggle('is-active', Number(l.dataset.interval) === val));
  if (makeSound !== false) audio.detent();
  renderBattery();
}

function bindIntervalRotary() {
  const knob = $('#interval-knob');
  setIntervalValue(10, false);
  // Initialize scale legend highlight without clobbering state.
  state.interval = 10;
  $('#interval-readout').textContent = '10%';
  $$('.rot-scale-label').forEach(l => l.classList.toggle('is-active', Number(l.dataset.interval) === 10));

  let drag = null;
  let suppressNextClick = false;

  knob.addEventListener('pointerdown', e => {
    e.preventDefault();
    knob.setPointerCapture(e.pointerId);
    drag = { startY: e.clientY, startX: e.clientX, startAngle: intervalAngle, moved: false };
    knob.classList.add('is-dragging');
  });

  knob.addEventListener('pointermove', e => {
    if (!drag) return;
    const dy = drag.startY - e.clientY;
    const dx = e.clientX - drag.startX;
    if (Math.abs(dy) + Math.abs(dx) > 4) drag.moved = true;
    if (drag.moved) {
      intervalAngle = Math.max(-52, Math.min(52, drag.startAngle + dy * 0.85 + dx * 0.45));
      knob.style.setProperty('--rot', `${intervalAngle.toFixed(1)}deg`);
    }
  });

  const endDrag = () => {
    if (!drag) return;
    knob.classList.remove('is-dragging');
    const wasMoved = drag.moved;
    drag = null;
    if (wasMoved) {
      suppressNextClick = true;
      setIntervalValue(intervalAngle >= 0 ? 20 : 10);
    }
  };
  knob.addEventListener('pointerup', endDrag);
  knob.addEventListener('pointercancel', endDrag);

  // Single source of truth for non-drag activation (mouse click + keyboard Enter/Space).
  knob.addEventListener('click', () => {
    if (suppressNextClick) { suppressNextClick = false; return; }
    setIntervalValue(state.interval === 10 ? 20 : 10);
  });

  knob.addEventListener('wheel', e => {
    e.preventDefault();
    setIntervalValue(e.deltaY > 0 ? 20 : 10);
  }, { passive: false });

  knob.addEventListener('keydown', e => {
    if (e.key === 'ArrowLeft' || e.key === 'ArrowDown') { e.preventDefault(); setIntervalValue(10); }
    if (e.key === 'ArrowRight' || e.key === 'ArrowUp') { e.preventDefault(); setIntervalValue(20); }
  });

  $$('.rot-scale-label').forEach(lbl => {
    lbl.addEventListener('click', () => setIntervalValue(Number(lbl.dataset.interval)));
  });
}

// Continuous potentiometer (TTS speech rate / voice pitch).
function bindPot(kind) {
  const knob = kind === 'rate' ? $('#pot-rate') : $('#pot-pitch');
  const readout = kind === 'rate' ? $('#pot-rate-val') : $('#pot-pitch-val');
  const ticksRoot = $(`.pot-ring[data-pot="${kind}"] .pot-ticks`);

  // 11 engraved tick marks from -135 deg to +135 deg (major at endpoints & center).
  let ticksHtml = '';
  for (let i = 0; i <= 10; i++) {
    const ang = -135 + i * 27;
    const major = i % 5 === 0;
    ticksHtml += `<i class="${major ? 'major' : ''}" style="transform:rotate(${ang}deg)"></i>`;
  }
  ticksRoot.innerHTML = ticksHtml;

  function applyVal(v, clickSound) {
    const clamped = Math.round(Math.max(0.5, Math.min(2.0, v)) * 100) / 100;
    if (clickSound && Math.abs(clamped - state[kind === 'rate' ? 'ttsRate' : 'ttsPitch']) >= 0.05) {
      audio.detent();
    }
    state[kind === 'rate' ? 'ttsRate' : 'ttsPitch'] = clamped;
    const angle = -135 + ((clamped - 0.5) / 1.5) * 270;
    knob.style.setProperty('--rot', `${angle.toFixed(1)}deg`);
    knob.setAttribute('aria-valuenow', clamped.toFixed(2));
    readout.textContent = kind === 'rate' ? `${clamped.toFixed(2)}×` : clamped.toFixed(2);
  }

  applyVal(kind === 'rate' ? state.ttsRate : state.ttsPitch, false);

  let drag = null;
  knob.addEventListener('pointerdown', e => {
    e.preventDefault();
    knob.setPointerCapture(e.pointerId);
    drag = { startY: e.clientY, startVal: kind === 'rate' ? state.ttsRate : state.ttsPitch };
    knob.classList.add('is-dragging');
  });
  knob.addEventListener('pointermove', e => {
    if (!drag) return;
    applyVal(drag.startVal + (drag.startY - e.clientY) * 0.008, true);
  });
  const end = () => { drag = null; knob.classList.remove('is-dragging'); };
  knob.addEventListener('pointerup', end);
  knob.addEventListener('pointercancel', end);

  knob.addEventListener('wheel', e => {
    e.preventDefault();
    applyVal((kind === 'rate' ? state.ttsRate : state.ttsPitch) + (e.deltaY < 0 ? 0.05 : -0.05), true);
  }, { passive: false });

  knob.addEventListener('keydown', e => {
    const cur = kind === 'rate' ? state.ttsRate : state.ttsPitch;
    if (e.key === 'ArrowUp' || e.key === 'ArrowRight') { e.preventDefault(); applyVal(cur + 0.05, true); }
    if (e.key === 'ArrowDown' || e.key === 'ArrowLeft') { e.preventDefault(); applyVal(cur - 0.05, false); }
  });

  return { reset: () => applyVal(1.0, false) };
}
