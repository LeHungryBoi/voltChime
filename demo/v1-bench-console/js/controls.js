/*
 * VC-800 Bench Console — module: controls.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

function bindBatSwitches() {
  $$('[data-setting]').forEach(btn => {
    syncBatSwitch(btn, !!state[btn.dataset.setting]);
    btn.addEventListener('click', () => {
      const key = btn.dataset.setting;
      state[key] = !state[key];
      $$(`[data-setting="${key}"]`).forEach(b => syncBatSwitch(b, state[key]));
      audio.switchClack(state[key]);
      if (key === 'monitoring') {
        // Self-healing foreground service mirrors master passive monitor switch.
        state.serviceRunning = state.monitoring;
      }
      renderBattery();
    });
  });
}

function syncBatSwitch(btn, on) {
  btn.classList.toggle('is-on', on);
  btn.setAttribute('aria-checked', String(on));
}

// Interlocking pushbutton group helper.
function bindInterlock(containerId, attr, initial, onSelect) {
  const root = document.getElementById(containerId);
  const keys = $$('[data-' + attr + ']', root);
  keys.forEach(k => {
    const selected = k.dataset[attr] === initial;
    k.classList.toggle('is-latched', selected);
    k.setAttribute('aria-pressed', String(selected));
    k.addEventListener('click', () => {
      audio.latch();
      keys.forEach(s => {
        const on = s === k;
        s.classList.toggle('is-latched', on);
        s.setAttribute('aria-pressed', String(on));
      });
      onSelect(k.dataset[attr]);
    });
  });
}

function selectTab(tab) {
  state.tab = tab;
  $$('.fn-key').forEach(k => {
    const on = k.dataset.tab === tab;
    k.classList.toggle('is-latched', on);
    k.setAttribute('aria-pressed', String(on));
  });
  $$('.tab-panel').forEach(p => {
    const on = p.dataset.panel === tab;
    p.hidden = !on;
    p.classList.toggle('is-active', on);
  });
  if (tab === 'monitor') ensureVuLoop();
}
