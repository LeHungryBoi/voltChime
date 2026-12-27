/*
 * VC-800 Bench Console — module: main.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

// ---------------------------------------------------------------------------
// Settings bay bindings
// ---------------------------------------------------------------------------

function currentFinish(mode) {
  if (mode === 'system') {
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark';
  }
  return mode;
}

function applyTheme() {
  document.body.dataset.finish = currentFinish(state.themeMode);
}

function bindSettings() {
  bindInterlock('app-lang-interlock', 'applang', state.appLang, v => { state.appLang = v; });
  bindInterlock('theme-interlock', 'theme', state.themeMode, v => {
    state.themeMode = v;
    applyTheme();
    ensureVuLoop();
  });
  bindInterlock('channel-interlock', 'channel', state.channel, v => { state.channel = v; });

  window.addEventListener('resize', () => { if (state.tab === 'monitor') ensureVuLoop(); });

  $('#copy-link-btn').addEventListener('click', () => {
    audio.keyClick();
    try {
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(GITHUB_URL).catch(() => {});
      } else {
        const ta = document.createElement('textarea');
        ta.value = GITHUB_URL;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try { document.execCommand('copy'); } catch (e) {}
        document.body.removeChild(ta);
      }
    } catch (e) {}
    const led = $('#copy-led');
    led.classList.add('is-on');
    clearTimeout(led._t);
    led._t = setTimeout(() => led.classList.remove('is-on'), 1300);
  });
}

// ---------------------------------------------------------------------------
// Global chassis lighting, header navigation, misc hardware easter eggs
// ---------------------------------------------------------------------------

function bindChassisChrome() {
  $$('.fn-key').forEach(btn => {
    btn.addEventListener('click', () => {
      audio.latch();
      selectTab(btn.dataset.tab);
    });
  });

  // Pointer-tracked specular highlight on anodized metal surface.
  const chassis = $('#chassis');
  chassis.addEventListener('pointermove', e => {
    const r = chassis.getBoundingClientRect();
    chassis.style.setProperty('--mx', `${(((e.clientX - r.left) / r.width) * 100).toFixed(1)}%`);
    chassis.style.setProperty('--my', `${(((e.clientY - r.top) / r.height) * 100).toFixed(1)}%`);
  });

  // Simulated DC IN switch: flips battery between charging and discharging.
  const dcToggle = $('#sim-charge-toggle');
  dcToggle.addEventListener('click', () => {
    state.isCharging = !state.isCharging;
    dcToggle.setAttribute('aria-checked', String(state.isCharging));
    audio.switchClack(state.isCharging);
    renderBattery();
  });

  // Meter zero trimmer screw: jogs simulated battery down by current interval (wraps 100).
  // Holding Shift jogs upward instead. Triggers real boundary-crossing logic when unpaused.
  const trimmer = $('#trimmer-btn');
  let trimAngle = 0;
  trimmer.addEventListener('click', e => {
    trimAngle += 95;
    trimmer.style.transform = `rotate(${trimAngle}deg)`;
    audio.keyClick();
    if (e.shiftKey) {
      setBatteryLevel(Math.min(100, state.level + state.interval));
    } else {
      setBatteryLevel(state.level <= 10 ? 100 : state.level - state.interval);
    }
  });
}

// ---------------------------------------------------------------------------
// Boot
// ---------------------------------------------------------------------------

buildVuScale();
buildStepKeybank();
bindBatSwitches();
bindChassisChrome();
bindIntervalRotary();
bindVoicesHeader();
bindPackRackDelegation();
bindModalShell();
bindSettings();
renderPackList();
renderBattery();
selectTab('monitor');
