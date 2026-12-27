/*
 * Web Audio hardware sound engine — fully offline, zero audio asset requests.
 * All AudioContext creation/resume happens inside user-gesture handlers so browser
 * autoplay policies are respected. Every function is guarded so unsupported
 * environments never throw.
 */
(function () {
  'use strict';

  let ctx = null;

  function getCtx() {
    try {
      if (!ctx) {
        const AC = window.AudioContext || window.webkitAudioContext;
        if (!AC) return null;
        ctx = new AC();
      }
      if (ctx.state === 'suspended') ctx.resume();
      return ctx;
    } catch (e) {
      return null;
    }
  }

  // Short filtered noise burst used for switch clacks and key clicks.
  function noiseBurst(ac, when, duration, freq, q, peak) {
    const len = Math.max(1, Math.floor(ac.sampleRate * duration));
    const buf = ac.createBuffer(1, len, ac.sampleRate);
    const data = buf.getChannelData(0);
    for (let i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;

    const src = ac.createBufferSource();
    src.buffer = buf;

    const filter = ac.createBiquadFilter();
    filter.type = 'bandpass';
    filter.frequency.value = freq;
    filter.Q.value = q;

    const gain = ac.createGain();
    gain.gain.setValueAtTime(peak, when);
    gain.gain.exponentialRampToValueAtTime(0.0008, when + duration);

    src.connect(filter).connect(gain).connect(ac.destination);
    src.start(when);
    src.stop(when + duration + 0.01);
  }

  function tone(ac, when, freq, duration, peak, type) {
    const osc = ac.createOscillator();
    const gain = ac.createGain();
    osc.type = type || 'sine';
    osc.frequency.setValueAtTime(freq, when);
    gain.gain.setValueAtTime(0.0001, when);
    gain.gain.linearRampToValueAtTime(peak, when + 0.004);
    gain.gain.exponentialRampToValueAtTime(0.0001, when + duration);
    osc.connect(gain).connect(ac.destination);
    osc.start(when);
    osc.stop(when + duration + 0.02);
  }

  // Struck metal bell partials (fundamental + inharmonic overtones).
  function bellStrike(ac, when, baseFreq, peak) {
    const partials = [
      [1.0, 1.0, 0.85],
      [2.01, 0.42, 0.48],
      [2.76, 0.26, 0.32],
      [4.07, 0.12, 0.18],
      [5.43, 0.06, 0.11]
    ];
    partials.forEach(([ratio, amp, decay]) => {
      tone(ac, when, baseFreq * ratio, decay, peak * amp, 'sine');
    });
  }

  window.VCAudio = {
    // Dual-tone hardware chime; direction flips pitch contour like real annunciators.
    chime: function (level, isCharging) {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime + 0.01;
      // Slight pitch variation by battery step keeps previews distinct yet musical.
      const scaleShift = Math.pow(2, ((level - 60) / 10) * 0.5 / 12);
      const hi = (isCharging ? 587.33 : 659.25) * scaleShift; // D5 / E5
      const lo = (isCharging ? 880.0 : 493.88) * scaleShift;  // A5 / B4
      bellStrike(ac, t, hi, 0.17);
      bellStrike(ac, t + 0.22, lo, 0.18);
      if (level >= 100) bellStrike(ac, t + 0.44, lo * 1.5, 0.16);
    },

    // PBT mechanical key bottom-out click.
    keyClick: function () {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.022, 2400, 1.4, 0.16);
      tone(ac, t, 165, 0.035, 0.11, 'triangle');
    },

    // Heavy metal bat toggle clack.
    switchClack: function (isOn) {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.03, isOn ? 1750 : 1250, 1.8, 0.24);
      tone(ac, t, isOn ? 230 : 165, 0.045, 0.14, 'square');
    },

    // Interlocking piano-key relay latch.
    latch: function () {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.028, 900, 1.2, 0.22);
      noiseBurst(ac, t + 0.028, 0.018, 2100, 2.2, 0.15);
      tone(ac, t, 120, 0.05, 0.13, 'triangle');
    },

    // Rotary selector detent tick.
    detent: function () {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.012, 3600, 3.0, 0.16);
      tone(ac, t, 2900, 0.018, 0.06, 'sine');
    },

    // Mechanical thumbwheel ratchet click.
    ratchet: function () {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.014, 2900, 2.4, 0.2);
      noiseBurst(ac, t + 0.016, 0.01, 4200, 3.0, 0.12);
      tone(ac, t, 420, 0.025, 0.09, 'triangle');
    },

    // Heavy cam-latch metal clunk for plug-in radio modules.
    camClunk: function (closing) {
      const ac = getCtx();
      if (!ac) return;
      const t = ac.currentTime;
      noiseBurst(ac, t, 0.04, closing ? 680 : 950, 1.1, 0.28);
      tone(ac, t, closing ? 95 : 135, 0.08, 0.2, 'sine');
      noiseBurst(ac, t + 0.045, 0.02, 2200, 2.0, 0.14);
    }
  };
})();
