/*
 * Physical control controllers: MS bat toggles, safety-guarded pause lid,
 * thumbwheel interval drum, Bakelite rotary mode selector & TTS pots, keypad tabs,
 * and latched hex pushbutton groups.
 */
'use strict';

function syncToggle(btn, on) {
  btn.classList.toggle('is-on', !!on);
  btn.setAttribute('aria-checked', String(!!on));
}

// ---------------------------------------------------------------------------
// MS35058 bat toggles bound via data-setting="<stateKey>"
// ---------------------------------------------------------------------------

function bindBatSwitches() {
  $$('[data-setting]').forEach(btn => {
    const key = btn.dataset.setting;
    syncToggle(btn, state[key]);
    btn.addEventListener('click', () => {
      state[key] = !state[key];
      $$(`[data-setting="${key}"]`).forEach(b => syncToggle(b, state[key]));
      audio.switchClack(state[key]);
      if (key === 'monitoring') {
        // Passive service runs while master monitor is enabled (self-heal mirror).
        state.serviceRunning = state.monitoring;
      }
      renderMonitor();
    });
  });
}

// ---------------------------------------------------------------------------
// Guarded flip-lid PAUSE switch: two-stage mechanical sequence
//   Engage: lid hinges open (-114deg) -> after 200ms inner bat throws ON.
//   Release: inner bat throws OFF immediately -> after 150ms lid swings shut.
// This prevents clicking an exposed unguarded lever and mirrors real guarded gear.
// ---------------------------------------------------------------------------

let guardBusy = false;

function bindGuardedPause() {
  const frame = $('#guarded-pause');
  const innerSwitch = $('#guard-pause-switch');

  frame.classList.toggle('is-open', state.paused);
  syncToggle(innerSwitch, state.paused);

  function trigger() {
    if (guardBusy) return;
    guardBusy = true;
    const nextPaused = !state.paused;

    if (nextPaused) {
      frame.classList.add('is-open');
      audio.latch();
      setTimeout(() => {
        state.paused = true;
        syncToggle(innerSwitch, true);
        audio.switchClack(true);
        renderMonitor();
      }, 200);
      setTimeout(() => { guardBusy = false; }, 380);
    } else {
      state.paused = false;
      syncToggle(innerSwitch, false);
      audio.switchClack(false);
      renderMonitor();
      setTimeout(() => {
        frame.classList.remove('is-open');
        audio.latch();
      }, 150);
      setTimeout(() => { guardBusy = false; }, 380);
    }
  }

  frame.addEventListener('click', trigger);
  $('#pause-label-btn').addEventListener('click', trigger);
}

// ---------------------------------------------------------------------------
// Thumbwheel interval drum: two-detent reel [10, 20] translating Y in 58px steps
// ---------------------------------------------------------------------------

function bindThumbwheel() {
  const reel = $('#tw-reel');
  reel.innerHTML = `
    <span class="tw-digit is-current" data-val="10">10</span>
    <span class="tw-digit" data-val="20">20</span>
  `;

  function applyInterval(val, sound) {
    state.interval = val;
    const idx = val === 20 ? 1 : 0;
    reel.style.transform = `translateY(${-idx * 58}px)`;
    $$('.tw-digit', reel).forEach((el, i) => el.classList.toggle('is-current', i === idx));
    if (sound) audio.ratchet();
    renderMonitor();
  }

  applyInterval(state.interval, false);

  $$('[data-tw]').forEach(btn => {
    btn.addEventListener('click', e => {
      e.stopPropagation();
      applyInterval(state.interval === 10 ? 20 : 10, true);
    });
  });

  $('#tw-window').addEventListener('click', () => {
    applyInterval(state.interval === 10 ? 20 : 10, true);
  });

  let lastWheel = 0;
  $('#interval-thumbwheel').addEventListener('wheel', e => {
    e.preventDefault();
    const now = Date.now();
    if (now - lastWheel < 160) return;
    lastWheel = now;
    applyInterval(state.interval === 10 ? 20 : 10, true);
  }, { passive: false });
}

