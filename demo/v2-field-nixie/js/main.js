/*
 * AN/VC-7 main assembly: settings bindings, CARC paint finish switching, Monitor
 * jog/test/DC-IN controls, chassis lighting sheen, and boot sequence.
 */
'use strict';

function applyPaint() {
  // System = olive drab CARC; Light = desert tan CARC; Dark = night black CARC.
  const map = { system: 'olive', light: 'tan', dark: 'black' };
  document.body.dataset.paint = map[state.paintMode] || 'olive';
}

function bindSettings() {
  bindPushGroup('app-lang-btns', 'applang', v => { state.appLang = v; });
  bindPushGroup('paint-btns', 'paint-opt', v => {
    state.paintMode = v;
    applyPaint();
  });
  bindPushGroup('channel-btns', 'channel', v => { state.channel = v; });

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

function bindMonitorControls() {
  // Mushroom TEST button: momentary press animation + preview of nearest 10% step.
  const mushroom = $('#test-mushroom');
  mushroom.addEventListener('click', () => {
    mushroom.classList.add('is-pressed');
    previewStep(nearestStep());
    setTimeout(() => mushroom.classList.remove('is-pressed'), 200);
  });

  // Battery jog keys (- / +): single click steps +/-1%; holding Shift steps by interval.
  // Uses the real boundary-crossing evaluator (cooldown + direction + pause guards).
  $('#jog-minus').addEventListener('click', e => {
    setBatteryLevel(state.level - (e.shiftKey ? state.interval : 1));
  });
  $('#jog-plus').addEventListener('click', e => {
    setBatteryLevel(state.level + (e.shiftKey ? state.interval : 1));
  });

  // DC IN bat toggle simulates external charger attach/detach.
  const dc = $('#dc-in-toggle');
  dc.addEventListener('click', () => {
    state.isCharging = !state.isCharging;
    syncToggle(dc, state.isCharging);
    audio.switchClack(state.isCharging);
    renderMonitor();
  });
}

function bindChassisChrome() {
  const chassis = $('#chassis');
  chassis.addEventListener('pointermove', e => {
    const r = chassis.getBoundingClientRect();
    chassis.style.setProperty('--mx', `${(((e.clientX - r.left) / r.width) * 100).toFixed(1)}%`);
    chassis.style.setProperty('--my', `${(((e.clientY - r.top) / r.height) * 100).toFixed(1)}%`);
  });
}

// Boot
buildNixieBank();
buildStepBank();
bindBatSwitches();
bindGuardedPause();
bindThumbwheel();
bindModeRotary();
bindVoicesExtras();
bindPackModuleEvents();
bindModalShell();
bindKeypad();
bindSettings();
bindMonitorControls();
bindChassisChrome();
renderPackList();
renderMonitor();
selectTab('monitor');
