// High-FPS HiDPI Canvas 2D anime VFX & living atmosphere engine
class AnimeVFXEngine {
  constructor() {
    this.particles = [];
    this.effects = [];
    this.ambient = [];
    this.smoke = [];
    this.flashAlpha = 0;
    this.flashColor = '#ffffff';
    this.dimAlpha = 0;
    this.speedLinesAlpha = 0;
    this.confetti = [];
    this.reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    this.seedAmbient();
  }

  seedAmbient() {
    this.ambient = [];
    for (let i = 0; i < 28; i++) {
      this.ambient.push({
        x: Math.random() * 1280,
        y: Math.random() * 720,
        vx: -14 - Math.random() * 20,
        vy: 8 + Math.random() * 16,
        size: 3 + Math.random() * 5,
        rot: Math.random() * Math.PI * 2,
        vrot: (Math.random() - 0.5) * 2.5,
        kind: i % 5 === 0 ? 'spark' : 'petal',
        color: i % 3 === 0 ? '#FFE88A' : (i % 3 === 1 ? '#FFF7E0' : '#FFC4D6'),
        phase: Math.random() * Math.PI * 2,
      });
    }
  }

  triggerFlash(color = '#FFFFFF', alpha = 0.55) {
    // WCAG 2.3.1 safe: single smooth fade-out glow, never rapid strobing
    if (this.reducedMotion) return;
    this.flashColor = color;
    this.flashAlpha = Math.min(0.65, alpha);
  }

  triggerSpeedLines(duration = 0.6) {
    if (this.reducedMotion) return;
    this.speedLinesAlpha = 1;
    this.effects.push({ kind: 'speedlines', t: 0, dur: duration });
  }

  triggerAttack(fx, from, to, color = '#FFD500') {
    if (fx === 'lightning') {
      this.dimAlpha = 0.42;
      this.triggerFlash('#FFF5A8', 0.48);
      this.effects.push({ kind: 'lightning', t: 0, dur: 0.72, to, from });
      this.spawnSparks(to.x, to.y, '#FFE84D', '#FFFFFF', 26, 260);
    } else if (fx === 'flame') {
      this.dimAlpha = 0.25;
      this.effects.push({ kind: 'flame', t: 0, dur: 0.85, from, to });
      this.spawnSparks(to.x, to.y, '#FF8C1A', '#FFF08A', 28, 220);
    } else if (fx === 'water') {
      this.effects.push({ kind: 'water', t: 0, dur: 0.78, from, to });
      this.spawnSparks(to.x, to.y, '#4FD3FF', '#FFFFFF', 26, 230);
    } else if (fx === 'leaf') {
      this.effects.push({ kind: 'leaf', t: 0, dur: 0.8, from, to });
      this.spawnSparks(to.x, to.y, '#52E06B', '#C9FF8C', 22, 200);
    } else if (fx === 'ghost') {
      this.dimAlpha = 0.46;
      this.effects.push({ kind: 'ghost', t: 0, dur: 0.85, from, to });
      this.spawnSparks(to.x, to.y, '#A770FF', '#E2CCFF', 22, 190);
    } else if (fx === 'wind') {
      this.effects.push({ kind: 'wind', t: 0, dur: 0.7, from, to });
      this.spawnSparks(to.x, to.y, '#DFF0FF', '#FFFFFF', 18, 220);
    } else if (fx === 'orb') {
      this.effects.push({ kind: 'orb', t: 0, dur: 0.72, from, to, color });
      this.spawnSparks(to.x, to.y, color, '#FFFFFF', 20, 210);
    } else if (fx === 'slash') {
      this.triggerFlash('#FFFFFF', 0.35);
      this.effects.push({ kind: 'slash', t: 0, dur: 0.56, to, color });
      this.spawnSparks(to.x, to.y, '#FFFFFF', color, 20, 240);
    } else {
      // dash / tackle
      this.effects.push({ kind: 'impact', t: 0, dur: 0.5, to });
      this.spawnSparks(to.x, to.y, '#FFFFFF', '#FFE899', 16, 200);
    }
  }

  triggerHeal(x, y) {
    for (let i = 0; i < 20; i++) {
      this.particles.push({
        x: x + (Math.random() - 0.5) * 90,
        y: y + (Math.random() - 0.5) * 40,
        vx: (Math.random() - 0.5) * 40,
        vy: -55 - Math.random() * 85,
        size: 6 + Math.random() * 6,
        life: 0,
        maxLife: 0.9 + Math.random() * 0.5,
        color: i % 2 === 0 ? '#FF80B5' : '#FFF080',
        kind: i % 2 === 0 ? 'heart' : 'star',
      });
    }
  }

