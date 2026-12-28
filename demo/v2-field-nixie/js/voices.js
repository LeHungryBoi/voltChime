/*
 * Voices bay controllers and plug-in voice pack module rendering.
 * Visible strings are strictly pack names, meta strings, badges, and labels —
 * pack descriptions / behavior prose are intentionally omitted per design brief.
 */
'use strict';

function pickPlayableTake(pack, level) {
  if (!pack.takes) return null;
  const dis = disabledSet(pack.id);
  const solo = state.soloTake[pack.id];
  let pool = pack.takes.map((t, i) => ({ t, i })).filter(({ t }) => !dis.has(`${level}:${t.id}`));
  if (solo) pool = pool.filter(({ t }) => t.id === solo);
  if (!pool.length) return null;
  return pool[Math.floor(Math.random() * pool.length)].i;
}

function renderPackList() {
  const total = allPacks().length;
  const en = enabledCount();
  $('#pack-enabled-count').textContent = `${String(en).padStart(2, '0')} / ${String(total).padStart(2, '0')}`;

  const storageMb = allPacks().reduce((sum, p) => sum + p.sizeMb, 0);
  $('#spec-storage').textContent = `${storageMb.toFixed(1)} MB`;

  $('#pack-list').innerHTML = allPacks().map((pack, idx) => {
    const enabled = state.enabledPacks.has(pack.id);
    const expanded = state.expandedPackId === pack.id;
    const chNum = `CH ${String(idx + 1).padStart(2, '0')}`;
    const takeCount = pack.takes ? pack.takes.length : 0;

    const badges = [
      `<span class="fm-badge ${pack.builtin ? '' : 'hl'}">${pack.builtin ? 'BUILT-IN' : 'CUSTOM'}</span>`,
      `<span class="fm-badge">${esc(pack.lang)}</span>`,
      takeCount ? `<span class="fm-badge">${takeCount} TAKES</span>` : '',
      pack.chgCount ? `<span class="fm-badge hl">CHG</span>` : '',
      pack.missingCount ? `<span class="fm-badge">TTS</span>` : ''
    ].join('');

    const sideBtn = pack.builtin
      ? `<span class="fm-lock-plate" aria-hidden="true"><svg><use href="#i-lock"/></svg></span>`
      : `<button class="fm-square-btn" data-pack-delete="${esc(pack.id)}" aria-label="Delete ${esc(pack.name)}"><svg><use href="#i-trash"/></svg></button>`;

    return `
      <article class="field-module" data-pack-card="${esc(pack.id)}">
        <div class="fm-body">
          <div class="fm-face">
            <div class="fm-latch-col">
              <div class="cam-latch ${enabled ? 'is-latched' : ''}" role="switch" tabindex="0" aria-checked="${enabled}" aria-label="Enable ${esc(pack.name)}" data-pack-latch="${esc(pack.id)}">
                <span class="cam-handle"></span><span class="cam-pivot"></span>
              </div>
              <span class="pilot-neon pilot-green ${enabled ? 'is-on' : ''}"></span>
              <span class="fm-ch">${chNum}</span>
            </div>
            <div class="fm-info">
              <div class="fm-badges">${badges}</div>
              <div class="fm-name-plate">
                <span class="fm-name">${esc(pack.name)}</span>
                <span class="fm-meta">v${esc(pack.version)} &middot; ${esc(pack.author)} &middot; ${pack.sizeMb.toFixed(2)} MB</span>
              </div>
            </div>
            <div class="fm-actions">
              <button class="fm-square-btn" data-pack-expand="${esc(pack.id)}" aria-expanded="${expanded}" aria-label="Toggle clips for ${esc(pack.name)}">${expanded ? '&minus;' : '+'}</button>
              ${sideBtn}
            </div>
          </div>
          ${expanded ? renderPackBay(pack) : ''}
        </div>
      </article>
    `;
  }).join('');
}

