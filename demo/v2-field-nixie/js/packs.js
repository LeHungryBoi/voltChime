/*
 * Real built-in VoltChime voice pack catalog (names/authors/versions/take labels
 * mirror app/src/main/assets/voice_packs/*\/manifest.json). Sizes are realistic
 * display values for the demo rack faceplates.
 */
(function () {
  'use strict';

  window.VC_STEPS = [10, 20, 30, 40, 50, 60, 70, 80, 90, 100];

  // Matches TakeColors in app/src/main/java/com/example/ui/theme/Color.kt
  window.VC_TAKE_COLORS = [
    '#FF6A2B', '#FFC43D', '#2ED47A', '#39C6E0', '#5B8CFF',
    '#B07CFF', '#FF6FAE', '#FF5C52', '#B8E335'
  ];

  const obyTakes = [
    { id: 'v1', label: 'V1 · Plain', sub: 'Plain' },
    { id: 'v2', label: 'V2 · Playful', sub: 'Playful' },
    { id: 'v3', label: 'V3 · Ref x3', sub: 'Ref x3' },
    { id: 'v4', label: 'V4 · Seed 42', sub: 'Seed 42' },
    { id: 'v6', label: 'V6 · Style3', sub: 's777' },
    { id: 'v7', label: 'V7 · Style3', sub: 's12345' },
    { id: 'v8', label: 'V8 · Clean3', sub: 's777' },
    { id: 'v9', label: 'V9 · SegPlain', sub: 's22' }
  ];

  const monarchTakes = [
    { id: 'v1_at', label: 'Lively · at X%', sub: 'V1 · at X%' },
    { id: 'v1_no_at', label: 'Lively · X%', sub: 'V1 · X%' },
    { id: 'v2_at', label: 'Flat · at X%', sub: 'V2 · at X%' },
    { id: 'v2_no_at', label: 'Flat · X%', sub: 'V2 · X%' }
  ];

  window.VC_BUILTIN_PACKS = [
    {
      id: 'default_en', name: 'Standard English', author: 'VoltChime', version: '1.1',
      lang: 'EN', builtin: true, sizeMb: 1.84, chgCount: 1, missingCount: 0
    },
    {
      id: 'oby_ja_takes', name: 'OBY (Japanese · Multi-Take)', author: 'VoltChime', version: '1.0',
      lang: 'JA', builtin: true, sizeMb: 4.2, chgCount: 0, missingCount: 0, takes: obyTakes
    },
    {
      id: 'regal_monarch_en_takes', name: 'Regal Monarch (English · Multi-Take)', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 1.73, chgCount: 0, missingCount: 0, takes: monarchTakes
    },
    {
      id: 'chubby_buddy', name: '憨憨胖哥', author: 'VoltChime', version: '1.1',
      lang: 'ZH', builtin: true, sizeMb: 1.62, chgCount: 4, missingCount: 0
    },
    {
      id: 'default_ja', name: '標準日本語', author: 'VoltChime', version: '1.1',
      lang: 'JA', builtin: true, sizeMb: 1.78, chgCount: 1, missingCount: 0
    },
    {
      id: 'regal_monarch_en', name: 'Regal Monarch (Pocket TTS)', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 1.12, chgCount: 0, missingCount: 0
    },
    {
      id: 'xiaomi_en', name: 'Xiaomi TTS (English)', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 0.96, chgCount: 1, missingCount: 0
    },
    {
      id: 'mouthbreather_en', name: 'MouthBreather', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 1.05, chgCount: 0, missingCount: 0
    },
    {
      id: 'oby_kouhu_en', name: 'OBY (English · Cross Synthesis)', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 1.34, chgCount: 0, missingCount: 0
    },
    {
      id: 'toby_ja_takes', name: 'Toby (Japanese · Multi-Take)', author: 'VoltChime', version: '1.0',
      lang: 'JA', builtin: true, sizeMb: 4.1, chgCount: 0, missingCount: 0, takes: obyTakes.map(t => ({ ...t }))
    },
    {
      id: 'toby_kouhu_en', name: 'Toby (English · Cross Synthesis)', author: 'VoltChime', version: '1.0',
      lang: 'EN', builtin: true, sizeMb: 1.29, chgCount: 0, missingCount: 1
    }
  ];
})();