// ---------------------------------------------------------------------------
// Bakelite 3-position rotary mode selector + phenolic mode tag buttons
// ---------------------------------------------------------------------------

const MODE_ORDER = ['VOICE_PACK', 'TTS', 'AUDIO_FILE'];
const MODE_ANGLE = { VOICE_PACK: -55, TTS: 0, AUDIO_FILE: 55 };

function selectMode(mode) {
  if (!MODE_ORDER.includes(mode)) return;
  state.outputMode = mode;

  const knob = $('#mode-rotary');
  knob.style.setProperty('--rot', `${MODE_ANGLE[mode]}deg`);

  $$('.rot-arc-lbl').forEach(l => l.classList.toggle('is-active', l.dataset.modeOpt === mode));

  $$('[data-mode-tag]').forEach(btn => {
    const on = btn.dataset.modeTag === mode;
    btn.classList.toggle('is-on', on);
    btn.setAttribute('aria-pressed', String(on));
    const lamp = $('.pilot-neon', btn);
    if (lamp) lamp.classList.toggle('is-on', on);
  });

  $('#config-tts').hidden = mode !== 'TTS';
  $('#config-file').hidden = mode !== 'AUDIO_FILE';
  $('#pack-rack').hidden = mode !== 'VOICE_PACK';
  renderMonitor();
}

function bindModeRotary() {
  const knob = $('#mode-rotary');
  let drag = null;
  let suppressNextClick = false;

  knob.addEventListener('pointerdown', e => {
    e.preventDefault();
    knob.setPointerCapture(e.pointerId);
    const r = knob.getBoundingClientRect();
    drag = { cx: r.left + r.width / 2, cy: r.top + r.height / 2, startX: e.clientX, startY: e.clientY, moved: false, angle: MODE_ANGLE[state.outputMode] };
    knob.classList.add('is-dragging');
  });

  knob.addEventListener('pointermove', e => {
    if (!drag) return;
    if (Math.hypot(e.clientX - drag.startX, e.clientY - drag.startY) > 5) drag.moved = true;
    if (drag.moved) {
      // Angle measured clockwise from straight up (0 deg = TTS at top).
      const ang = Math.atan2(e.clientX - drag.cx, -(e.clientY - drag.cy)) * 180 / Math.PI;
      drag.angle = Math.max(-65, Math.min(65, ang));
      knob.style.setProperty('--rot', `${drag.angle.toFixed(1)}deg`);
    }
  });

  const end = () => {
    if (!drag) return;
    const wasMoved = drag.moved;
    const a = drag.angle;
    drag = null;
    knob.classList.remove('is-dragging');
    if (wasMoved) {
      suppressNextClick = true;
      const snapped = a < -27.5 ? 'VOICE_PACK' : a > 27.5 ? 'AUDIO_FILE' : 'TTS';
      audio.latch();
      selectMode(snapped);
    }
  };
  knob.addEventListener('pointerup', end);
  knob.addEventListener('pointercancel', end);

  // Handles both pointer clicks and keyboard Enter/Space activation.
  knob.addEventListener('click', () => {
    if (suppressNextClick) { suppressNextClick = false; return; }
    const nextIdx = (MODE_ORDER.indexOf(state.outputMode) + 1) % MODE_ORDER.length;
    audio.latch();
    selectMode(MODE_ORDER[nextIdx]);
  });

  knob.addEventListener('wheel', e => {
    e.preventDefault();
    const cur = MODE_ORDER.indexOf(state.outputMode);
    const next = Math.max(0, Math.min(MODE_ORDER.length - 1, cur + (e.deltaY > 0 ? 1 : -1)));
    if (next !== cur) {
      audio.latch();
      selectMode(MODE_ORDER[next]);
    }
  }, { passive: false });

  knob.addEventListener('keydown', e => {
    const cur = MODE_ORDER.indexOf(state.outputMode);
    if (e.key === 'ArrowRight' || e.key === 'ArrowUp') {
      e.preventDefault();
      selectMode(MODE_ORDER[Math.min(2, cur + 1)]);
    }
    if (e.key === 'ArrowLeft' || e.key === 'ArrowDown') {
      e.preventDefault();
      selectMode(MODE_ORDER[Math.max(0, cur - 1)]);
    }
  });

  $$('.rot-arc-lbl').forEach(lbl => {
    lbl.addEventListener('click', () => {
      audio.latch();
      selectMode(lbl.dataset.modeOpt);
    });
  });
  $$('[data-mode-tag]').forEach(btn => {
    btn.addEventListener('click', () => {
      audio.latch();
      selectMode(btn.dataset.modeTag);
    });
  });

  selectMode(state.outputMode);
}

