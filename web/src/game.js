// Core game controller for Let's Go Pikachu! — Anime Edition
(function () {
  const { I18N, TYPE_META, MOVES, SPECIES, OVERWORLD, getTypeMultiplier, createPokemonInstance } = window.GameData;
  const ASSETS = window.GAME_ASSETS || {};
  const SVG = window.AnimeSVG;
  const Sound = window.Sound;
  const VFX = window.VFX;

  const state = {
    lang: 'hi',
    scene: 'title', // 'title' | 'overworld' | 'battle'
    party: [createPokemonInstance('pikachu', 9)],
    box: [],
    caughtSpecies: new Set(['pikachu']),
    rivalDefeated: false,
    bag: { pokeball: 8, greatball: 3, potion: 4, superpotion: 1 },
    // Overworld coordinates
    player: { x: OVERWORLD.spawn.x, y: OVERWORLD.spawn.y, facing: 1, walking: false },
    pikachuFollow: { x: OVERWORLD.spawn.x - 42, y: OVERWORLD.spawn.y + 8, facing: 1, walking: false },
    pathHistory: [],
    targetPoint: null,
    stepAccum: 0,
    grassCooldown: 0,
    keys: new Set(),
    // Battle state
    battle: null,
    toastTimer: null,
    smokeTimer: 0,
  };

  const els = {};
  const $ = (id) => document.getElementById(id);

  function t(key) {
    return I18N[state.lang][key];
  }

  function monName(id) {
    return state.lang === 'hi' ? SPECIES[id].hi : SPECIES[id].en;
  }

  function moveName(id) {
    return state.lang === 'hi' ? MOVES[id].hi : MOVES[id].en;
  }

  function typeLabel(type) {
    return state.lang === 'hi' ? TYPE_META[type].hi : TYPE_META[type].en;
  }

  function spriteSrc(key) {
    return ASSETS[key] || `assets/${key}.webp`;
  }

  function cacheElements() {
    [
      'gameStage', 'vfxCanvas', 'transitionWipe',
      'sceneTitle', 'sceneOverworld', 'sceneBattle',
      'langBtn', 'muteBtn', 'btnStart', 'btnQuickBattle',
      'titleLogo', 'titleSub', 'titleTagline', 'titleMascot',
      'owRouteLabel', 'owCaughtLabel', 'owRivalLabel', 'owPartyStrip',
      'owWorldEntities', 'owPlayer', 'owPlayerBody', 'owPikachu', 'owPikachuImg',
      'owRival', 'owRivalBody', 'owHealPin', 'owRivalPin', 'owHealPulse',
      'owToast', 'owControlsHint', 'touchPad',
      'battleBg', 'enemySpot', 'playerSpot', 'enemySprite', 'playerSprite',
      'battlePlayerTrainer', 'battleRivalTrainer', 'catchBall',
      'enemyStatusCard', 'playerStatusCard',
      'enemyName', 'enemyType', 'enemyLv', 'enemyHpFill', 'enemyHpText', 'rivalBallsRow',
      'playerName', 'playerType', 'playerLv', 'playerHpFill', 'playerHpText', 'playerXpFill',
      'battleTextbox', 'battleActions', 'animeCutin', 'cutinImg', 'cutinTitle', 'battleCallout',
      'infoDialog', 'modalTitle', 'modalBody', 'modalCloseBtn', 'modalActions',
    ].forEach((id) => { els[id] = $(id); });
  }

  function setupStaticAssets() {
    $('bgTitle').src = spriteSrc('bg_title');
    $('bgOverworld').src = spriteSrc('bg_overworld');
    els.titleMascot.src = spriteSrc('pikachu_front');
    els.owPlayerBody.innerHTML = SVG.heroTrainerSVG(64, 88);
    els.owPikachuImg.src = spriteSrc('pikachu_front');
    els.owRivalBody.innerHTML = SVG.rivalTrainerSVG(66, 90);
    els.battlePlayerTrainer.innerHTML = SVG.heroTrainerSVG(125, 170);
    els.battleRivalTrainer.innerHTML = SVG.rivalTrainerSVG(120, 164);
    els.catchBall.innerHTML = SVG.pokeball('poke', 58);

    // Render item balls on overworld
    OVERWORLD.itemSpots.forEach((spot) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.id = 'item_' + spot.id;
      btn.className = 'ow-item-ball';
      btn.style.left = (spot.x / OVERWORLD.width * 100) + '%';
      btn.style.top = (spot.y / OVERWORLD.height * 100) + '%';
      btn.setAttribute('aria-label', spot.reward === 'greatball' ? t('greatball') : t('superpotion'));
      btn.innerHTML = spot.reward === 'greatball' ? SVG.pokeball('great', 36) : SVG.potion('super', 36);
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        state.targetPoint = { x: spot.x, y: spot.y };
      });
      els.owWorldEntities.appendChild(btn);
    });

    // Place fixed pins
    els.owHealPulse.style.left = (OVERWORLD.healZone.x / OVERWORLD.width * 100) + '%';
    els.owHealPulse.style.top = (OVERWORLD.healZone.y / OVERWORLD.height * 100) + '%';
    els.owHealPin.style.left = (OVERWORLD.healZone.x / OVERWORLD.width * 100) + '%';
    els.owHealPin.style.top = ((OVERWORLD.healZone.y - 44) / OVERWORLD.height * 100) + '%';
    els.owRival.style.left = (OVERWORLD.rivalPos.x / OVERWORLD.width * 100) + '%';
    els.owRival.style.top = (OVERWORLD.rivalPos.y / OVERWORLD.height * 100) + '%';
    els.owRivalPin.style.left = (OVERWORLD.rivalPos.x / OVERWORLD.width * 100) + '%';
    els.owRivalPin.style.top = ((OVERWORLD.rivalPos.y - 78) / OVERWORLD.height * 100) + '%';
  }

  function applyLanguage() {
    document.documentElement.lang = state.lang;
    document.title = state.lang === 'hi' ? 'लेट्स गो पिकाचू! | ऐनिमे एडिशन' : "Let's Go! Pikachu | Anime Edition";
    els.titleLogo.textContent = t('gameTitle');
    els.titleSub.textContent = t('gameSubtitle');
    els.btnStart.textContent = t('startBtn');
    els.btnQuickBattle.textContent = t('quickBattleBtn');
    els.titleTagline.textContent = t('tagline');
    els.langBtn.textContent = t('langSwitch');
    els.muteBtn.textContent = Sound.muted ? '🔇' : '🔊';
    els.muteBtn.setAttribute('aria-label', Sound.muted ? t('soundOff') : t('soundOn'));
    els.owRouteLabel.textContent = t('hudRoute');
    els.owHealPin.textContent = '✚ ' + t('hudHealHint');
    els.owRivalPin.textContent = state.rivalDefeated ? '★ ' + t('hudDefeated') : '⚔ ' + t('hudChallenge');
    els.owControlsHint.textContent = t('controlsHint');
    els.modalCloseBtn.textContent = t('back');
    OVERWORLD.itemSpots.forEach((spot) => {
      const el = $('item_' + spot.id);
      if (el) el.setAttribute('aria-label', spot.reward === 'greatball' ? t('greatball') : t('superpotion'));
    });
    updateOverworldHUD();
    if (state.battle && state.battle.uiReady) {
      updateBattleCards();
      renderBattleMenu(state.battle.menuMode);
      if (!state.battle.busy) {
        setBattleText(t('chooseAction')(monName(getActivePlayerMon().speciesId)));
      }
    }
  }

  function showToast(msg, dur = 2600) {
    els.owToast.textContent = msg;
    els.owToast.classList.add('show');
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => {
      els.owToast.classList.remove('show');
    }, dur);
  }

  function switchScene(next) {
    state.scene = next;
    els.sceneTitle.classList.toggle('active', next === 'title');
    els.sceneOverworld.classList.toggle('active', next === 'overworld');
    els.sceneBattle.classList.toggle('active', next === 'battle');
    els.touchPad.classList.toggle('visible-ow', next === 'overworld');
    if (next === 'overworld') {
      Sound.playBGM('overworld');
      updateOverworldHUD();
    } else if (next === 'title') {
      Sound.playBGM('title');
    }
  }

  function flashTransition(callback) {
    els.transitionWipe.classList.remove('active');
    void els.transitionWipe.offsetWidth;
    els.transitionWipe.classList.add('active');
    setTimeout(() => {
      callback();
    }, 280);
  }

  function updateOverworldHUD() {
    els.owCaughtLabel.textContent = `${t('hudCaught')}: ${state.caughtSpecies.size}/7`;
    els.owRivalLabel.textContent = state.rivalDefeated ? `★ ${t('hudDefeated')}` : `⚔ ${t('hudRival')}`;
    els.owRivalPin.textContent = state.rivalDefeated ? '★ ' + t('hudDefeated') : '⚔ ' + t('hudChallenge');
    els.owPartyStrip.innerHTML = state.party.map((mon) => {
      const pct = Math.max(0, Math.round(mon.hp / mon.maxHp * 100));
      const color = pct > 50 ? '#22B560' : (pct > 20 ? '#F5A300' : '#EE363E');
      return `<button type="button" class="mini-mon-pill" data-open-party="1" aria-label="${monName(mon.speciesId)} Lv.${mon.level} HP ${mon.hp}/${mon.maxHp}">
        <img src="${spriteSrc(mon.speciesId === 'pikachu' ? 'pikachu_front' : mon.speciesId)}" alt="${monName(mon.speciesId)}"/>
        <div class="mini-hp-bar"><div class="mini-hp-fill" style="width:${pct}%;background:${color}"></div></div>
      </button>`;
    }).join('');
    els.owPartyStrip.querySelectorAll('[data-open-party]').forEach((btn) => {
      btn.addEventListener('click', openPartyModal);
    });
  }

  function openPartyModal() {
    Sound.click();
    els.modalTitle.textContent = `${t('partyTitle')} (${state.party.length}/6)`;
    const allItems = state.party.map((m) => {
      const pct = Math.round(m.hp / m.maxHp * 100);
      const sp = SPECIES[m.speciesId];
      const tm = TYPE_META[sp.type];
      return `<div class="party-btn" style="cursor:default">
        <img src="${spriteSrc(m.speciesId === 'pikachu' ? 'pikachu_front' : m.speciesId)}" alt="${monName(m.speciesId)}"/>
        <div style="flex:1;min-width:0">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <strong>${monName(m.speciesId)}</strong>
            <span style="font-size:0.8em;color:#556">Lv.${m.level}</span>
          </div>
          <span class="type-badge" style="background:${tm.color};margin:2px 0">${typeLabel(sp.type)}</span>
          <div class="hp-track" style="height:6px;margin-top:3px"><div class="hp-fill ${pct <= 20 ? 'low' : pct <= 50 ? 'mid' : ''}" style="width:${pct}%"></div></div>
          <div style="font-size:0.75em;color:#475569;margin-top:2px">${m.hp}/${m.maxHp} HP</div>
        </div>
      </div>`;
    }).join('');
    els.modalBody.innerHTML = `<div class="modal-list">${allItems}</div>
      <div style="display:flex;gap:0.7rem;flex-wrap:wrap;font-size:0.85rem;font-weight:700;color:#334155">
        <span>● ${t('pokeball')}: ${state.bag.pokeball}</span>
        <span>● ${t('greatball')}: ${state.bag.greatball}</span>
        <span>● ${t('potion')}: ${state.bag.potion}</span>
        <span>● ${t('superpotion')}: ${state.bag.superpotion}</span>
      </div>`;
    els.modalActions.innerHTML = '';
    els.infoDialog.showModal();
  }

  function showVictoryModal() {
    els.modalTitle.textContent = t('rematchTitle');
    els.modalBody.innerHTML = `<div class="victory-badge-row">${SVG.badgeIcon(72)}</div>
      <p style="text-align:center;font-weight:800;font-size:1.05rem;line-height:1.5;color:#1E293B">${t('rematchDesc')}</p>`;
    els.modalActions.innerHTML = `<button type="button" class="btn-primary" id="btnKeepPlaying">${t('continueBtn')}</button>
      <button type="button" class="btn-secondary" id="btnRematch">${t('rivalWinBtn')}</button>`;
    els.infoDialog.showModal();
    $('btnKeepPlaying').addEventListener('click', () => {
      Sound.click();
      els.infoDialog.close();
      switchScene('overworld');
    });
    $('btnRematch').addEventListener('click', () => {
      Sound.click();
      els.infoDialog.close();
      startRivalBattle();
    });
  }

  function healAllParty(showFx = true) {
    state.party.forEach((m) => {
      m.hp = m.maxHp;
      m.moves.forEach((mv) => { mv.pp = mv.maxPp; });
    });
    if (state.bag.pokeball < 5) state.bag.pokeball = 6;
    Sound.heal();
    if (showFx) {
      VFX.triggerHeal(OVERWORLD.healZone.x, OVERWORLD.healZone.y - 20);
      showToast(t('healedTeam'));
    }
    updateOverworldHUD();
  }

  // ============== OVERWORLD LOGIC ==============
  function isBlocked(x, y) {
    const b = OVERWORLD.bounds;
    if (x < b.minX || x > b.maxX || y < b.minY || y > b.maxY) return true;
    for (const o of OVERWORLD.obstacles) {
      if (x >= o.x && x <= o.x + o.w && y >= o.y && y <= o.y + o.h) return true;
    }
    return false;
  }

  function inGrassZone(x, y) {
    for (const gz of OVERWORLD.grassZones) {
      if (x >= gz.x && x <= gz.x + gz.w && y >= gz.y && y <= gz.y + gz.h) return gz;
    }
    return null;
  }

  function dist(x1, y1, x2, y2) {
    return Math.hypot(x1 - x2, y1 - y2);
  }

  function triggerInteract() {
    if (state.scene !== 'overworld') return;
    if (dist(state.player.x, state.player.y, OVERWORLD.healZone.x, OVERWORLD.healZone.y) < 88) {
      healAllParty(true);
      return;
    }
    if (dist(state.player.x, state.player.y, OVERWORLD.rivalPos.x, OVERWORLD.rivalPos.y) < 92) {
      startRivalBattle();
      return;
    }
    Sound.pikachuJoy();
    VFX.triggerHeal(state.pikachuFollow.x, state.pikachuFollow.y - 28);
    showToast(t('pikachuLove'));
  }

  function updateOverworld(dt) {
    if (state.scene !== 'overworld' || els.infoDialog.open) return;

    state.smokeTimer += dt;
    if (state.smokeTimer > 0.45) {
      state.smokeTimer = 0;
      VFX.spawnSmoke(140, 128);
    }

    let vx = 0, vy = 0;
    if (state.keys.has('ArrowLeft') || state.keys.has('KeyA')) vx -= 1;
    if (state.keys.has('ArrowRight') || state.keys.has('KeyD')) vx += 1;
    if (state.keys.has('ArrowUp') || state.keys.has('KeyW')) vy -= 1;
    if (state.keys.has('ArrowDown') || state.keys.has('KeyS')) vy += 1;

    if (vx !== 0 || vy !== 0) {
      state.targetPoint = null;
      const len = Math.hypot(vx, vy);
      vx /= len;
      vy /= len;
    } else if (state.targetPoint) {
      const dx = state.targetPoint.x - state.player.x;
      const dy = state.targetPoint.y - state.player.y;
      const d = Math.hypot(dx, dy);
      if (d > 8) {
        vx = dx / d;
        vy = dy / d;
      } else {
        state.targetPoint = null;
      }
    }

    const speed = 225;
    let moved = false;
    if (vx !== 0 || vy !== 0) {
      const nx = state.player.x + vx * speed * dt;
      const ny = state.player.y + vy * speed * dt;
      if (!isBlocked(nx, state.player.y)) { state.player.x = nx; moved = true; }
      if (!isBlocked(state.player.x, ny)) { state.player.y = ny; moved = true; }
      if (vx < -0.1) state.player.facing = -1;
      else if (vx > 0.1) state.player.facing = 1;
    }

    state.player.walking = moved;
    if (moved) {
      state.pathHistory.unshift({ x: state.player.x, y: state.player.y });
      if (state.pathHistory.length > 35) state.pathHistory.pop();
      const targetFollow = state.pathHistory[Math.min(12, state.pathHistory.length - 1)];
      if (targetFollow) {
        const fdx = targetFollow.x - state.pikachuFollow.x;
        const fdy = targetFollow.y - state.pikachuFollow.y;
        const fd = Math.hypot(fdx, fdy);
        if (fd > 4) {
          state.pikachuFollow.x += fdx * Math.min(1, dt * 8.5);
          state.pikachuFollow.y += fdy * Math.min(1, dt * 8.5);
          if (fdx < -0.5) state.pikachuFollow.facing = -1;
          else if (fdx > 0.5) state.pikachuFollow.facing = 1;
          state.pikachuFollow.walking = true;
        } else {
          state.pikachuFollow.walking = false;
        }
      }

      state.stepAccum += dt;
      if (state.stepAccum > 0.24) {
        state.stepAccum = 0;
        Sound.step();
      }

      // Check item pickups
      OVERWORLD.itemSpots.forEach((spot) => {
        if (!spot.collected && dist(state.player.x, state.player.y, spot.x, spot.y) < 38) {
          spot.collected = true;
          state.bag[spot.reward] = (state.bag[spot.reward] || 0) + spot.qty;
          const el = $('item_' + spot.id);
          if (el) el.remove();
          Sound.itemGet();
          VFX.triggerHeal(spot.x, spot.y);
          const itemLabel = spot.reward === 'greatball' ? `${spot.qty}× ${t('greatball')}` : `${spot.qty}× ${t('superpotion')}`;
          showToast(t('gotItem')(itemLabel));
        }
      });

      // Check automatic encounter trigger in Rival archway when walked right up
      if (dist(state.player.x, state.player.y, OVERWORLD.rivalPos.x, OVERWORLD.rivalPos.y) < 52) {
        state.targetPoint = null;
        startRivalBattle();
        return;
      }

      // Wild grass encounter check
      state.grassCooldown = Math.max(0, state.grassCooldown - dt);
      const gz = inGrassZone(state.player.x, state.player.y);
      if (gz && state.grassCooldown <= 0 && Math.random() < dt * 0.72) {
        state.targetPoint = null;
        state.grassCooldown = 2.4;
        const spId = gz.pool[Math.floor(Math.random() * gz.pool.length)];
        const lv = Math.max(5, Math.min(12, state.party[0].level - 2 + Math.floor(Math.random() * 4)));
        startWildBattle(spId, lv);
      }
    } else {
      state.pikachuFollow.walking = false;
      state.grassCooldown = Math.max(0, state.grassCooldown - dt);
    }

    // Apply DOM positions
    els.owPlayer.style.left = (state.player.x / OVERWORLD.width * 100) + '%';
    els.owPlayer.style.top = (state.player.y / OVERWORLD.height * 100) + '%';
    els.owPlayer.style.zIndex = Math.round(state.player.y / 10);
    els.owPlayerBody.classList.toggle('flip', state.player.facing < 0);
    els.owPlayerBody.classList.toggle('walking', state.player.walking);

    els.owPikachu.style.left = (state.pikachuFollow.x / OVERWORLD.width * 100) + '%';
    els.owPikachu.style.top = (state.pikachuFollow.y / OVERWORLD.height * 100) + '%';
    els.owPikachu.style.zIndex = Math.round(state.pikachuFollow.y / 10);
    els.owPikachuImg.classList.toggle('flip', state.pikachuFollow.facing > 0);
    els.owPikachuImg.classList.toggle('walking', state.pikachuFollow.walking);
  }

  // ============== BATTLE SYSTEM ==============
  function getActivePlayerMon() {
    if (!state.battle) return state.party[0];
    return state.party[state.battle.playerIdx] || state.party[0];
  }

  function firstHealthyIdx() {
    return state.party.findIndex((m) => m.hp > 0);
  }

  function startWildBattle(speciesId, level) {
    Sound.encounter();
    const hIdx = firstHealthyIdx();
    if (hIdx === -1) healAllParty(false);
    const enemyMon = createPokemonInstance(speciesId, level);
    flashTransition(() => {
      initBattle({
        isRival: false,
        arena: 'bg_battle_forest',
        playerIdx: firstHealthyIdx() >= 0 ? firstHealthyIdx() : 0,
        enemyTeam: [enemyMon],
        enemyIdx: 0,
      });
    });
  }

  function startRivalBattle() {
    Sound.encounter();
    const hIdx = firstHealthyIdx();
    if (hIdx === -1) healAllParty(false);
    const team = [
      createPokemonInstance('pidgey', 9),
      createPokemonInstance('gengar', 11),
      createPokemonInstance('charizard', 13),
    ];
    flashTransition(() => {
      initBattle({
        isRival: true,
        arena: 'bg_battle_stadium',
        playerIdx: firstHealthyIdx() >= 0 ? firstHealthyIdx() : 0,
        enemyTeam: team,
        enemyIdx: 0,
      });
    });
  }

  function initBattle(cfg) {
    state.battle = {
      isRival: cfg.isRival,
      arena: cfg.arena,
      playerIdx: cfg.playerIdx,
      enemyTeam: cfg.enemyTeam,
      enemyIdx: cfg.enemyIdx,
      busy: true,
      uiReady: false,
      menuMode: 'main',
    };
    els.battleBg.src = spriteSrc(cfg.arena);
    els.catchBall.style.display = 'none';
    els.enemySprite.classList.remove('fainted', 'hit-react', 'attack-lunge-e');
    els.playerSprite.classList.remove('fainted', 'hit-react', 'attack-lunge-p');
    els.battlePlayerTrainer.style.opacity = '1';
    els.battlePlayerTrainer.style.transform = 'translateX(0)';
    els.battleRivalTrainer.style.opacity = cfg.isRival ? '1' : '0';
    els.battleRivalTrainer.style.transform = 'translateX(0)';
    els.rivalBallsRow.style.display = cfg.isRival ? 'flex' : 'none';

    updateBattleSprites();
    updateBattleCards();
    els.battleActions.innerHTML = '';
    switchScene('battle');
    Sound.playBGM(cfg.isRival ? 'stadium' : 'battle');
    VFX.triggerSpeedLines(0.65);

    const enemy = cfg.enemyTeam[cfg.enemyIdx];
    const pMon = getActivePlayerMon();
    setBattleText(cfg.isRival ? t('rivalIntro') : t('wildAppeared')(monName(enemy.speciesId)));

    setTimeout(() => {
      if (!state.battle) return;
      els.battlePlayerTrainer.style.opacity = '0';
      els.battlePlayerTrainer.style.transform = 'translateX(-80px)';
      els.battleRivalTrainer.style.opacity = '0';
      els.battleRivalTrainer.style.transform = 'translateX(80px)';
      if (cfg.isRival) setBattleText(t('rivalSent')(monName(enemy.speciesId)));
      else setBattleText(t('goPartner')(monName(pMon.speciesId)));
      VFX.spawnSparks(332, 460, '#FFE97F', '#FFFFFF', 14, 150);
      setTimeout(() => {
        if (!state.battle) return;
        state.battle.busy = false;
        state.battle.uiReady = true;
        promptPlayerTurn();
      }, 850);
    }, 1150);
  }

  function updateBattleSprites() {
    const b = state.battle;
    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];
    const pSp = SPECIES[pMon.speciesId];
    const eSp = SPECIES[eMon.speciesId];

    // Pikachu has a dedicated 3/4 back battle pose! Caught Pokémon flip crisply to face opponent!
    if (pMon.speciesId === 'pikachu') {
      els.playerSprite.src = spriteSrc('pikachu_back');
      els.playerSprite.classList.remove('flipped');
    } else {
      els.playerSprite.src = spriteSrc(pSp.spriteFront);
      els.playerSprite.classList.add('flipped');
    }
    els.playerSprite.alt = monName(pMon.speciesId);
    els.playerSprite.style.maxWidth = (100 * (pSp.scale || 1)) + '%';

    els.enemySprite.src = spriteSrc(eSp.spriteFront);
    els.enemySprite.alt = monName(eMon.speciesId);
    els.enemySprite.style.maxWidth = (100 * (eSp.scale || 1)) + '%';
  }

  function hpClass(pct) {
    return pct <= 20 ? 'low' : pct <= 50 ? 'mid' : '';
  }

  function updateBattleCards() {
    const b = state.battle;
    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];

    const ePct = Math.max(0, Math.round(eMon.hp / eMon.maxHp * 100));
    els.enemyName.textContent = monName(eMon.speciesId);
    els.enemySprite.alt = monName(eMon.speciesId);
    els.enemyType.textContent = typeLabel(SPECIES[eMon.speciesId].type);
    els.enemyType.style.background = TYPE_META[SPECIES[eMon.speciesId].type].color;
    els.enemyLv.textContent = `${t('lvLabel')}${eMon.level}`;
    els.enemyHpFill.style.width = ePct + '%';
    els.enemyHpFill.className = 'hp-fill ' + hpClass(ePct);
    els.enemyHpText.textContent = `${eMon.hp} / ${eMon.maxHp}`;

    if (b.isRival) {
      els.rivalBallsRow.innerHTML = b.enemyTeam.map((m) =>
        `<span class="r-ball-dot ${m.hp <= 0 ? 'down' : ''}"></span>`
      ).join('');
    }

    const pPct = Math.max(0, Math.round(pMon.hp / pMon.maxHp * 100));
    els.playerName.textContent = monName(pMon.speciesId);
    els.playerSprite.alt = monName(pMon.speciesId);
    els.playerType.textContent = typeLabel(SPECIES[pMon.speciesId].type);
    els.playerType.style.background = TYPE_META[SPECIES[pMon.speciesId].type].color;
    els.playerLv.textContent = `${t('lvLabel')}${pMon.level}`;
    els.playerHpFill.style.width = pPct + '%';
    els.playerHpFill.className = 'hp-fill ' + hpClass(pPct);
    els.playerHpText.textContent = `${pMon.hp} / ${pMon.maxHp}`;
    els.playerXpFill.style.width = Math.min(100, Math.round(pMon.xp / pMon.xpToNext * 100)) + '%';
  }

  function setBattleText(text) {
    els.battleTextbox.textContent = text;
  }

  function showCallout(text, color = '#FFF04D') {
    els.battleCallout.textContent = text;
    els.battleCallout.style.color = color;
    els.battleCallout.classList.remove('show');
    void els.battleCallout.offsetWidth;
    els.battleCallout.classList.add('show');
  }

  function triggerCutin(monId, moveId) {
    const mv = MOVES[moveId];
    const tm = TYPE_META[mv.type];
    els.cutinImg.src = spriteSrc(monId === 'pikachu' ? 'pikachu_front' : monId);
    els.cutinTitle.textContent = moveName(moveId);
    els.animeCutin.style.setProperty('--cutin-color', tm.color);
    els.animeCutin.classList.remove('active');
    void els.animeCutin.offsetWidth;
    els.animeCutin.classList.add('active');
  }

  function promptPlayerTurn() {
    if (!state.battle) return;
    state.battle.busy = false;
    state.battle.menuMode = 'main';
    setBattleText(t('chooseAction')(monName(getActivePlayerMon().speciesId)));
    renderBattleMenu('main');
  }

  function renderBattleMenu(mode) {
    const b = state.battle;
    if (!b) return;
    b.menuMode = mode;
    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];

    if (mode === 'main') {
      els.battleActions.className = 'battle-actions';
      els.battleActions.innerHTML = `
        <button type="button" class="cmd-btn cmd-fight" id="actFight">${t('fight')}</button>
        <button type="button" class="cmd-btn cmd-bag" id="actBag">${t('bag')}</button>
        <button type="button" class="cmd-btn cmd-poke" id="actPoke">${t('pokemon')}</button>
        <button type="button" class="cmd-btn cmd-run" id="actRun">${t('run')}</button>
      `;
      $('actFight').addEventListener('click', () => { Sound.click(); renderBattleMenu('fight'); });
      $('actBag').addEventListener('click', () => { Sound.click(); renderBattleMenu('bag'); });
      $('actPoke').addEventListener('click', () => { Sound.click(); renderBattleMenu('party'); });
      $('actRun').addEventListener('click', handleRun);
    } else if (mode === 'fight') {
      els.battleActions.className = 'battle-actions';
      const btns = pMon.moves.map((slot) => {
        const mv = MOVES[slot.id];
        const tm = TYPE_META[mv.type];
        const mult = getTypeMultiplier(mv.type, SPECIES[eMon.speciesId].type);
        const chip = mult > 1.2 ? `<span class="move-adv-chip">${t('moveAdv')}</span>` : '';
        return `<button type="button" class="move-btn" data-move="${slot.id}" ${slot.pp <= 0 ? 'disabled' : ''} style="background:linear-gradient(180deg, ${tm.color}, ${tm.dark})">
          ${chip}
          <span class="move-name-line">${moveName(slot.id)}</span>
          <span class="move-meta-line"><span>${typeLabel(mv.type)}</span><span>PP ${slot.pp}/${slot.maxPp}</span></span>
        </button>`;
      }).join('');
      els.battleActions.innerHTML = btns + `<button type="button" class="sub-back-btn" id="subBack">← ${t('back')}</button>`;
      els.battleActions.querySelectorAll('[data-move]').forEach((btn) => {
        btn.addEventListener('click', () => handlePlayerMove(btn.dataset.move));
      });
      $('subBack').addEventListener('click', () => { Sound.click(); renderBattleMenu('main'); });
    } else if (mode === 'bag') {
      els.battleActions.className = 'battle-actions';
      els.battleActions.innerHTML = `
        <button type="button" class="item-btn" data-item="pokeball" ${state.bag.pokeball <= 0 || b.isRival ? 'disabled' : ''}>${SVG.pokeball('poke', 26)}<span>${t('pokeball')} ×${state.bag.pokeball}</span></button>
        <button type="button" class="item-btn" data-item="greatball" ${state.bag.greatball <= 0 || b.isRival ? 'disabled' : ''}>${SVG.pokeball('great', 26)}<span>${t('greatball')} ×${state.bag.greatball}</span></button>
        <button type="button" class="item-btn" data-item="potion" ${state.bag.potion <= 0 ? 'disabled' : ''}>${SVG.potion('potion', 26)}<span>${t('potion')} ×${state.bag.potion}</span></button>
        <button type="button" class="item-btn" data-item="superpotion" ${state.bag.superpotion <= 0 ? 'disabled' : ''}>${SVG.potion('super', 26)}<span>${t('superpotion')} ×${state.bag.superpotion}</span></button>
        <button type="button" class="sub-back-btn" id="subBack">← ${t('back')}</button>
      `;
      els.battleActions.querySelectorAll('[data-item]').forEach((btn) => {
        btn.addEventListener('click', () => handleUseItem(btn.dataset.item));
      });
      $('subBack').addEventListener('click', () => { Sound.click(); renderBattleMenu('main'); });
    } else if (mode === 'party') {
      els.battleActions.className = 'battle-actions';
      const cards = state.party.slice(0, 4).map((m, idx) => {
        const pct = Math.round(m.hp / m.maxHp * 100);
        const disabled = idx === b.playerIdx || m.hp <= 0;
        return `<button type="button" class="party-btn" data-switch="${idx}" ${disabled ? 'disabled' : ''}>
          <img src="${spriteSrc(m.speciesId === 'pikachu' ? 'pikachu_front' : m.speciesId)}" alt="${monName(m.speciesId)}"/>
          <div>
            <div><strong>${monName(m.speciesId)}</strong> <small>Lv.${m.level}</small></div>
            <div style="font-size:0.8em;color:${pct > 25 ? '#15803D' : '#B91C1C'}">${m.hp}/${m.maxHp} HP</div>
          </div>
        </button>`;
      }).join('');
      els.battleActions.innerHTML = cards + `<button type="button" class="sub-back-btn" id="subBack">← ${t('back')}</button>`;
      els.battleActions.querySelectorAll('[data-switch]').forEach((btn) => {
        btn.addEventListener('click', () => handleSwitchPokemon(parseInt(btn.dataset.switch, 10)));
      });
      $('subBack').addEventListener('click', () => { Sound.click(); renderBattleMenu('main'); });
    }
  }

  function disableActions() {
    els.battleActions.querySelectorAll('button').forEach((b) => { b.disabled = true; });
  }

  function wait(ms) {
    return new Promise((res) => setTimeout(res, ms));
  }

  async function executeMove(isPlayer, mon, target, moveId) {
    const mv = MOVES[moveId];
    const tm = TYPE_META[mv.type];
    const atkEl = isPlayer ? els.playerSprite : els.enemySprite;
    const defEl = isPlayer ? els.enemySprite : els.playerSprite;
    const fromPt = isPlayer ? { x: 332, y: 455 } : { x: 920, y: 300 };
    const toPt = isPlayer ? { x: 920, y: 300 } : { x: 332, y: 455 };

    setBattleText(t('usedMove')(monName(mon.speciesId), moveName(moveId)));

    if (mv.cutin) {
      triggerCutin(mon.speciesId, moveId);
      VFX.triggerSpeedLines(0.75);
      await wait(700);
    }

    atkEl.classList.remove(isPlayer ? 'attack-lunge-p' : 'attack-lunge-e');
    void atkEl.offsetWidth;
    atkEl.classList.add(isPlayer ? 'attack-lunge-p' : 'attack-lunge-e');
    Sound.attack(mv.type);
    VFX.triggerAttack(mv.fx, fromPt, toPt, tm.glow);
    await wait(340);

    // Damage math (GBA-style simplified formula)
    const mult = getTypeMultiplier(mv.type, SPECIES[target.speciesId].type);
    const crit = Math.random() < 0.14 ? 1.5 : 1.0;
    const rand = 0.88 + Math.random() * 0.22;
    const dmg = Math.max(8, Math.round(((mon.level * 0.45 + 2) * mv.power * (mon.atk / Math.max(25, target.def)) / 24 + 5) * mult * crit * rand));

    target.hp = Math.max(0, target.hp - dmg);
    defEl.classList.remove('hit-react');
    void defEl.offsetWidth;
    defEl.classList.add('hit-react');
    Sound.hit(mult > 1.2 || crit > 1);

    if (mult > 1.2 || crit > 1 || mv.power >= 75) {
      els.gameStage.classList.remove('shake');
      void els.gameStage.offsetWidth;
      els.gameStage.classList.add('shake');
    }

    if (mult > 1.2) showCallout(`-${dmg} · ${t('superEff')}`, '#FFE93B');
    else if (crit > 1) showCallout(`-${dmg} · ${t('critical')}`, '#FF9B42');
    else if (mult < 0.9) showCallout(`-${dmg} · ${t('notEff')}`, '#CBD5E1');
    else showCallout(`-${dmg}`, '#FFFFFF');

    updateBattleCards();
    await wait(640);
    defEl.classList.remove('hit-react');
    atkEl.classList.remove('attack-lunge-p', 'attack-lunge-e');
  }

  async function handlePlayerMove(moveId) {
    const b = state.battle;
    if (!b || b.busy) return;
    b.busy = true;
    disableActions();

    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];
    const slot = pMon.moves.find((m) => m.id === moveId);
    if (slot) slot.pp = Math.max(0, slot.pp - 1);

    const eMoveId = eMon.moves[Math.floor(Math.random() * eMon.moves.length)].id;
    const pFirst = (MOVES[moveId].priority || 0) > (MOVES[eMoveId].priority || 0) || pMon.spd >= eMon.spd;

    if (pFirst) {
      await executeMove(true, pMon, eMon, moveId);
      if (eMon.hp <= 0) { await handleEnemyFaint(); return; }
      await executeMove(false, eMon, pMon, eMoveId);
      if (pMon.hp <= 0) { await handlePlayerFaint(); return; }
    } else {
      await executeMove(false, eMon, pMon, eMoveId);
      if (pMon.hp <= 0) { await handlePlayerFaint(); return; }
      await executeMove(true, pMon, eMon, moveId);
      if (eMon.hp <= 0) { await handleEnemyFaint(); return; }
    }
    promptPlayerTurn();
  }

  async function handleEnemyFaint() {
    const b = state.battle;
    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];
    els.enemySprite.classList.add('fainted');
    setBattleText(t('fainted')(monName(eMon.speciesId)));
    await wait(750);

    // Grant XP & check level-up
    const xpGain = eMon.level * 26 + 24;
    pMon.xp += xpGain;
    setBattleText(t('wonWild')(monName(pMon.speciesId), xpGain));
    updateBattleCards();
    await wait(850);

    if (pMon.xp >= pMon.xpToNext) {
      pMon.xp -= pMon.xpToNext;
      pMon.level += 1;
      pMon.xpToNext = pMon.level * 45 + 35;
      pMon.maxHp += 10;
      pMon.hp = Math.min(pMon.maxHp, pMon.hp + 18);
      pMon.atk += 5;
      pMon.def += 4;
      pMon.spd += 5;
      Sound.levelUp();
      VFX.triggerHeal(332, 460);
      showCallout(`LEVEL UP! Lv.${pMon.level}`, '#FFE44D');
      setBattleText(t('levelUp')(monName(pMon.speciesId), pMon.level));
      updateBattleCards();
      await wait(1050);
    }

    if (b.isRival && b.enemyIdx + 1 < b.enemyTeam.length) {
      b.enemyIdx += 1;
      const nextE = b.enemyTeam[b.enemyIdx];
      els.enemySprite.classList.remove('fainted');
      updateBattleSprites();
      updateBattleCards();
      setBattleText(t('rivalSent')(monName(nextE.speciesId)));
      VFX.spawnSparks(920, 300, '#FFFFFF', '#FFD84D', 16, 180);
      await wait(950);
      promptPlayerTurn();
      return;
    }

    if (b.isRival) {
      state.rivalDefeated = true;
      Sound.victory();
      VFX.triggerConfetti();
      setBattleText(t('wonRival'));
      await wait(1350);
      state.battle = null;
      showVictoryModal();
      return;
    }

    Sound.victory();
    await wait(450);
    exitBattleToOverworld();
  }

  async function handlePlayerFaint() {
    const b = state.battle;
    const pMon = getActivePlayerMon();
    els.playerSprite.classList.add('fainted');
    setBattleText(t('fainted')(monName(pMon.speciesId)));
    await wait(850);

    const nextIdx = firstHealthyIdx();
    if (nextIdx >= 0) {
      b.playerIdx = nextIdx;
      els.playerSprite.classList.remove('fainted');
      updateBattleSprites();
      updateBattleCards();
      setBattleText(t('switchedTo')(monName(state.party[nextIdx].speciesId)));
      await wait(900);
      promptPlayerTurn();
    } else {
      setBattleText(t('teamFainted'));
      await wait(1200);
      healAllParty(false);
      state.player.x = OVERWORLD.spawn.x;
      state.player.y = OVERWORLD.spawn.y;
      exitBattleToOverworld();
    }
  }

  async function handleUseItem(itemKey) {
    const b = state.battle;
    if (!b || b.busy) return;
    b.busy = true;
    disableActions();

    const pMon = getActivePlayerMon();
    const eMon = b.enemyTeam[b.enemyIdx];

    if (itemKey === 'potion' || itemKey === 'superpotion') {
      if (state.bag[itemKey] <= 0) { promptPlayerTurn(); return; }
      state.bag[itemKey] -= 1;
      const amt = itemKey === 'superpotion' ? 100 : 45;
      pMon.hp = Math.min(pMon.maxHp, pMon.hp + amt);
      Sound.heal();
      VFX.triggerHeal(332, 460);
      showCallout(`+${amt} HP`, '#4BFF91');
      updateBattleCards();
      await wait(900);
      const eMoveId = eMon.moves[Math.floor(Math.random() * eMon.moves.length)].id;
      await executeMove(false, eMon, pMon, eMoveId);
      if (pMon.hp <= 0) { await handlePlayerFaint(); return; }
      promptPlayerTurn();
      return;
    }

    // Poké Ball / Great Ball throw!
    if (b.isRival) {
      setBattleText(t('wildCantCatchRival'));
      await wait(900);
      promptPlayerTurn();
      return;
    }
    state.bag[itemKey] -= 1;
    els.catchBall.innerHTML = SVG.pokeball(itemKey === 'greatball' ? 'great' : 'poke', 58);
    els.catchBall.style.display = 'block';
    els.catchBall.style.left = '28%';
    els.catchBall.style.top = '65%';
    Sound.ballThrow();

    // Smooth parabolic arc to enemy spot (70%, 53%)
    const steps = 18;
    for (let i = 1; i <= steps; i++) {
      const f = i / steps;
      const x = 28 + (70 - 28) * f;
      const y = 65 + (53 - 65) * f - Math.sin(f * Math.PI) * 26;
      els.catchBall.style.left = x + '%';
      els.catchBall.style.top = y + '%';
      await wait(22);
    }

    VFX.triggerFlash('#FFFFFF', 0.45);
    els.enemySprite.style.opacity = '0';
    els.enemySprite.style.transform = 'scale(0.15)';
    await wait(340);

    // Compute GBA-inspired catch odds
    const hpRatio = eMon.hp / eMon.maxHp;
    const ballBonus = itemKey === 'greatball' ? 1.48 : 1.0;
    const spRate = SPECIES[eMon.speciesId].catchRate || 0.45;
    const catchChance = Math.min(0.95, Math.max(0.28, spRate * ballBonus * (1.28 - hpRatio * 0.72)));
    const caught = Math.random() < catchChance;

    const wobbles = caught ? 3 : 2;
    for (let w = 0; w < wobbles; w++) {
      els.catchBall.classList.remove('wobble');
      void els.catchBall.offsetWidth;
      els.catchBall.classList.add('wobble');
      Sound.ballWobble();
      await wait(620);
    }

    if (caught) {
      Sound.catchSuccess();
      VFX.triggerCatchBurst(920, 315, true);
      state.caughtSpecies.add(eMon.speciesId);
      setBattleText(t('caught')(monName(eMon.speciesId)));
      eMon.hp = Math.max(Math.round(eMon.maxHp * 0.65), eMon.hp);
      if (state.party.length < 6) {
        state.party.push(eMon);
      } else {
        state.box.push(eMon);
      }
      await wait(1400);
      els.enemySprite.style.opacity = '1';
      els.enemySprite.style.transform = '';
      exitBattleToOverworld();
    } else {
      VFX.triggerCatchBurst(920, 315, false);
      els.catchBall.style.display = 'none';
      els.enemySprite.style.opacity = '1';
      els.enemySprite.style.transform = '';
      setBattleText(t('brokeFree')(monName(eMon.speciesId)));
      await wait(850);
      const eMoveId = eMon.moves[Math.floor(Math.random() * eMon.moves.length)].id;
      await executeMove(false, eMon, pMon, eMoveId);
      if (pMon.hp <= 0) { await handlePlayerFaint(); return; }
      promptPlayerTurn();
    }
  }

  async function handleSwitchPokemon(idx) {
    const b = state.battle;
    if (!b || b.busy || idx === b.playerIdx || state.party[idx].hp <= 0) return;
    b.busy = true;
    disableActions();
    b.playerIdx = idx;
    updateBattleSprites();
    updateBattleCards();
    VFX.spawnSparks(332, 460, '#FFFFFF', '#FFE875', 14, 150);
    setBattleText(t('switchedTo')(monName(state.party[idx].speciesId)));
    await wait(850);
    const eMon = b.enemyTeam[b.enemyIdx];
    const eMoveId = eMon.moves[Math.floor(Math.random() * eMon.moves.length)].id;
    await executeMove(false, eMon, state.party[idx], eMoveId);
    if (state.party[idx].hp <= 0) { await handlePlayerFaint(); return; }
    promptPlayerTurn();
  }

  async function handleRun() {
    const b = state.battle;
    if (!b || b.busy) return;
    if (b.isRival) {
      Sound.click();
      setBattleText(t('noEscape'));
      return;
    }
    b.busy = true;
    disableActions();
    Sound.click();
    setBattleText(t('escaped'));
    await wait(700);
    exitBattleToOverworld();
  }

  function exitBattleToOverworld() {
    state.battle = null;
    els.catchBall.style.display = 'none';
    flashTransition(() => switchScene('overworld'));
  }

  // ============== MAIN LOOP ==============
  function initCanvas() {
    const ctx = els.vfxCanvas.getContext('2d');
    els.vfxCanvas.width = 1280;
    els.vfxCanvas.height = 720;
    let last = performance.now();
    function frame(now) {
      const dt = Math.min(0.05, (now - last) / 1000);
      last = now;
      updateOverworld(dt);
      VFX.update(dt);
      ctx.clearRect(0, 0, 1280, 720);
      VFX.render(ctx, state.scene, now / 1000);
      requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
  }

  // ============== EVENT BINDINGS ==============
  function bindEvents() {
    els.btnStart.addEventListener('click', () => {
      Sound.unlock();
      Sound.click();
      flashTransition(() => switchScene('overworld'));
    });

    els.btnQuickBattle.addEventListener('click', () => {
      Sound.unlock();
      Sound.click();
      const wildPool = ['charmander', 'squirtle', 'bulbasaur', 'eevee', 'gengar', 'pidgey'];
      startWildBattle(wildPool[Math.floor(Math.random() * wildPool.length)], 9);
    });

    els.langBtn.addEventListener('click', () => {
      Sound.click();
      state.lang = state.lang === 'hi' ? 'en' : 'hi';
      applyLanguage();
    });

    els.muteBtn.addEventListener('click', () => {
      Sound.unlock();
      Sound.toggleMute();
      els.muteBtn.textContent = Sound.muted ? '🔇' : '🔊';
      els.muteBtn.setAttribute('aria-label', Sound.muted ? t('soundOff') : t('soundOn'));
    });

    els.owHealPin.addEventListener('click', (e) => {
      e.stopPropagation();
      healAllParty(true);
    });

    els.owRivalPin.addEventListener('click', (e) => {
      e.stopPropagation();
      startRivalBattle();
    });

    // Click / tap anywhere on overworld map to walk smoothly there
    els.owWorldEntities.addEventListener('pointerdown', (e) => {
      if (state.scene !== 'overworld') return;
      if (e.target.closest('button')) return;
      const rect = els.owWorldEntities.getBoundingClientRect();
      const x = (e.clientX - rect.left) / rect.width * OVERWORLD.width;
      const y = (e.clientY - rect.top) / rect.height * OVERWORLD.height;
      // Tapping Pikachu pets it!
      if (dist(x, y, state.pikachuFollow.x, state.pikachuFollow.y) < 42) {
        Sound.pikachuJoy();
        VFX.triggerHeal(state.pikachuFollow.x, state.pikachuFollow.y - 26);
        showToast(t('pikachuLove'));
        return;
      }
      state.targetPoint = { x, y };
    });

    // Keyboard controls
    window.addEventListener('keydown', (e) => {
      if (['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight', 'Space'].includes(e.code) && state.scene === 'overworld') {
        e.preventDefault();
      }
      state.keys.add(e.code);
      if ((e.code === 'KeyE' || e.code === 'Space') && state.scene === 'overworld' && !els.infoDialog.open) {
        triggerInteract();
      }
      if (e.code === 'KeyP' && state.scene === 'overworld' && !els.infoDialog.open) {
        openPartyModal();
      }
    });

    window.addEventListener('keyup', (e) => {
      state.keys.delete(e.code);
    });

    // Touch D-Pad controls
    els.touchPad.querySelectorAll('[data-key]').forEach((btn) => {
      const code = btn.dataset.key;
      const press = (e) => { e.preventDefault(); state.keys.add(code); };
      const release = () => { state.keys.delete(code); };
      btn.addEventListener('pointerdown', press);
      btn.addEventListener('pointerup', release);
      btn.addEventListener('pointerleave', release);
      btn.addEventListener('pointercancel', release);
    });

    const touchAct = $('touchActionBtn');
    if (touchAct) {
      touchAct.addEventListener('click', () => triggerInteract());
    }

    els.modalCloseBtn.addEventListener('click', () => {
      Sound.click();
      els.infoDialog.close();
    });
  }

  function boot() {
    cacheElements();
    setupStaticAssets();
    bindEvents();
    applyLanguage();
    initCanvas();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();
