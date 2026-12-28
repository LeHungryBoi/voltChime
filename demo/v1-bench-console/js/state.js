/*
 * VC-800 Bench Console — module: state.js
 * Classic script sharing top-level lexical scope with sibling demo scripts.
 * Runs directly from file:// with no bundler or network requests.
 */


const STEPS = window.VC_STEPS;
const TAKE_COLORS = window.VC_TAKE_COLORS;
const GITHUB_URL = 'https://github.com/LeHungryBoi/voltChime';
const audio = window.VCAudio;
const $ = (sel, root) => (root || document).querySelector(sel);
const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));

function esc(s) {
  return String(s).replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

// ---------------------------------------------------------------------------
// State
// ---------------------------------------------------------------------------

const state = {
  tab: 'monitor',
  level: 80,
  isCharging: false,
  monitoring: true,
  serviceRunning: true,
  paused: false,
  announceDischarging: true,
  announceCharging: true,
  interval: 10,
  muteDnd: false,
  autoBoot: true,
  channel: 'MEDIA',
  onlyLocked: false,
  guardMedia: true,
  guardCalls: true,
  guardAlarms: true,
  guardAssistant: true,
  delayNotif: true,
  outputMode: 'VOICE_PACK',
  ttsLang: 'EN',
  ttsRate: 1.0,
  ttsPitch: 1.0,
  appLang: 'en',
  themeMode: 'dark',
  enabledPacks: new Set(['default_en', 'chubby_buddy', 'oby_ja_takes']),
  expandedPackId: 'oby_ja_takes',
  soloTake: {},        // packId -> takeId (solo filter) or undefined (cycle all)
  selectedTake: {},   // packId -> take index controlled by the take-bar rocker
  disabledTakes: {},  // packId -> Set("level:takeId")
  customPacks: [],
  customAudio: null,  // { label, url }
  lastFired: {}       // step -> timestamp (2 min cooldown mirror)
};

const allPacks = () => window.VC_BUILTIN_PACKS.concat(state.customPacks);
const enabledCount = () => Array.from(state.enabledPacks).filter(id => allPacks().some(p => p.id === id)).length;

function disabledSet(packId) {
  if (!state.disabledTakes[packId]) state.disabledTakes[packId] = new Set();
  return state.disabledTakes[packId];
}

function takeColor(idx) {
  return TAKE_COLORS[idx % TAKE_COLORS.length];
}