// ---------------------------------------------------------------------------
// Bakelite potentiometers for TTS Speech Rate and Voice Pitch (0.5 - 2.0)
// ---------------------------------------------------------------------------

function bindBakPot(kind) {
  const knob = kind === 'rate' ? $('#bak-rate') : $('#bak-pitch');
  const readout = kind === 'rate' ? $('#bak-rate-val') : $('#bak-pitch-val');
  const ticksRoot = $(`[data-ticks="${kind}"]`);
  const stateKey = kind === 'rate' ? 'ttsRate' : 'ttsPitch';

  let html = '';
  for (let i = 0; i <= 10; i++) {
    html += `<i class="${i % 5 === 0 ? 'major' : ''}" style="transform:rotate(${-135 + i * 27}deg)"></i>`;
  }
  ticksRoot.innerHTML = html;

  function applyVal(v, sound) {
    const clamped = Math.round(Math.max(0.5, Math.min(2.0, v)) * 100) / 100;
    if (sound && Math.abs(clamped - state[stateKey]) >= 0.05) audio.detent();
    state[stateKey] = clamped;
    const angle = -135 + ((clamped - 0.5) / 1.5) * 270;
    knob.style.setProperty('--rot', `${angle.toFixed(1)}deg`);
    knob.setAttribute('aria-valuenow', clamped.toFixed(2));
    readout.textContent = kind === 'rate' ? `${clamped.toFixed(2)}×` : clamped.toFixed(2);
  }

  applyVal(state[stateKey], false);

  let drag = null;
  knob.addEventListener('pointerdown', e => {
    e.preventDefault();
    knob.setPointerCapture(e.pointerId);
    drag = { startY: e.clientY, startVal: state[stateKey] };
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
    applyVal(state[stateKey] + (e.deltaY < 0 ? 0.05 : -0.05), true);
  }, { passive: false });

  knob.addEventListener('keydown', e => {
    if (e.key === 'ArrowUp' || e.key === 'ArrowRight') { e.preventDefault(); applyVal(state[stateKey] + 0.05, true); }
    if (e.key === 'ArrowDown' || e.key === 'ArrowLeft') { e.preventDefault(); applyVal(state[stateKey] - 0.05, true); }
  });

  return { reset: () => applyVal(1.0, true) };
}

// ---------------------------------------------------------------------------
// Latched hex pushbutton groups + bottom keypad navigation
// ---------------------------------------------------------------------------

function bindPushGroup(containerId, attr, onSelect) {
  const root = document.getElementById(containerId);
  const dsKey = attr.replace(/-([a-z])/g, (_, c) => c.toUpperCase());
  const keys = $$('[data-' + attr + ']', root);
  keys.forEach(k => {
    k.addEventListener('click', () => {
      audio.latch();
      keys.forEach(s => {
        const on = s === k;
        s.classList.toggle('is-latched', on);
        s.setAttribute('aria-pressed', String(on));
      });
      onSelect(k.dataset[dsKey]);
    });
  });
}

function selectTab(tab) {
  state.tab = tab;
  $$('.keypad-key').forEach(k => {
    const on = k.dataset.tab === tab;
    k.classList.toggle('is-active', on);
    k.setAttribute('aria-pressed', String(on));
  });
  $$('.tab-panel').forEach(p => {
    const on = p.dataset.panel === tab;
    p.hidden = !on;
    p.classList.toggle('is-active', on);
  });
}

function bindKeypad() {
  $$('.keypad-key').forEach(btn => {
    btn.addEventListener('click', () => {
      audio.latch();
      selectTab(btn.dataset.tab);
    });
  });
}
