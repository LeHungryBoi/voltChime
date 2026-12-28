/*
 * VC-800 Bench Console — module: modals.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */

// ---------------------------------------------------------------------------
// Take Editor modal (per-level take enablement)
// ---------------------------------------------------------------------------

let takeEditorPackId = null;

function openTakeEditor(packId) {
  const pack = allPacks().find(p => p.id === packId);
  if (!pack || !pack.takes) return;
  takeEditorPackId = packId;
  audio.latch();
  $('#take-modal-pack').textContent = pack.name;
  renderTakeEditorBody(pack);
  $('#take-modal').hidden = false;

  // Wire per-level tile toggles (in-place update so scroll never jumps).
  $$('#take-level-scroll .take-tile').forEach(tile => {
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

  // Index rail jump + highlight (isolated scroll inside take-level-scroll).
  $$('#take-index-rail .take-index-key').forEach(btn => {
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

function setActiveIndexKey(lvl) {
  $$('#take-index-rail .take-index-key').forEach(b => {
    b.classList.toggle('is-active', Number(b.dataset.jumpLevel) === lvl);
  });
}

function renderTakeEditorBody(pack) {
  const dis = disabledSet(pack.id);
  $('#take-index-rail').innerHTML = STEPS.map(s =>
    `<button class="take-index-key ${s === 80 ? 'is-active' : ''}" data-jump-level="${s}">${s}</button>`
  ).join('');

  $('#take-level-scroll').innerHTML = STEPS.map((s, idx) => {
    const tiles = pack.takes.map((t, ti) => {
      const off = dis.has(`${s}:${t.id}`);
      return `
        <button class="take-tile ${off ? 'is-off' : ''}" aria-pressed="${!off}" data-level="${s}" data-tid="${esc(t.id)}" aria-label="${esc(t.label)} at ${s} percent">
          <span class="take-tile-top"><span class="take-tile-num">${String(ti + 1).padStart(2, '0')}</span><span class="take-tile-brick" style="background:${takeColor(ti)}"></span></span>
          <span class="take-tile-sub">${esc(t.sub || t.label)}</span>
        </button>
      `;
    }).join('');
    return `
      <div class="take-band ${idx % 2 === 0 ? 'band-dark' : 'band-light'}" id="take-band-${s}">
        <div class="take-band-level">${s}%</div>
        <div class="take-tiles">${tiles}</div>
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
    if (e.key === 'Escape') {
      if (!$('#take-modal').hidden) closeTakeEditor();
      const g = $('#guide-modal');
      if (g && !g.hidden) g.hidden = true;
    }
  });
}

// Lightweight spec-plate modals for Format Guide & custom pack delete confirmation.
// Visible copy consists strictly of titles, file identifiers, limits and button labels.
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
    <div class="modal-chassis" role="dialog" aria-modal="true" aria-label="VOICE PACK FORMAT" style="height:auto;max-width:640px">
      <div class="modal-head">
        <div><div class="modal-title">VOICE PACK FORMAT</div><div class="modal-sub">SPEC · 50 MB / 400 FILES</div></div>
        <button class="keycap-btn keycap-sm" data-aux-close aria-label="Close">&times;</button>
      </div>
      <div class="pack-bay" style="font-family:var(--font-mono);font-size:13px;line-height:2;color:#dcd8cc">
        <div>/ manifest.json</div>
        <div>/ 0.mp3</div>
        <div>/ 10.mp3 &nbsp;&hellip;&nbsp; 100.mp3</div>
        <div>/ charging/80.mp3</div>
        <div style="margin-top:10px;color:#ffb43b">type: "multi_take"</div>
        <div>takes[] &middot; takes/v1/10.mp3</div>
        <div style="margin-top:10px;color:#9d998e">MP3 &middot; WAV &middot; OGG &middot; M4A &middot; FLAC &middot; AAC</div>
      </div>
      <button class="keycap-btn keycap-orange full-w" style="margin-top:16px" data-aux-close>CLOSE</button>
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
    <div class="modal-chassis" role="dialog" aria-modal="true" aria-label="Delete Voice Pack?" style="height:auto;max-width:480px">
      <div class="modal-head">
        <div><div class="modal-title">Delete Voice Pack?</div><div class="modal-sub">${esc(pack.name)}</div></div>
        <button class="keycap-btn keycap-sm" data-aux-close aria-label="Cancel">&times;</button>
      </div>
      <div style="display:flex;gap:12px">
        <button class="keycap-btn full-w" data-aux-close>Cancel</button>
        <button class="keycap-btn keycap-orange full-w" id="confirm-del-pack">Delete</button>
      </div>
    </div>
  `;
  m.hidden = false;
  $$('[data-aux-close]', m).forEach(b => b.addEventListener('click', () => m.hidden = true));
  $('#confirm-del-pack', m).addEventListener('click', () => {
    state.customPacks = state.customPacks.filter(p => p.id !== packId);
    state.enabledPacks.delete(packId);
    if (state.expandedPackId === packId) state.expandedPackId = null;
    m.hidden = true;
    audio.switchClack(false);
    renderPackList();
    renderBattery();
  });
}
