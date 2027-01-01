// Procedural Web Audio API synthesizer for Let's Go Pikachu! Anime Edition
class AnimeSoundEngine {
  constructor() {
    this.ctx = null;
    this.muted = false;
    this.bgmTimer = null;
    this.bgmStep = 0;
    this.bgmMode = null; // 'title' | 'overworld' | 'battle' | 'stadium'
  }

  unlock() {
    if (!this.ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (AC) this.ctx = new AC();
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
  }

  setMuted(m) {
    this.muted = m;
    if (m) {
      this.stopBGM();
    } else if (this.bgmMode) {
      const mode = this.bgmMode;
      this.bgmMode = null;
      this.playBGM(mode);
    }
  }

  toggleMute() {
    this.setMuted(!this.muted);
    return this.muted;
  }

  tone(freq, dur, type = 'sine', vol = 0.12, delay = 0, slideTo = null) {
    if (this.muted || !this.ctx) return;
    const now = this.ctx.currentTime + delay;
    const osc = this.ctx.createOscillator();
    const gain = this.ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, now);
    if (slideTo !== null) {
      osc.frequency.exponentialRampToValueAtTime(Math.max(20, slideTo), now + dur);
    }
    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.linearRampToValueAtTime(vol, now + Math.min(0.015, dur * 0.25));
    gain.gain.exponentialRampToValueAtTime(0.0001, now + dur);
    osc.connect(gain);
    gain.connect(this.ctx.destination);
    osc.start(now);
    osc.stop(now + dur + 0.02);
  }