function renderPackBay(pack) {
  const dis = disabledSet(pack.id);
  const solo = state.soloTake[pack.id] || null;
  const selIdx = state.selectedTake[pack.id] != null
    ? state.selectedTake[pack.id]
    : (solo && pack.takes ? Math.max(0, pack.takes.findIndex(t => t.id === solo)) : 0);

  let takeBar = '';
  if (pack.takes) {
    const activeTake = pack.takes[selIdx] || pack.takes[0];
    const activeEnabled = STEPS.some(s => !dis.has(`${s}:${activeTake.id}`));
    const readout = solo
      ? `T${pack.takes.findIndex(t => t.id === solo) + 1}`
      : (state.selectedTake[pack.id] != null ? `T${selIdx + 1}` : 'CYCLE');

    const pins = pack.takes.map((t, i) => {
      const isSolo = solo === t.id;
      const cls = isSolo ? 'is-solo' : (solo ? 'is-dim' : '');
      return `<button class="take-pin ${cls}" style="--tc:${takeColor(i)}" data-solo-take="${esc(t.id)}" data-pack-id="${esc(pack.id)}" aria-label="Solo take ${i + 1}">${i + 1}</button>`;
    }).join('');

    takeBar = `
      <div class="take-patch-bar">
        <div class="take-pin-row">${pins}</div>
        <div class="take-bar-flex"></div>
        <div class="take-readout-vfd" id="take-vfd-${esc(pack.id)}">${esc(readout)}</div>
        <button class="ms-toggle ms-toggle-sm ${activeEnabled ? 'is-on' : ''}" role="switch" aria-checked="${activeEnabled}" aria-label="Toggle displayed take for every level" data-take-rocker="${esc(pack.id)}">
          <span class="ms-hex"></span><span class="ms-bushing"></span><span class="ms-bat"></span>
        </button>
      </div>
    `;
  }

  const keys = STEPS.map(step => {
    let dots = '';
    if (pack.takes) {
      dots = `<span class="fm-take-dots">` + pack.takes.map((t, ti) => {
        const on = !dis.has(`${step}:${t.id}`);
        const muted = solo && solo !== t.id;
        return `<span class="fm-dot ${on ? (muted ? 'muted' : 'on') : ''}" style="--tc:${takeColor(ti)}"></span>`;
      }).join('') + `</span>`;
    } else {
      dots = `<span class="fm-take-dots"></span>`;
    }
    return `
      <button class="fm-clip-btn" data-clip-pack="${esc(pack.id)}" data-clip-step="${step}" aria-label="Preview ${esc(pack.name)} at ${step} percent">
        <span>${step}</span>${dots}
      </button>
    `;
  }).join('');

  const editBtn = pack.takes
    ? `<button class="olive-key fm-edit-btn" data-edit-takes="${esc(pack.id)}">EDIT TAKES</button>`
    : '';

  return `<div class="module-bay">${takeBar}<div class="fm-clip-grid">${keys}</div>${editBtn}</div>`;
}

function flashModuleClip(packId, step) {
  const btn = $(`[data-clip-pack="${CSS.escape(packId)}"][data-clip-step="${step}"]`);
  if (!btn) return;
  btn.classList.add('is-playing');
  clearTimeout(btn._t);
  btn._t = setTimeout(() => btn.classList.remove('is-playing'), 480);
}

function togglePackEnabled(packId) {
  const nextOn = !state.enabledPacks.has(packId);
  if (nextOn) state.enabledPacks.add(packId); else state.enabledPacks.delete(packId);
  audio.camClunk(nextOn);
  renderPackList();
  renderMonitor();
}

function bindPackModuleEvents() {
  const list = $('#pack-list');

  // Keyboard support for cam latch role="switch" divs.
  list.addEventListener('keydown', e => {
    const latch = e.target.closest('[data-pack-latch]');
    if (latch && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault();
      togglePackEnabled(latch.dataset.packLatch);
    }
  });

  list.addEventListener('click', e => {
    const latch = e.target.closest('[data-pack-latch]');
    if (latch) {
      togglePackEnabled(latch.dataset.packLatch);
      return;
    }

    const expand = e.target.closest('[data-pack-expand]');
    if (expand) {
      const id = expand.dataset.packExpand;
      state.expandedPackId = state.expandedPackId === id ? null : id;
      audio.latch();
      renderPackList();
      return;
    }

    const del = e.target.closest('[data-pack-delete]');
    if (del) {
      openDeleteConfirm(del.dataset.packDelete);
      return;
    }

    const solo = e.target.closest('[data-solo-take]');
    if (solo) {
      const packId = solo.dataset.packId;
      const tid = solo.dataset.soloTake;
      if (state.soloTake[packId] === tid) delete state.soloTake[packId];
      else state.soloTake[packId] = tid;
      audio.keyClick();
      renderPackList();
      return;
    }

    const rocker = e.target.closest('[data-take-rocker]');
    if (rocker) {
      const packId = rocker.dataset.takeRocker;
      const pack = allPacks().find(p => p.id === packId);
      if (!pack || !pack.takes) return;
      const sId = state.soloTake[packId];
      const idx = state.selectedTake[packId] != null
        ? state.selectedTake[packId]
        : (sId ? Math.max(0, pack.takes.findIndex(t => t.id === sId)) : 0);
      const t = pack.takes[idx] || pack.takes[0];
      const dis = disabledSet(packId);
      const anyDisabled = STEPS.some(s => dis.has(`${s}:${t.id}`));
      STEPS.forEach(s => {
        const tok = `${s}:${t.id}`;
        if (anyDisabled) dis.delete(tok); else dis.add(tok);
      });
      state.selectedTake[packId] = idx;
      audio.switchClack(anyDisabled);
      renderPackList();
      return;
    }

    const clip = e.target.closest('[data-clip-pack]');
    if (clip) {
      const packId = clip.dataset.clipPack;
      const step = Number(clip.dataset.clipStep);
      const pack = allPacks().find(p => p.id === packId);
      previewStep(step);
      flashModuleClip(packId, step);
      if (pack && pack.takes) {
        const tIdx = pickPlayableTake(pack, step);
        const vfd = $(`#take-vfd-${CSS.escape(packId)}`);
        if (vfd) {
          vfd.textContent = tIdx == null ? 'TTS' : `T${tIdx + 1}`;
          clearTimeout(vfd._t);
          vfd._t = setTimeout(() => renderPackList(), 1200);
        }
      }
      return;
    }

    const edit = e.target.closest('[data-edit-takes]');
    if (edit) openTakeEditor(edit.dataset.editTakes);
  });
}

