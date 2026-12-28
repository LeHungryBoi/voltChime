/*
 * Field modals: Take Editor (per-level take toggles + isolated scroll sync),
 * Format Guide (technical spec codes only), and Delete confirmation tag.
 */
'use strict';

let takeEditorPackId = null;

function setActiveIndexKey(lvl) {
  $$('#take-index-rail .mm-index-btn').forEach(b => {
    b.classList.toggle('is-active', Number(b.dataset.jumpLevel) === lvl);
  });
}

function renderTakeEditorBody(pack) {
  const dis = disabledSet(pack.id);
  $('#take-index-rail').innerHTML = STEPS.map(s =>
    `<button class="mm-index-btn ${s === 80 ? 'is-active' : ''}" data-jump-level="${s}">${s}</button>`
  ).join('');

  $('#take-level-scroll').innerHTML = STEPS.map((s, idx) => {
    const tiles = pack.takes.map((t, ti) => {
      const off = dis.has(`${s}:${t.id}`);
      return `
        <button class="mm-tile ${off ? 'is-off' : ''}" aria-pressed="${!off}" data-level="${s}" data-tid="${esc(t.id)}" aria-label="${esc(t.label)} at ${s} percent">
          <span class="mm-tile-top"><span class="mm-tile-num">${String(ti + 1).padStart(2, '0')}</span><span class="mm-tile-brick" style="background:${takeColor(ti)}"></span></span>
          <span class="mm-tile-sub">${esc(t.sub || t.label)}</span>
        </button>
      `;
    }).join('');
    return `
      <div class="mm-band ${idx % 2 === 0 ? 'band-a' : 'band-b'}" id="take-band-${s}">
        <div class="mm-band-level">${s}%</div>
        <div class="mm-tiles">${tiles}</div>
      </div>
    `;
  }).join('');

  const scroller = $('#take-level-scroll');
  let scrollTick = false;
  scroller.onscroll = () => {
    if (scrollTick) return;
    scrollTick = true;
    requestAnimationFrame(() => {
      scrollTick = false;
      let best = STEPS[0], bestDist = Infinity;
      STEPS.forEach(s => {
        const b = $(`#take-band-${s}`);
        if (!b) return;
        const d = Math.abs((b.offsetTop - 10) - scroller.scrollTop);
        if (d < bestDist) { bestDist = d; best = s; }
      });
      setActiveIndexKey(best);
    });
  };
}

function openTakeEditor(packId) {
  const pack = allPacks().find(p => p.id === packId);
  if (!pack || !pack.takes) return;
  takeEditorPackId = packId;
  audio.latch();
  $('#take-modal-pack').textContent = pack.name;
  renderTakeEditorBody(pack);
  $('#take-modal').hidden = false;

  $$('#take-level-scroll .mm-tile').forEach(tile => {
    tile.addEventListener('click', () => {
      const level = Number(tile.dataset.level);
      const tid = tile.dataset.tid;
      const dis = disabledSet(packId);
      const tok = `${level}:${tid}`;
      const nowOff = !dis.has(tok);
      if (nowOff) dis.add(tok); else dis.delete(tok);
      tile.classList.toggle('is-off', nowOff);
      tile.setAttribute('aria-pressed', String(!nowOff));
      audio.switchClack(!nowOff);
    });
  });

  $$('#take-index-rail .mm-index-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      audio.keyClick();
      const lvl = Number(btn.dataset.jumpLevel);
      const scroller = $('#take-level-scroll');
      const band = $(`#take-band-${lvl}`);
      if (band) {
        scroller.scrollTo({ top: band.offsetTop - 10, behavior: 'smooth' });
        band.classList.add('band-pulse');
        clearTimeout(band._pt);
        band._pt = setTimeout(() => band.classList.remove('band-pulse'), 900);
      }
      setActiveIndexKey(lvl);
    });
  });
}

function closeTakeEditor() {
  $('#take-modal').hidden = true;
  takeEditorPackId = null;
  renderPackList();
}

function bindModalShell() {
  $('#take-modal-close').addEventListener('click', closeTakeEditor);
  $('#take-modal').addEventListener('click', e => {
    if (e.target === $('#take-modal')) closeTakeEditor();
  });
  document.addEventListener('keydown', e => {
    if (e.key !== 'Escape') return;
    if (!$('#take-modal').hidden) closeTakeEditor();
    ['guide-modal', 'delete-modal'].forEach(id => {
      const m = document.getElementById(id);
      if (m && !m.hidden) m.hidden = true;
    });
  });
}

function ensureAuxModal(id) {
  let m = document.getElementById(id);
  if (!m) {
    m = document.createElement('div');
    m.className = 'modal-scrim';
    m.id = id;
    m.hidden = true;
    document.body.appendChild(m);
    m.addEventListener('click', e => { if (e.target === m) m.hidden = true; });
  }
  return m;
}

function openFormatGuide() {
  const m = ensureAuxModal('guide-modal');
  m.innerHTML = `
    <div class="mil-modal" role="dialog" aria-modal="true" aria-label="VOICE PACK FORMAT" style="height:auto;max-width:620px">
      <div class="mm-head">
        <div><div class="mm-title">VOICE PACK FORMAT</div><div class="mm-sub">SPEC &middot; 50 MB / 400 FILES</div></div>
        <button class="olive-key olive-key-sm" data-aux-close aria-label="Close">&times;</button>
      </div>
      <div class="spec-plate-list">
        <div>/ manifest.json</div>
        <div>/ 0.mp3</div>
        <div>/ 10.mp3 &nbsp;&hellip;&nbsp; 100.mp3</div>
        <div>/ charging/80.mp3</div>
        <div style="margin-top:8px;color:#ffb43b">type: "multi_take"</div>
        <div>takes[] &middot; takes/v1/10.mp3</div>
        <div style="margin-top:8px;color:#b7b096">MP3 &middot; WAV &middot; OGG &middot; M4A &middot; FLAC &middot; AAC</div>
      </div>
      <button class="olive-key key-amber" style="margin-top:14px;width:100%" data-aux-close>CLOSE</button>
    </div>
  `;
  m.hidden = false;
  $$('[data-aux-close]', m).forEach(b => b.addEventListener('click', () => { audio.keyClick(); m.hidden = true; }));
}

function openDeleteConfirm(packId) {
  const pack = allPacks().find(p => p.id === packId);
  if (!pack) return;
  const m = ensureAuxModal('delete-modal');
  m.innerHTML = `
    <div class="mil-modal" role="dialog" aria-modal="true" aria-label="Delete Voice Pack?" style="height:auto;max-width:470px">
      <div class="mm-head">
        <div><div class="mm-title">Delete Voice Pack?</div><div class="mm-sub">${esc(pack.name)}</div></div>
        <button class="olive-key olive-key-sm" data-aux-close aria-label="Cancel">&times;</button>
      </div>
      <div style="display:flex;gap:10px">
        <button class="olive-key" style="flex:1" data-aux-close>Cancel</button>
        <button class="olive-key key-amber" style="flex:1" id="confirm-del-pack">Delete</button>
      </div>
    </div>
  `;
  m.hidden = false;
  $$('[data-aux-close]', m).forEach(b => b.addEventListener('click', () => { m.hidden = true; }));
  $('#confirm-del-pack', m).addEventListener('click', () => {
    state.customPacks = state.customPacks.filter(p => p.id !== packId);
    state.enabledPacks.delete(packId);
    if (state.expandedPackId === packId) state.expandedPackId = null;
    m.hidden = true;
    audio.camClunk(false);
    renderPackList();
    renderMonitor();
  });
}