  noise(dur, filterFreq = 1200, filterType = 'bandpass', vol = 0.12, delay = 0, slideToFreq = null) {
    if (this.muted || !this.ctx) return;
    const sr = this.ctx.sampleRate;
    const len = Math.max(1, Math.floor(sr * dur));
    const buf = this.ctx.createBuffer(1, len, sr);
    const data = buf.getChannelData(0);
    for (let i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;
    const src = this.ctx.createBufferSource();
    src.buffer = buf;
    const filter = this.ctx.createBiquadFilter();
    filter.type = filterType;
    const now = this.ctx.currentTime + delay;
    filter.frequency.setValueAtTime(filterFreq, now);
    if (slideToFreq !== null) {
      filter.frequency.exponentialRampToValueAtTime(Math.max(80, slideToFreq), now + dur);
    }
    filter.Q.value = filterType === 'bandpass' ? 1.8 : 0.7;
    const gain = this.ctx.createGain();
    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.linearRampToValueAtTime(vol, now + Math.min(0.02, dur * 0.2));
    gain.gain.exponentialRampToValueAtTime(0.0001, now + dur);
    src.connect(filter);
    filter.connect(gain);
    gain.connect(this.ctx.destination);
    src.start(now);
    src.stop(now + dur + 0.02);
  }

  click() {
    this.unlock();
    this.tone(760, 0.06, 'triangle', 0.09, 0, 1020);
  }

  step() {
    this.tone(180 + Math.random() * 40, 0.04, 'triangle', 0.025, 0, 90);
  }

  pikachuJoy() {
    this.unlock();
    this.tone(880, 0.09, 'sine', 0.11, 0, 1240);
    this.tone(1175, 0.13, 'triangle', 0.1, 0.08, 1568);
  }

  encounter() {
    this.unlock();
    this.noise(0.18, 1800, 'highpass', 0.1, 0, 400);
    const notes = [523, 659, 784, 1046, 988, 1046];
    notes.forEach((n, i) => this.tone(n, 0.09, 'sawtooth', 0.06, i * 0.065));
  }

  heal() {
    this.unlock();
    const notes = [523.25, 659.25, 783.99, 1046.5, 1318.5];
    notes.forEach((n, i) => {
      this.tone(n, 0.22, 'triangle', 0.12, i * 0.13);
      this.tone(n * 2, 0.16, 'sine', 0.05, i * 0.13);
    });
  }

  itemGet() {
    this.unlock();
    [659, 784, 988, 1318].forEach((n, i) => this.tone(n, 0.14, 'triangle', 0.12, i * 0.08));
  }

  attack(type) {
    this.unlock();
    if (type === 'electric') {
      this.noise(0.45, 2800, 'bandpass', 0.16, 0, 900);
      for (let i = 0; i < 6; i++) {
        this.tone(1200 + Math.random() * 1400, 0.06, 'sawtooth', 0.07, i * 0.055, 220);
      }
      this.tone(150, 0.35, 'sawtooth', 0.09, 0.05, 60);
    } else if (type === 'fire') {
      this.noise(0.55, 420, 'lowpass', 0.22, 0, 1400);
      this.noise(0.35, 1600, 'bandpass', 0.12, 0.12, 500);
      this.tone(180, 0.35, 'sawtooth', 0.07, 0, 90);
    } else if (type === 'water') {
      this.noise(0.42, 1100, 'bandpass', 0.16, 0, 2600);
      for (let i = 0; i < 5; i++) {
        this.tone(360 + i * 110, 0.09, 'sine', 0.08, i * 0.06, 780 + i * 80);
      }
    } else if (type === 'grass') {
      for (let i = 0; i < 5; i++) {
        this.noise(0.11, 2400, 'bandpass', 0.11, i * 0.07, 700);
        this.tone(720 - i * 40, 0.08, 'triangle', 0.06, i * 0.07, 1180);
      }
    } else if (type === 'ghost') {
      this.tone(320, 0.45, 'sine', 0.12, 0, 110);
      this.tone(485, 0.42, 'triangle', 0.08, 0.04, 160);
      this.noise(0.32, 600, 'bandpass', 0.1, 0.06, 220);
    } else if (type === 'flying') {
      this.noise(0.38, 1900, 'bandpass', 0.15, 0, 500);
      this.tone(680, 0.22, 'triangle', 0.07, 0, 1450);
    } else {
      // Physical / normal / steel / dragon
      this.noise(0.15, 900, 'lowpass', 0.18, 0, 200);
      this.tone(240, 0.16, 'triangle', 0.15, 0, 68);
      this.tone(920, 0.1, 'sine', 0.07, 0.02, 260);
    }
  }

  hit(superEffective = false) {
    this.tone(superEffective ? 200 : 150, 0.16, 'square', 0.09, 0, 55);
    this.noise(0.12, superEffective ? 1400 : 700, 'lowpass', 0.16, 0, 220);
    if (superEffective) {
      this.tone(660, 0.14, 'triangle', 0.08, 0.06, 990);
    }
  }

  ballThrow() {
    this.unlock();
    this.tone(320, 0.18, 'sine', 0.1, 0, 740);
    this.noise(0.12, 1800, 'highpass', 0.05, 0.02);
  }

  ballWobble() {
    this.tone(260, 0.08, 'triangle', 0.09, 0, 180);
    this.tone(310, 0.08, 'triangle', 0.08, 0.07, 220);
  }

  catchSuccess() {
    const notes = [523.25, 659.25, 783.99, 1046.5, 987.77, 1046.5, 1318.5];
    notes.forEach((n, i) => {
      const t = i < 4 ? i * 0.09 : 0.45 + (i - 4) * 0.12;
      this.tone(n, 0.22, 'triangle', 0.12, t);
    });
  }

  levelUp() {
    [523, 659, 784, 659, 1046, 1318].forEach((n, i) => {
      this.tone(n, 0.16, 'triangle', 0.12, i * 0.085);
    });
  }

  victory() {
    const fanfare = [523, 659, 784, 1046, 784, 1046, 1318, 1568];
    const times = [0, 0.1, 0.2, 0.34, 0.48, 0.6, 0.74, 0.92];
    fanfare.forEach((n, i) => {
      this.tone(n, i === 7 ? 0.48 : 0.14, 'triangle', 0.13, times[i]);
      if (i === 7) this.tone(n / 2, 0.48, 'sine', 0.08, times[i]);
    });
  }

  playBGM(mode) {
    if (this.bgmMode === mode && this.bgmTimer) return;
    this.stopBGM();
    this.bgmMode = mode;
    if (this.muted || !this.ctx) return;

    const melodies = {
      title: { tempo: 240, wave: 'triangle', vol: 0.032, notes: [523, 659, 784, 1046, 880, 784, 659, 587, 523, 659, 784, 988, 1046, 0, 784, 0] },
      overworld: { tempo: 230, wave: 'sine', vol: 0.028, notes: [523, 587, 659, 784, 659, 587, 523, 440, 494, 523, 587, 659, 587, 0, 523, 0] },
      battle: { tempo: 145, wave: 'triangle', vol: 0.034, notes: [330, 392, 440, 392, 330, 294, 330, 440, 494, 440, 392, 330, 392, 440, 523, 494] },
      stadium: { tempo: 132, wave: 'sawtooth', vol: 0.024, notes: [294, 349, 440, 523, 440, 392, 440, 587, 523, 440, 392, 349, 392, 440, 523, 659] },
    };

    const cfg = melodies[mode] || melodies.overworld;
    this.bgmStep = 0;
    this.bgmTimer = setInterval(() => {
      if (this.muted || !this.ctx || this.ctx.state !== 'running') return;
      const n = cfg.notes[this.bgmStep % cfg.notes.length];
      if (n > 0) {
        this.tone(n, cfg.tempo / 1000 * 0.85, cfg.wave, cfg.vol);
        if (this.bgmStep % 4 === 0) {
          this.tone(n / 2, cfg.tempo / 1000 * 1.4, 'sine', cfg.vol * 0.8);
        }
      }
      this.bgmStep++;
    }, cfg.tempo);
  }

  stopBGM() {
    if (this.bgmTimer) {
      clearInterval(this.bgmTimer);
      this.bgmTimer = null;
    }
  }
}

window.Sound = new AnimeSoundEngine();