  triggerCatchBurst(x, y, success = true) {
    const col1 = success ? '#FFE14D' : '#FFFFFF';
    const col2 = success ? '#67D8FF' : '#FF7B7B';
    this.spawnSparks(x, y, col1, col2, success ? 34 : 18, success ? 280 : 180);
    if (success) this.triggerFlash('#FFF7C2', 0.4);
  }

  triggerConfetti() {
    const cols = ['#FFD426', '#FF4D6A', '#3FA8FF', '#4BE07A', '#FFFFFF', '#B27BFF'];
    for (let i = 0; i < 90; i++) {
      this.confetti.push({
        x: Math.random() * 1280,
        y: -20 - Math.random() * 240,
        vx: (Math.random() - 0.5) * 90,
        vy: 110 + Math.random() * 140,
        w: 8 + Math.random() * 6,
        h: 12 + Math.random() * 6,
        rot: Math.random() * Math.PI * 2,
        vrot: (Math.random() - 0.5) * 7,
        color: cols[i % cols.length],
        life: 0,
        maxLife: 5.5,
      });
    }
  }

  spawnSparks(x, y, c1, c2, count, speed) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = (0.35 + Math.random() * 0.85) * speed;
      this.particles.push({
        x, y,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd,
        size: 4 + Math.random() * 7,
        life: 0,
        maxLife: 0.42 + Math.random() * 0.35,
        color: i % 2 === 0 ? c1 : c2,
        kind: i % 3 === 0 ? 'star' : 'spark',
      });
    }
  }

  spawnSmoke(x, y) {
    if (this.smoke.length > 16 || this.reducedMotion) return;
    this.smoke.push({
      x: x + (Math.random() - 0.5) * 6,
      y,
      vx: 10 + Math.random() * 8,
      vy: -20 - Math.random() * 12,
      r: 8 + Math.random() * 5,
      life: 0,
      maxLife: 2.6,
    });
  }

  update(dt) {
    this.flashAlpha = Math.max(0, this.flashAlpha - dt * 1.45);
    this.dimAlpha = Math.max(0, this.dimAlpha - dt * 0.72);
    this.speedLinesAlpha = Math.max(0, this.speedLinesAlpha - dt * 1.8);

    if (!this.reducedMotion) {
      for (const a of this.ambient) {
        a.phase += dt * 1.8;
        a.x += (a.vx + Math.sin(a.phase) * 14) * dt;
        a.y += a.vy * dt;
        a.rot += a.vrot * dt;
        if (a.x < -20) a.x = 1300;
        if (a.y > 740) { a.y = -20; a.x = Math.random() * 1280; }
      }
    }

    for (let i = this.smoke.length - 1; i >= 0; i--) {
      const s = this.smoke[i];
      s.life += dt;
      s.x += s.vx * dt;
      s.y += s.vy * dt;
      s.r += dt * 12;
      if (s.life >= s.maxLife) this.smoke.splice(i, 1);
    }

    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i];
      p.life += dt;
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      p.vx *= 0.94;
      p.vy *= 0.94;
      if (p.life >= p.maxLife) this.particles.splice(i, 1);
    }

    for (let i = this.effects.length - 1; i >= 0; i--) {
      this.effects[i].t += dt;
      if (this.effects[i].t >= this.effects[i].dur) this.effects.splice(i, 1);
    }

    for (let i = this.confetti.length - 1; i >= 0; i--) {
      const c = this.confetti[i];
      c.life += dt;
      c.x += (c.vx + Math.sin(c.life * 4) * 32) * dt;
      c.y += c.vy * dt;
      c.rot += c.vrot * dt;
      if (c.life >= c.maxLife || c.y > 760) this.confetti.splice(i, 1);
    }
  }

  render(ctx, scene, timeSec) {
    // 1. Living overworld & title atmosphere
    if (scene === 'overworld') {
      // Shimmering water highlights across the stream
      ctx.save();
      for (let i = 0; i < 14; i++) {
        const sx = (i < 4 ? 140 + i * 65 : 610 + (i - 4) * 65);
        const sy = i < 4 ? 625 + (i % 2) * 18 : 600 + (i % 3) * 16;
        const alpha = 0.25 + 0.35 * Math.sin(timeSec * 3.1 + i * 1.4);
        const w = 14 + 12 * Math.sin(timeSec * 2 + i);
        ctx.fillStyle = `rgba(255,255,255,${alpha.toFixed(2)})`;
        ctx.beginPath();
        ctx.ellipse(sx, sy, w, 2.5, 0, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.restore();

      // Chimney smoke
      for (const s of this.smoke) {
        const a = (1 - s.life / s.maxLife) * 0.42;
        ctx.fillStyle = `rgba(255,252,245,${a.toFixed(3)})`;
        ctx.beginPath();
        ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    // 2. Dim backdrop during big anime moves
    if (this.dimAlpha > 0.01) {
      ctx.fillStyle = `rgba(14, 18, 38, ${this.dimAlpha.toFixed(3)})`;
      ctx.fillRect(0, 0, 1280, 720);
    }

    // 3. Drifting sunlit petals / sparkles
    for (const a of this.ambient) {
      ctx.save();
      ctx.translate(a.x, a.y);
      ctx.rotate(a.rot);
      ctx.globalAlpha = a.kind === 'spark' ? 0.45 + 0.35 * Math.sin(a.phase * 2) : 0.72;
      ctx.fillStyle = a.color;
      if (a.kind === 'spark') {
        ctx.beginPath();
        ctx.arc(0, 0, a.size * 0.5, 0, Math.PI * 2);
        ctx.fill();
      } else {
        ctx.beginPath();
        ctx.ellipse(0, 0, a.size * 1.2, a.size * 0.55, 0, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.restore();
    }

    // 4. Active anime battle effects
    for (const ef of this.effects) {
      const p = ef.t / ef.dur;
      this.drawEffect(ctx, ef, p, timeSec);
    }

    // 5. Particles (sparks, stars, hearts)
    for (const pt of this.particles) {
      const a = Math.max(0, 1 - pt.life / pt.maxLife);
      ctx.save();
      ctx.translate(pt.x, pt.y);
      ctx.globalAlpha = a;
      ctx.fillStyle = pt.color;
      if (pt.kind === 'heart') {
        const s = pt.size * 0.8;
        ctx.beginPath();
        ctx.moveTo(0, s * 0.6);
        ctx.bezierCurveTo(-s, 0, -s, -s, 0, -s * 0.3);
        ctx.bezierCurveTo(s, -s, s, 0, 0, s * 0.6);
        ctx.fill();
      } else if (pt.kind === 'star') {
        this.drawStar(ctx, 0, 0, 4, pt.size, pt.size * 0.38);
        ctx.fill();
      } else {
        ctx.beginPath();
        ctx.arc(0, 0, pt.size * (0.5 + a * 0.5), 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.restore();
    }

    // 6. Confetti celebration
    for (const c of this.confetti) {
      ctx.save();
      ctx.translate(c.x, c.y);
      ctx.rotate(c.rot);
      ctx.fillStyle = c.color;
      ctx.globalAlpha = Math.max(0, 1 - Math.max(0, c.life - 4) / 1.5);
      ctx.fillRect(-c.w / 2, -c.h / 2, c.w, c.h);
      ctx.restore();
    }

    // 7. Gentle flash overlay
    if (this.flashAlpha > 0.01) {
      ctx.fillStyle = this.flashColor;
      ctx.globalAlpha = this.flashAlpha;
      ctx.fillRect(0, 0, 1280, 720);
      ctx.globalAlpha = 1;
    }
  }

  drawStar(ctx, cx, cy, spikes, outerR, innerR) {
    let rot = (Math.PI / 2) * 3;
    const step = Math.PI / spikes;
    ctx.beginPath();
    ctx.moveTo(cx, cy - outerR);
    for (let i = 0; i < spikes; i++) {
      ctx.lineTo(cx + Math.cos(rot) * outerR, cy + Math.sin(rot) * outerR);
      rot += step;
      ctx.lineTo(cx + Math.cos(rot) * innerR, cy + Math.sin(rot) * innerR);
      rot += step;
    }
    ctx.closePath();
  }

  drawEffect(ctx, ef, p) {
    ctx.save();
    if (ef.kind === 'speedlines') {
      const a = Math.sin(p * Math.PI) * 0.55;
      ctx.strokeStyle = `rgba(255,255,255,${a.toFixed(3)})`;
      for (let i = 0; i < 24; i++) {
        const y = (i / 24) * 720 + ((ef.t * 480) % 30);
        const len = 260 + (i % 3) * 180;
        const x = ((i * 213 + ef.t * 2200) % 1600) - 200;
        ctx.lineWidth = (i % 3 === 0) ? 5 : 2;
        ctx.beginPath();
        ctx.moveTo(x, y);
        ctx.lineTo(x + len, y - len * 0.08);
        ctx.stroke();
      }
    } else if (ef.kind === 'lightning') {
      const alpha = Math.max(0, 1 - p * 1.15);
      // Giant heavenly Thunderbolt pillar + jagged branches
      const tx = ef.to.x;
      const ty = ef.to.y;
      ctx.globalAlpha = alpha;
      const drawBolt = (x0, y0, x1, y1, width, col) => {
        ctx.strokeStyle = col;
        ctx.lineWidth = width;
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        ctx.beginPath();
        ctx.moveTo(x0, y0);
        const segs = 10;
        for (let i = 1; i < segs; i++) {
          const frac = i / segs;
          const jitter = Math.sin(i * 7.3 + ef.t * 42) * 34;
          ctx.lineTo(x0 + (x1 - x0) * frac + jitter, y0 + (y1 - y0) * frac);
        }
        ctx.lineTo(x1, y1);
        ctx.stroke();
      };
      drawBolt(tx - 20, -20, tx, ty + 20, 36, 'rgba(255, 224, 51, 0.55)');
      drawBolt(tx - 20, -20, tx, ty + 20, 16, '#FFD900');
      drawBolt(tx - 20, -20, tx, ty + 20, 6, '#FFFFFF');
      drawBolt(ef.from.x, ef.from.y - 25, tx, ty, 12, '#FFE84D');
      drawBolt(ef.from.x, ef.from.y - 25, tx, ty, 4, '#FFFFFF');
      // Shock ring around target
      ctx.strokeStyle = '#FFE84D';
      ctx.lineWidth = 8 * (1 - p);
      ctx.beginPath();
      ctx.ellipse(tx, ty + 20, 30 + p * 170, 16 + p * 85, 0, 0, Math.PI * 2);
      ctx.stroke();
    } else if (ef.kind === 'flame') {
      const count = 14;
      for (let i = 0; i < count; i++) {
        const delay = i * 0.035;
        const fp = (p - delay) / 0.55;
        if (fp <= 0 || fp >= 1) continue;
        const x = ef.from.x + (ef.to.x - ef.from.x) * Math.min(1, fp * 1.12);
        const y = ef.from.y + (ef.to.y - ef.from.y) * Math.min(1, fp * 1.12) + Math.sin(i * 3 + ef.t * 18) * 20;
        const r = (24 + fp * 54) * (1 - fp * 0.4);
        ctx.globalAlpha = (1 - fp) * 0.92;
        ctx.fillStyle = fp < 0.35 ? '#FFF3A3' : (fp < 0.65 ? '#FF9421' : '#E83317');
        ctx.beginPath();
        ctx.arc(x, y, r, 0, Math.PI * 2);
        ctx.fill();
      }
      if (p > 0.35) {
        const bp = (p - 0.35) / 0.65;
        ctx.globalAlpha = (1 - bp) * 0.8;
        ctx.strokeStyle = '#FFB347';
        ctx.lineWidth = 10 * (1 - bp);
        ctx.beginPath();
        ctx.arc(ef.to.x, ef.to.y, 20 + bp * 130, 0, Math.PI * 2);
        ctx.stroke();
      }
    } else if (ef.kind === 'water') {
      const beamEnd = Math.min(1, p * 1.8);
      const ex = ef.from.x + (ef.to.x - ef.from.x) * beamEnd;
      const ey = ef.from.y + (ef.to.y - ef.from.y) * beamEnd;
      ctx.globalAlpha = Math.max(0, 1 - Math.max(0, p - 0.5) * 2);
      ctx.strokeStyle = 'rgba(30, 148, 255, 0.72)';
      ctx.lineWidth = 42;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(ef.from.x, ef.from.y);
      ctx.quadraticCurveTo((ef.from.x + ex) / 2, Math.min(ef.from.y, ey) - 45, ex, ey);
      ctx.stroke();
      ctx.strokeStyle = '#A8E8FF';
      ctx.lineWidth = 16;
      ctx.stroke();
      if (p > 0.35) {
        const sp = (p - 0.35) / 0.65;
        ctx.strokeStyle = '#D9F6FF';
        ctx.lineWidth = 6 * (1 - sp);
        ctx.beginPath();
        ctx.arc(ef.to.x, ef.to.y, 24 + sp * 120, 0, Math.PI * 2);
        ctx.stroke();
      }
    } else if (ef.kind === 'leaf') {
      for (let i = 0; i < 12; i++) {
        const lp = Math.max(0, Math.min(1, (p - i * 0.03) / 0.6));
        if (lp <= 0 || lp >= 1) continue;
        const lx = ef.from.x + (ef.to.x - ef.from.x) * lp;
        const ly = ef.from.y + (ef.to.y - ef.from.y) * lp + Math.sin(lp * Math.PI * 3 + i) * 32;
        ctx.save();
        ctx.translate(lx, ly);
        ctx.rotate(ef.t * 16 + i);
        ctx.fillStyle = i % 2 === 0 ? '#4AD66D' : '#A9F266';
        ctx.strokeStyle = '#185E2B';
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.ellipse(0, 0, 22, 9, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
        ctx.restore();
      }
    } else if (ef.kind === 'ghost') {
      const gp = Math.min(1, p * 1.4);
      const ox = ef.from.x + (ef.to.x - ef.from.x) * gp;
      const oy = ef.from.y + (ef.to.y - ef.from.y) * gp;
      const rad = 28 + Math.sin(p * Math.PI) * 52;
      ctx.globalAlpha = Math.max(0, 1 - Math.max(0, p - 0.65) * 3);
      const grad = ctx.createRadialGradient(ox, oy, 8, ox, oy, rad * 1.3);
      grad.addColorStop(0, '#FFFFFF');
      grad.addColorStop(0.35, '#9F62FF');
      grad.addColorStop(0.75, '#3E157A');
      grad.addColorStop(1, 'rgba(30,0,70,0)');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(ox, oy, rad * 1.3, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#D8B8FF';
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.ellipse(ox, oy, rad * 1.5, rad * 0.55, ef.t * 5, 0, Math.PI * 2);
      ctx.stroke();
    } else if (ef.kind === 'wind') {
      for (let i = 0; i < 4; i++) {
        const wp = Math.max(0, Math.min(1, (p - i * 0.08) / 0.55));
        if (wp <= 0 || wp >= 1) continue;
        const wx = ef.from.x + (ef.to.x - ef.from.x) * wp;
        const wy = ef.from.y + (ef.to.y - ef.from.y) * wp + (i - 1.5) * 24;
        ctx.globalAlpha = Math.sin(wp * Math.PI) * 0.85;
        ctx.strokeStyle = '#FFFFFF';
        ctx.lineWidth = 8;
        ctx.lineCap = 'round';
        ctx.beginPath();
        ctx.arc(wx, wy, 48, -0.7, 0.9);
        ctx.stroke();
      }
    } else if (ef.kind === 'orb') {
      const op = Math.min(1, p * 1.35);
      const ox = ef.from.x + (ef.to.x - ef.from.x) * op;
      const oy = ef.from.y + (ef.to.y - ef.from.y) * op - Math.sin(op * Math.PI) * 65;
      const grad = ctx.createRadialGradient(ox, oy, 4, ox, oy, 46);
      grad.addColorStop(0, '#FFFFFF');
      grad.addColorStop(0.5, ef.color || '#FFE84D');
      grad.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(ox, oy, 46, 0, Math.PI * 2);
      ctx.fill();
    } else if (ef.kind === 'slash') {
      const a = 1 - p;
      ctx.globalAlpha = a;
      ctx.translate(ef.to.x, ef.to.y);
      ctx.rotate(-0.65);
      ctx.strokeStyle = ef.color || '#DCEBFF';
      ctx.lineWidth = 22 * a;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.arc(0, 0, 100 + p * 35, -1.1, 1.1);
      ctx.stroke();
      ctx.strokeStyle = '#FFFFFF';
      ctx.lineWidth = 8 * a;
      ctx.stroke();
    } else if (ef.kind === 'impact') {
      const a = 1 - p;
      ctx.globalAlpha = a;
      ctx.fillStyle = '#FFFFFF';
      this.drawStar(ctx, ef.to.x, ef.to.y, 8, 25 + p * 95, 10 + p * 22);
      ctx.fill();
    }
    ctx.restore();
  }
}

window.VFX = new AnimeVFXEngine();
