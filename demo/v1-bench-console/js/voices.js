/*
 * VC-800 Bench Console — module: voices.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

// ---------------------------------------------------------------------------
// Voices bay: mode selector, TTS preview, Audio File bay, Voice Pack rack
// ---------------------------------------------------------------------------

function bindVoicesHeader() {
  bindInterlock('mode-interlock', 'mode', state.outputMode, mode => {
    state.outputMode = mode;
    $('#config-tts').hidden = mode !== 'TTS';
    $('#config-file').hidden = mode !== 'AUDIO_FILE';
    $('#pack-rack').hidden = mode !== 'VOICE_PACK';
    renderBattery();
  });

  bindInterlock('tts-lang-interlock', 'lang', state.ttsLang, lang => {
    state.ttsLang = lang;
    $('#tts-sample-phrase').textContent = lang === 'JA' ? 'バッテリー残量八十パーセント' : 'eighty percent';
    renderBattery();
  });

  const ratePot = bindPot('rate');
  const pitchPot = bindPot('pitch');

  $('#tts-reset-btn').addEventListener('click', () => {
    audio.switchClack(false);
    ratePot.reset();
    pitchPot.reset();
  });

  // Preview voice: uses browser speechSynthesis when available, plus mechanical click.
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
    } catch (e) { /* speech engine optional in demo */ }
  });

  // TTS SETTINGS key: hardware lamp flash feedback (in browser demo no OS activity is opened).
  $('#tts-settings-btn').addEventListener('click', () => {
    audio.switchClack(true);
  });

  // Audio File faceplate
  const fileInput = $('#audio-file-input');
  $('#file-pick-btn').addEventListener('click', () => { audio.keyClick(); fileInput.click(); });
  fileInput.addEventListener('change', () => {
    const f = fileInput.files && fileInput.files[0];
    if (!f) return;
    if (state.customAudio && state.customAudio.url) URL.revokeObjectURL(state.customAudio.url);
    state.customAudio = { label: f.name, url: URL.createObjectURL(f) };
    $('#file-name-label').textContent = f.name;
    audio.switchClack(true);
    renderBattery();
  });

  $('#file-play-btn').addEventListener('click', () => {
    audio.keyClick();
    kickNeedle(170);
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
    renderBattery();
  });

  // Import .ZIP — adds a local faceplate module in demo memory (no disk writes).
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
    renderBattery();
    audio.switchClack(true);
    zipInput.value = '';
  });

  $('#pack-guide-btn').addEventListener('click', () => {
    audio.latch();
    openFormatGuide();
  });
}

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
  const list = $('#pack-list');
  const total = allPacks().length;
  const en = enabledCount();
  $('#pack-enabled-count').textContent = `${String(en).padStart(2, '0')} / ${String(total).padStart(2, '0')}`;

  // Storage total reflects enabled + all pack sizes currently on virtual rack.
  const storageMb = allPacks().reduce((sum, p) => sum + p.sizeMb, 0);
  $('#spec-storage').textContent = `${storageMb.toFixed(1)} MB`;

  list.innerHTML = allPacks().map((pack, idx) => {
    const enabled = state.enabledPacks.has(pack.id);
    const expanded = state.expandedPackId === pack.id;
    const chNum = `CH ${String(idx + 1).padStart(2, '0')}`;
    const takeCount = pack.takes ? pack.takes.length : 0;

    const badges = [
      pack.builtin ? '<span class="id-tag">BUILT-IN</span>' : '<span class="id-tag tag-accent">CUSTOM</span>',
      `<span class="id-tag">${esc(pack.lang)}</span>`,
      takeCount ? `<span class="id-tag">${takeCount} TAKES</span>` : '',
      pack.chgCount ? `<span class="id-tag"><span class="mini-dot"></span>CHG</span>` : '',
      pack.missingCount ? `<span class="id-tag">TTS</span>` : ''
    ].join('');

    const rightKey = pack.builtin
      ? `<span class="lock-socket" aria-hidden="true"><svg><use href="#i-lock"/></svg></span>`
      : `<button class="square-key" data-pack-delete="${esc(pack.id)}" aria-label="Delete ${esc(pack.name)}"><svg><use href="#i-trash"/></svg></button>`;

    return `
      <article class="plate pack-module" data-pack-card="${esc(pack.id)}">
        <div class="pack-face">
          <div class="pack-enable-col">
            <span class="led ${enabled ? 'led-emerald is-on' : ''}"></span>
            <button class="batsw batsw-h ${enabled ? 'is-on' : ''}" role="switch" aria-checked="${enabled}" aria-label="Enable ${esc(pack.name)}" data-pack-enable="${esc(pack.id)}">
              <span class="batsw-arm"><span class="batsw-lever"></span></span>
              <span class="batsw-nut"></span>
            </button>
            <span class="pack-ch-num">${chNum}</span>
          </div>
          <div class="pack-info-col">
            <div class="pack-badge-row">${badges}</div>
            <h3 class="pack-name">${esc(pack.name)}</h3>
            <div class="pack-meta">v${esc(pack.version)} &middot; ${esc(pack.author)} &middot; ${pack.sizeMb.toFixed(2)} MB</div>
          </div>
          <div class="pack-actions-col">
            <button class="square-key" data-pack-expand="${esc(pack.id)}" aria-expanded="${expanded}" aria-label="Toggle clips for ${esc(pack.name)}">${expanded ? '&minus;' : '+'}</button>
            ${rightKey}
          </div>
        </div>
        ${expanded ? renderPackBay(pack) : ''}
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

    const numKeys = pack.takes.map((t, i) => {
      const isSolo = solo === t.id;
      const dim = solo && !isSolo;
      return `<button class="take-num-key ${isSolo ? 'is-solo' : ''} ${dim ? 'is-dimmed' : ''}" style="--tk-color:${takeColor(i)};--tk-glow:${takeColor(i)}66" data-solo-take="${esc(t.id)}" data-pack-id="${esc(pack.id)}" aria-label="Solo take ${i + 1}">${i + 1}<i style="background:${takeColor(i)}"></i></button>`;
    }).join('');

    takeBar = `
      <div class="take-bar">
        <div class="take-num-row">${numKeys}</div>
        <div class="take-bar-spacer"></div>
        <div class="mini-vfd take-current-vfd" id="take-vfd-${esc(pack.id)}">${esc(readout)}</div>
        <div class="rocker-unit">
          <button class="rocker" role="switch" aria-checked="${activeEnabled}" aria-label="Toggle displayed take for every level" data-take-rocker="${esc(pack.id)}">
            <span class="rocker-face"><span class="rocker-lamp"></span><span>I&thinsp;/&thinsp;O</span></span>
          </button>
        </div>
      </div>
    `;
  }

  const keys = STEPS.map(step => {
    let dots = '';
    if (pack.takes) {
      dots = `<span class="take-dots">` + pack.takes.map((t, ti) => {
        const on = !dis.has(`${step}:${t.id}`);
        const muted = solo && solo !== t.id;
        return `<span class="take-dot ${on ? (muted ? 'muted' : 'on') : ''}" style="--tc:${takeColor(ti)}"></span>`;
      }).join('') + `</span>`;
    } else {
      dots = `<span class="take-dots"></span>`;
    }
    return `
      <button class="clip-key" data-clip-pack="${esc(pack.id)}" data-clip-step="${step}" aria-label="Preview ${pack.name} at ${step} percent">
        <span class="clip-top-row"><span class="clip-led"></span><span>${step}</span></span>
        ${dots}
      </button>
    `;
  }).join('');

  const editBtn = pack.takes
    ? `<button class="keycap-btn edit-takes-btn" data-edit-takes="${esc(pack.id)}">EDIT TAKES</button>`
    : '';

  return `<div class="pack-bay">${takeBar}<div class="clip-grid">${keys}</div>${editBtn}</div>`;
}

function flashClipKey(packId, step) {
  const btn = $(`[data-clip-pack="${CSS.escape(packId)}"][data-clip-step="${step}"]`);
  if (!btn) return;
  btn.classList.add('is-playing');
  clearTimeout(btn._t);
  btn._t = setTimeout(() => btn.classList.remove('is-playing'), 480);
}

// Delegated events for dynamically rendered pack modules.
function bindPackRackDelegation() {
  $('#pack-list').addEventListener('click', e => {
    const enableBtn = e.target.closest('[data-pack-enable]');
    if (enableBtn) {
      const id = enableBtn.dataset.packEnable;
      const nextOn = !state.enabledPacks.has(id);
      if (nextOn) state.enabledPacks.add(id); else state.enabledPacks.delete(id);
      audio.switchClack(nextOn);
      renderPackList();
      renderBattery();
      return;
    }

    const expandBtn = e.target.closest('[data-pack-expand]');
    if (expandBtn) {
      const id = expandBtn.dataset.packExpand;
      state.expandedPackId = state.expandedPackId === id ? null : id;
      audio.latch();
      renderPackList();
      return;
    }

    const delBtn = e.target.closest('[data-pack-delete]');
    if (delBtn) {
      const id = delBtn.dataset.packDelete;
      openDeleteConfirm(id);
      return;
    }

    const soloBtn = e.target.closest('[data-solo-take]');
    if (soloBtn) {
      const packId = soloBtn.dataset.packId;
      const tid = soloBtn.dataset.soloTake;
      if (state.soloTake[packId] === tid) {
        delete state.soloTake[packId];
      } else {
        state.soloTake[packId] = tid;
      }
      audio.keyClick();
      renderPackList();
      return;
    }

    const rocker = e.target.closest('[data-take-rocker]');
    if (rocker) {
      const packId = rocker.dataset.takeRocker;
      const pack = allPacks().find(p => p.id === packId);
      if (!pack || !pack.takes) return;
      const solo = state.soloTake[packId];
      const idx = state.selectedTake[packId] != null
        ? state.selectedTake[packId]
        : (solo ? Math.max(0, pack.takes.findIndex(t => t.id === solo)) : 0);
      const t = pack.takes[idx] || pack.takes[0];
      const dis = disabledSet(packId);
      // Determine enabled state across all steps; toggle whole take on/off everywhere.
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

    const clipBtn = e.target.closest('[data-clip-pack]');
    if (clipBtn) {
      const packId = clipBtn.dataset.clipPack;
      const step = Number(clipBtn.dataset.clipStep);
      const pack = allPacks().find(p => p.id === packId);
      previewStep(step);
      flashClipKey(packId, step);
      if (pack && pack.takes) {
        const tIdx = pickPlayableTake(pack, step);
        const vfd = $(`#take-vfd-${CSS.escape(packId)}`);
        if (vfd) {
          const txt = tIdx == null ? 'TTS' : `T${tIdx + 1}`;
          vfd.textContent = txt;
          clearTimeout(vfd._t);
          vfd._t = setTimeout(() => { renderPackList(); }, 1200);
        }
      }
      return;
    }

    const editBtn = e.target.closest('[data-edit-takes]');
    if (editBtn) {
      openTakeEditor(editBtn.dataset.editTakes);
    }
  });
}