function bindVoicesExtras() {
  bindPushGroup('tts-lang-btns', 'lang', lang => {
    state.ttsLang = lang;
    $('#tts-sample').textContent = lang === 'JA' ? 'バッテリー残量八十パーセント' : 'eighty percent';
    renderMonitor();
  });

  const ratePot = bindBakPot('rate');
  const pitchPot = bindBakPot('pitch');

  $('#tts-reset-btn').addEventListener('click', () => {
    audio.switchClack(false);
    ratePot.reset();
    pitchPot.reset();
  });

  $('#tts-preview-btn').addEventListener('click', () => {
    previewStep(80);
    try {
      if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
        const text = state.ttsLang === 'JA' ? 'バッテリー残量八十パーセント' : 'Battery eighty percent.';
        const u = new SpeechSynthesisUtterance(text);
        u.lang = state.ttsLang === 'JA' ? 'ja-JP' : 'en-US';
        u.rate = state.ttsRate;
        u.pitch = state.ttsPitch;
        setTimeout(() => { try { window.speechSynthesis.speak(u); } catch (e) {} }, 560);
      }
    } catch (e) {}
  });

  $('#tts-settings-btn').addEventListener('click', () => audio.switchClack(true));

  // Audio File bay
  const fileInput = $('#audio-file-input');
  $('#file-pick-btn').addEventListener('click', () => { audio.keyClick(); fileInput.click(); });
  fileInput.addEventListener('change', () => {
    const f = fileInput.files && fileInput.files[0];
    if (!f) return;
    if (state.customAudio && state.customAudio.url) URL.revokeObjectURL(state.customAudio.url);
    state.customAudio = { label: f.name, url: URL.createObjectURL(f) };
    $('#file-name-label').textContent = f.name;
    audio.switchClack(true);
    renderMonitor();
  });

  $('#file-play-btn').addEventListener('click', () => {
    audio.keyClick();
    if (state.customAudio && state.customAudio.url) {
      try {
        const a = new Audio(state.customAudio.url);
        a.play().catch(() => audio.chime(80, state.isCharging));
      } catch (e) { audio.chime(80, state.isCharging); }
    } else {
      audio.chime(80, state.isCharging);
    }
  });

  $('#file-reset-btn').addEventListener('click', () => {
    audio.switchClack(false);
    if (state.customAudio && state.customAudio.url) URL.revokeObjectURL(state.customAudio.url);
    state.customAudio = null;
    $('#file-name-label').textContent = 'Built-in Hardware Chime';
    renderMonitor();
  });

  // Import .ZIP -> in-memory custom module card
  const zipInput = $('#pack-zip-input');
  $('#pack-import-btn').addEventListener('click', () => { audio.keyClick(); zipInput.click(); });
  zipInput.addEventListener('change', () => {
    const f = zipInput.files && zipInput.files[0];
    if (!f) return;
    const baseName = f.name.replace(/\.zip$/i, '').slice(0, 42) || 'Custom Pack';
    const id = 'custom_' + Date.now();
    state.customPacks.push({
      id, name: baseName, author: 'Local Import', version: '1.0', lang: 'EN',
      builtin: false, sizeMb: Math.max(0.1, f.size / 1048576), chgCount: 0, missingCount: 0
    });
    state.enabledPacks.add(id);
    state.expandedPackId = id;
    renderPackList();
    renderMonitor();
    audio.camClunk(true);
    zipInput.value = '';
  });

  $('#pack-guide-btn').addEventListener('click', () => {
    audio.latch();
    openFormatGuide();
  });
}
