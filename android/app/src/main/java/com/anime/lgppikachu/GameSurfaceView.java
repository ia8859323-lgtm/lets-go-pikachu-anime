package com.anime.lgppikachu;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.SparseArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 100% Native Android 60 FPS Hardware-Accelerated 2D Anime Game Engine.
 * Zero HTML, Zero WebView. Classic GBA mechanics + 4-dir anime animation + Full Story Mode.
 */
public class GameSurfaceView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final int LW = GameData.LOGICAL_W;
    private static final int LH = GameData.LOGICAL_H;

    private static final int SCENE_TITLE = 0;
    private static final int SCENE_OVERWORLD = 1;
    private static final int SCENE_BATTLE = 2;
    private static final int SCENE_HOF = 3;

    private static final int SUB_NONE = 0;
    private static final int SUB_DIALOG = 1;
    private static final int SUB_MENU = 2;
    private static final int SUB_MART = 3;

    private static class HitBtn {
        final String id;
        final RectF rect;
        HitBtn(String id, float l, float t, float r, float b) {
            this.id = id; this.rect = new RectF(l, t, r, b);
        }
    }

    private final Context ctx;
    private final SoundEngine sound = new SoundEngine();
    private final AnimeCharacterRenderer charDraw = new AnimeCharacterRenderer();
    private final VfxEngine vfx = new VfxEngine();
    private final Random rng = new Random();
    private final Map<String, Bitmap> bitmaps = new HashMap<>();
    private final List<HitBtn> uiButtons = new ArrayList<>();
    private volatile List<HitBtn> hitBtnsSnapshot = Collections.emptyList();
    private final Object dpadLock = new Object();
    private final ConcurrentLinkedQueue<Runnable> pendingActions = new ConcurrentLinkedQueue<>();
    private final SparseArray<String> dpadPointers = new SparseArray<>();

    private Thread renderThread;
    private volatile boolean running = false;
    private float viewScale = 1f, viewOffX = 0f, viewOffY = 0f;
    private float timeSec = 0f;
    private float smokeTimer = 0f;
    private float dustTimer = 0f;
    private float stepTimer = 0f;
    private float transitionAlpha = 0f;
    private Runnable transitionMidAction = null;
    private boolean transitionMidDone = false;

    // Paint objects (reused every frame for 60 FPS zero-GC)
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final RectF rf2 = new RectF();

    // Persistent Game State
    private String lang = "hi";
    private int scene = SCENE_TITLE;
    private int subOverlay = SUB_NONE;
    private int mapId = GameData.MAP_PALLET;
    private int storyStep = 0;
    private int coins = 500;
    private int badges = 0;
    private boolean hasStarter = true;
    private boolean hasSave = false;

    private final List<GameData.Pokemon> party = new ArrayList<>();
    private final List<GameData.Pokemon> box = new ArrayList<>();
    private final Set<String> caughtSpecies = new HashSet<>();
    private final Set<String> defeatedTrainers = new HashSet<>();
    private final Set<String> collectedItems = new HashSet<>();
    private int bagPoke = 8, bagGreat = 3, bagPotion = 4, bagSuper = 1;

    // Overworld Player & Pikachu Follower State
    private float px = 310, py = 540, pWalkPhase = 0f;
    private int pDir = AnimeCharacterRenderer.DIR_DOWN;
    private boolean pWalking = false;
    private float targetX = -1, targetY = -1;
    private float fx = 250, fy = 548, fWalkPhase = 0f;
    private int fDir = AnimeCharacterRenderer.DIR_DOWN;
    private boolean fWalking = false;
    private final List<float[]> trail = new ArrayList<>();
    private float grassCooldown = 0f;
    private String toastText = "";
    private float toastTimer = 0f;

    // Dialogue queue
    private final List<String> dialogQueue = new ArrayList<>();
    private String dialogSpeaker = "";
    private Runnable dialogAfter = null;

    // Battle State Machine
    private boolean bActive = false;
    private boolean bIsTrainer = false;
    private String bTrainerId = null;
    private String bArenaKey = "bg_battle_forest";
    private int bPlayerIdx = 0;
    private final List<GameData.Pokemon> bEnemyTeam = new ArrayList<>();
    private int bEnemyIdx = 0;
    private String bMenu = "main"; // main | fight | bag | party
    private String bPhase = "intro"; // intro | player_turn | anim | ending
    private float bPhaseTimer = 0f;
    private String bMsg = "";
    private String bCallout = "";
    private float bCalloutTimer = 0f;
    private int bCalloutColor = 0xFFFFEA4D;
    private float bCutinTimer = 0f;
    private String bCutinMon = "pikachu";
    private String bCutinMove = "";
    private int bCutinColor = 0xFFFFD21E;
    private float bPlayerLunge = 0f, bEnemyLunge = 0f;
    private float bPlayerHit = 0f, bEnemyHit = 0f;
    private boolean bEnemyFainted = false, bPlayerFainted = false;
    private float bBallProgress = -1f;
    private boolean bBallVisible = false, bBallGreat = false, bBallCaught = false;
    private int bBallWobblesLeft = 0;
    private float bBallWobblePhase = 0f;
    private final List<Runnable> animQueue = new ArrayList<>();

    // Key tracking for emulator/keyboard
    private boolean kUp, kDown, kLeft, kRight;

    public GameSurfaceView(Context context) {
        super(context);
        this.ctx = context;
        getHolder().addCallback(this);
        setFocusable(true);
        setFocusableInTouchMode(true);
        pText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeJoin(Paint.Join.ROUND);
        pStroke.setStrokeCap(Paint.Cap.ROUND);
        loadAssets();
        initNewGameState();
        checkSaveExists();
    }

    private void loadAssets() {
        String[] bgs = {"bg_title", "bg_overworld", "bg_battle_forest", "bg_battle_stadium"};
        for (String k : bgs) loadBmp(k, "bg/" + k + ".jpg");
        String[] spr = {"pikachu_back", "pikachu_front", "charmander", "squirtle",
            "bulbasaur", "eevee", "pidgey", "gengar", "charizard"};
        for (String k : spr) loadBmp(k, "sprites/" + k + ".png");
    }

    private void loadBmp(String key, String assetPath) {
        try (InputStream is = ctx.getAssets().open(assetPath)) {
            Bitmap b = BitmapFactory.decodeStream(is);
            if (b != null) bitmaps.put(key, b);
        } catch (Throwable ignored) {}
    }

    private void initNewGameState() {
        party.clear();
        box.clear();
        caughtSpecies.clear();
        defeatedTrainers.clear();
        collectedItems.clear();
        party.add(GameData.Pokemon.create("pikachu", 8));
        caughtSpecies.add("pikachu");
        bagPoke = 8; bagGreat = 3; bagPotion = 4; bagSuper = 1;
        coins = 500;
        badges = 0;
        storyStep = 0;
        hasStarter = true;
        mapId = GameData.MAP_PALLET;
        px = 290; py = 545; fx = 235; fy = 550;
        pDir = AnimeCharacterRenderer.DIR_DOWN;
        fDir = AnimeCharacterRenderer.DIR_DOWN;
        trail.clear();
        targetX = -1; targetY = -1;
        subOverlay = SUB_NONE;
        dialogQueue.clear();
        bActive = false;
    }

    private void checkSaveExists() {
        SharedPreferences sp = ctx.getSharedPreferences("lgp_anime_save", Context.MODE_PRIVATE);
        hasSave = sp.contains("party");
    }

    private void saveGame(boolean showToast) {
        try {
            SharedPreferences.Editor ed = ctx.getSharedPreferences("lgp_anime_save", Context.MODE_PRIVATE).edit();
            ed.putString("lang", lang);
            ed.putInt("mapId", mapId);
            ed.putInt("storyStep", storyStep);
            ed.putInt("coins", coins);
            ed.putInt("badges", badges);
            ed.putFloat("px", px);
            ed.putFloat("py", py);
            ed.putInt("bagPoke", bagPoke);
            ed.putInt("bagGreat", bagGreat);
            ed.putInt("bagPotion", bagPotion);
            ed.putInt("bagSuper", bagSuper);
            ed.putString("caught", joinSet(caughtSpecies));
            ed.putString("defeated", joinSet(defeatedTrainers));
            ed.putString("items", joinSet(collectedItems));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < party.size(); i++) {
                GameData.Pokemon m = party.get(i);
                if (i > 0) sb.append(";");
                sb.append(m.speciesId).append(",").append(m.level).append(",")
                  .append(m.xp).append(",").append(m.hp).append(",").append(m.maxHp);
            }
            ed.putString("party", sb.toString());
            ed.apply();
            hasSave = true;
            if (showToast) toast(hi() ? "गेम सेव हो गया! ✓" : "Game saved! ✓");
        } catch (Throwable ignored) {}
    }

    private void loadGame() {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("lgp_anime_save", Context.MODE_PRIVATE);
            if (!sp.contains("party")) return;
            lang = sp.getString("lang", "hi");
            mapId = sp.getInt("mapId", GameData.MAP_PALLET);
            storyStep = sp.getInt("storyStep", 0);
            coins = sp.getInt("coins", 500);
            badges = sp.getInt("badges", 0);
            px = sp.getFloat("px", 310);
            py = sp.getFloat("py", 545);
            fx = px - 48; fy = py + 6;
            bagPoke = sp.getInt("bagPoke", 8);
            bagGreat = sp.getInt("bagGreat", 3);
            bagPotion = sp.getInt("bagPotion", 4);
            bagSuper = sp.getInt("bagSuper", 1);
            caughtSpecies.clear(); addSplit(caughtSpecies, sp.getString("caught", "pikachu"));
            defeatedTrainers.clear(); addSplit(defeatedTrainers, sp.getString("defeated", ""));
            collectedItems.clear(); addSplit(collectedItems, sp.getString("items", ""));
            party.clear();
            String ps = sp.getString("party", "");
            if (!ps.isEmpty()) {
                for (String rec : ps.split(";")) {
                    String[] f = rec.split(",");
                    if (f.length >= 5) {
                        GameData.Pokemon m = GameData.Pokemon.create(f[0], Integer.parseInt(f[1]));
                        m.xp = Integer.parseInt(f[2]);
                        m.hp = Math.min(m.maxHp, Integer.parseInt(f[3]));
                        party.add(m);
                    }
                }
            }
            if (party.isEmpty()) party.add(GameData.Pokemon.create("pikachu", 8));
            trail.clear();
            switchScene(SCENE_OVERWORLD);
            toast(hi() ? "सेव गेम लोड हो गया!" : "Save loaded!");
        } catch (Throwable e) {
            initNewGameState();
            switchScene(SCENE_OVERWORLD);
        }
    }

    private String joinSet(Set<String> s) {
        StringBuilder b = new StringBuilder();
        boolean first = true;
        for (String v : s) { if (!first) b.append(","); b.append(v); first = false; }
        return b.toString();
    }

    private void addSplit(Set<String> s, String csv) {
        if (csv == null || csv.isEmpty()) return;
        for (String v : csv.split(",")) if (!v.isEmpty()) s.add(v);
    }

    private boolean hi() { return "hi".equals(lang); }

    private void toast(String msg) {
        toastText = msg;
        toastTimer = 2.8f;
    }

    private void startTransition(Runnable mid) {
        transitionAlpha = 0.01f;
        transitionMidAction = mid;
        transitionMidDone = false;
    }

    private void switchScene(int next) {
        scene = next;
        subOverlay = SUB_NONE;
        if (next == SCENE_TITLE) sound.startBgm("title");
        else if (next == SCENE_OVERWORLD) sound.startBgm("overworld");
        else if (next == SCENE_BATTLE) sound.startBgm(bIsTrainer ? "stadium" : "battle");
        else if (next == SCENE_HOF) {
            sound.victory();
            vfx.spawnConfetti();
        }
    }

    // ============== LIFECYCLE ==============
    @Override
    public void surfaceCreated(SurfaceHolder holder) { resumeGame(); }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        float sx = (float) width / LW;
        float sy = (float) height / LH;
        viewScale = Math.min(sx, sy);
        viewOffX = (width - LW * viewScale) / 2f;
        viewOffY = (height - LH * viewScale) / 2f;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) { pauseGame(); }

    public synchronized void resumeGame() {
        if (running) return;
        running = true;
        if (scene == SCENE_TITLE) sound.startBgm("title");
        else if (scene == SCENE_OVERWORLD) sound.startBgm("overworld");
        else if (scene == SCENE_BATTLE) sound.startBgm(bIsTrainer ? "stadium" : "battle");
        renderThread = new Thread(this, "LGP-Anime-Loop");
        renderThread.start();
    }

    public synchronized void pauseGame() {
        running = false;
        sound.stopBgm();
        if (renderThread != null) {
            try { renderThread.join(400); } catch (InterruptedException ignored) {}
            renderThread = null;
        }
    }

    public void releaseResources() {
        pauseGame();
        sound.release();
    }

    public boolean handleBack() {
        if (subOverlay != SUB_NONE) {
            pendingActions.add(() -> { subOverlay = SUB_NONE; sound.click(); });
            return true;
        }
        if (scene == SCENE_BATTLE && !"main".equals(bMenu) && "player_turn".equals(bPhase)) {
            pendingActions.add(() -> { bMenu = "main"; sound.click(); });
            return true;
        }
        if (scene == SCENE_OVERWORLD) {
            pendingActions.add(() -> { saveGame(true); switchScene(SCENE_TITLE); });
            return true;
        }
        return false;
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        SurfaceHolder holder = getHolder();
        while (running) {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
            last = now;
            update(dt);
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    synchronized (holder) { renderFrame(c); }
                }
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (Throwable ignored) {}
                }
            }
            long elapsedMs = (System.nanoTime() - now) / 1_000_000L;
            if (elapsedMs < 15) {
                try { Thread.sleep(15 - elapsedMs); } catch (InterruptedException ignored) {}
            }
        }
    }

    // ============== UPDATE LOOP ==============
    private void update(float dt) {
        Runnable act;
        while ((act = pendingActions.poll()) != null) {
            try { act.run(); } catch (Throwable ignored) {}
        }
        timeSec += dt;
        vfx.update(dt);
        if (toastTimer > 0) toastTimer = Math.max(0, toastTimer - dt);

        if (transitionAlpha > 0f) {
            if (!transitionMidDone) {
                transitionAlpha += dt * 3.0f;
                if (transitionAlpha >= 1f) {
                    transitionAlpha = 1f;
                    transitionMidDone = true;
                    if (transitionMidAction != null) {
                        Runnable r = transitionMidAction;
                        transitionMidAction = null;
                        r.run();
                    }
                }
            } else {
                transitionAlpha = Math.max(0f, transitionAlpha - dt * 2.6f);
            }
        }

        if (scene == SCENE_OVERWORLD && subOverlay == SUB_NONE && transitionAlpha == 0f) {
            updateOverworld(dt);
        } else if (scene == SCENE_BATTLE) {
            updateBattle(dt);
        }
    }

    private void updateOverworld(float dt) {
        GameData.MapDef map = GameData.MAPS.get(mapId);

        if (mapId == GameData.MAP_ROUTE1) {
            smokeTimer += dt;
            if (smokeTimer > 0.45f) { smokeTimer = 0; vfx.spawnSmoke(140, 128); }
        }

        float vx = 0, vy = 0;
        boolean u = kUp, d = kDown, l = kLeft, r = kRight;
        synchronized (dpadLock) {
            for (int i = 0; i < dpadPointers.size(); i++) {
                String dir = dpadPointers.valueAt(i);
                if ("UP".equals(dir)) u = true;
                if ("DOWN".equals(dir)) d = true;
                if ("LEFT".equals(dir)) l = true;
                if ("RIGHT".equals(dir)) r = true;
            }
        }
        if (l) vx -= 1;
        if (r) vx += 1;
        if (u) vy -= 1;
        if (d) vy += 1;

        if (vx != 0 || vy != 0) {
            targetX = -1; targetY = -1;
            float len = (float) Math.hypot(vx, vy);
            vx /= len; vy /= len;
        } else if (targetX >= 0) {
            float dx = targetX - px, dy = targetY - py;
            float dist = (float) Math.hypot(dx, dy);
            if (dist > 8f) { vx = dx / dist; vy = dy / dist; }
            else { targetX = -1; targetY = -1; }
        }

        boolean moved = false;
        float speed = 235f;
        if (vx != 0 || vy != 0) {
            if (Math.abs(vx) > Math.abs(vy)) {
                pDir = vx < 0 ? AnimeCharacterRenderer.DIR_LEFT : AnimeCharacterRenderer.DIR_RIGHT;
            } else {
                pDir = vy < 0 ? AnimeCharacterRenderer.DIR_UP : AnimeCharacterRenderer.DIR_DOWN;
            }
            float nx = px + vx * speed * dt;
            float ny = py + vy * speed * dt;
            if (!isBlocked(map, nx, py)) { px = nx; moved = true; }
            if (!isBlocked(map, px, ny)) { py = ny; moved = true; }
        }

        pWalking = moved;
        if (moved) {
            pWalkPhase += dt * 11f;
            dustTimer += dt;
            if (dustTimer > 0.16f) { dustTimer = 0; vfx.spawnDust(px, py); }
            stepTimer += dt;
            if (stepTimer > 0.25f) { stepTimer = 0; sound.step(); }

            trail.add(0, new float[]{px, py, pDir});
            if (trail.size() > 28) trail.remove(trail.size() - 1);
            float[] followPt = trail.get(Math.min(12, trail.size() - 1));
            float fdx = followPt[0] - fx, fdy = followPt[1] - fy;
            if (Math.hypot(fdx, fdy) > 4f) {
                fx += fdx * Math.min(1f, dt * 8.5f);
                fy += fdy * Math.min(1f, dt * 8.5f);
                fDir = (int) followPt[2];
                fWalking = true;
                fWalkPhase += dt * 12f;
            } else {
                fWalking = false;
            }

            // Pick up route item Pokéballs!
            for (GameData.ItemSpot it : map.items) {
                if (!collectedItems.contains(it.id) && Math.hypot(px - it.x, py - it.y) < 42f) {
                    collectedItems.add(it.id);
                    addItem(it.itemKey, it.qty);
                    sound.itemGet();
                    vfx.spawnHeal(it.x, it.y);
                    toast((hi() ? "मिला: " : "Found: ") + it.qty + "× " + itemLabel(it.itemKey));
                    saveGame(false);
                }
            }

            // Map Portals!
            for (GameData.Portal po : map.portals) {
                if (Math.hypot(px - po.x, py - po.y) < po.r * 0.72f) {
                    if (storyStep < po.minStoryStep) {
                        targetX = -1;
                        px -= 24f;
                        toast(hi() ? "पहले प्रोफ़ेसर ओक और राइवल ब्लू से मिलें!" : "Meet Prof. Oak & Rival Blue first!");
                    } else {
                        targetX = -1;
                        final GameData.Portal fp = po;
                        startTransition(() -> {
                            mapId = fp.targetMap;
                            px = fp.targetX; py = fp.targetY;
                            fx = px - 42; fy = py + 6;
                            trail.clear();
                            toast(hi() ? GameData.MAPS.get(mapId).nameHi : GameData.MAPS.get(mapId).nameEn);
                            saveGame(false);
                        });
                    }
                    return;
                }
            }

            // Tall Grass Wild Encounters!
            grassCooldown = Math.max(0f, grassCooldown - dt);
            if (grassCooldown <= 0f) {
                for (GameData.GrassZone gz : map.grass) {
                    if (gz.contains(px, py) && rng.nextFloat() < dt * 0.68f) {
                        grassCooldown = 2.6f;
                        targetX = -1;
                        String sp = gz.pool[rng.nextInt(gz.pool.length)];
                        int lv = gz.minLv + rng.nextInt(Math.max(1, gz.maxLv - gz.minLv + 1));
                        startWildBattle(sp, lv, map.battleBgKey);
                        return;
                    }
                }
            }
        } else {
            fWalking = false;
            grassCooldown = Math.max(0f, grassCooldown - dt);
        }
    }

    private boolean isBlocked(GameData.MapDef map, float x, float y) {
        if (x < map.minX || x > map.maxX || y < map.minY || y > map.maxY) return true;
        for (GameData.Obstacle o : map.obstacles) if (o.contains(x, y)) return true;
        return false;
    }

    private void addItem(String key, int qty) {
        if ("pokeball".equals(key)) bagPoke += qty;
        else if ("greatball".equals(key)) bagGreat += qty;
        else if ("potion".equals(key)) bagPotion += qty;
        else if ("superpotion".equals(key)) bagSuper += qty;
    }

    private String itemLabel(String key) {
        if ("pokeball".equals(key)) return hi() ? "पोकेबॉल" : "Poké Ball";
        if ("greatball".equals(key)) return hi() ? "ग्रेट बॉल" : "Great Ball";
        if ("potion".equals(key)) return hi() ? "पोशन" : "Potion";
        return hi() ? "सुपर पोशन" : "Super Potion";
    }

    private void interactNearest() {
        if (scene != SCENE_OVERWORLD || subOverlay != SUB_NONE) return;
        GameData.MapDef map = GameData.MAPS.get(mapId);

        // Check NPCs within 95px
        GameData.Npc best = null;
        float bestD = 98f;
        for (GameData.Npc n : map.npcs) {
            float d = (float) Math.hypot(px - n.x, py - n.y);
            if (d < bestD) { bestD = d; best = n; }
        }
        if (best != null) {
            talkToNpc(best);
            return;
        }

        // Check portals within 95px
        for (GameData.Portal po : map.portals) {
            if (Math.hypot(px - po.x, py - po.y) < 95f) {
                if (storyStep < po.minStoryStep) {
                    toast(hi() ? "पहले पैलेट हिल की कहानी पूरी करें!" : "Finish Pallet Hill story first!");
                } else {
                    final GameData.Portal fp = po;
                    startTransition(() -> {
                        mapId = fp.targetMap; px = fp.targetX; py = fp.targetY;
                        fx = px - 42; fy = py + 6; trail.clear(); saveGame(false);
                    });
                }
                return;
            }
        }

        // Otherwise pet partner Pikachu!
        sound.pikaJoy();
        vfx.spawnHeal(fx, fy - 35);
        toast(hi() ? "पिका-पिका! पिकाचू बहुत खुश है! ⚡❤️" : "Pika-pika! Pikachu loves you! ⚡❤️");
    }

    private void talkToNpc(GameData.Npc n) {
        sound.click();
        String spName = hi() ? n.nameHi : n.nameEn;
        if ("mom".equals(n.id)) {
            if (storyStep == 0) {
                storyStep = 1;
                bagPoke = Math.max(bagPoke, 8);
                saveGame(false);
                openDialog(spName, new String[]{
                    hi() ? "गुड मॉर्निंग! आज तुम्हारा बड़ा दिन है — प्रोफ़ेसर ओक तुम्हें बाहर मैदान में बुला रहे हैं।"
                         : "Good morning! Today is your big day — Prof. Oak is waiting ahead in the meadow!",
                    hi() ? "ये पोकेबॉल और पोशन अपने साथ रख लो। बेस्ट ऑफ़ लक!"
                         : "Take these Poké Balls and Potions with you. Good luck on your journey!"
                }, null);
            } else {
                healTeam();
                openDialog(spName, new String[]{
                    hi() ? "थोड़ा आराम कर लो! तुम्हारी पूरी टीम ठीक हो गई! ✨"
                         : "Rest for a moment! Your whole team is fully healed! ✨"
                }, null);
            }
        } else if ("oak".equals(n.id)) {
            if (storyStep <= 1) {
                storyStep = 2;
                saveGame(false);
                vfx.spawnHeal(fx, fy - 30);
                openDialog(spName, new String[]{
                    hi() ? "अरे आ गए! यह तुम्हारा साथी 'पिकाचू' है — बिल्कुल निडर और इलेक्ट्रिक पावर से भरा!"
                         : "Welcome! This is your partner Pikachu — brave, loyal, and bursting with electric energy!",
                    hi() ? "आगे खड़े राइवल ब्लू को चुनौती दो, फिर रूट 1 और विरिडियन वन से ग्रैंड स्टेडियम पहुँचो!"
                         : "Challenge Rival Blue ahead, then travel through Route 1 and Viridian Forest to the Grand Stadium!"
                }, null);
            } else {
                openDialog(spName, new String[]{
                    hi() ? "पकड़े गए पोकेमॉन: " + caughtSpecies.size() + "/8 — ऐसे ही आगे बढ़ते रहो!"
                         : "Pokémon caught: " + caughtSpecies.size() + "/8 — keep exploring!"
                }, null);
            }
        } else if ("nurse".equals(n.id) || "nurse_st".equals(n.id)) {
            healTeam();
            openDialog(spName, new String[]{
                hi() ? "आपके सारे पोकेमॉन पूरी तरह ठीक हो गए हैं! ✨"
                     : "All of your Pokémon are restored to full health! ✨"
            }, null);
        } else if ("mart".equals(n.id)) {
            subOverlay = SUB_MART;
        } else if (n.trainerId != null) {
            GameData.TrainerTeam tr = GameData.TRAINERS.get(n.trainerId);
            boolean already = defeatedTrainers.contains(tr.id);
            if ("rival_final".equals(tr.id) && !defeatedTrainers.contains("gym_vikram")) {
                openDialog(spName, new String[]{
                    hi() ? "पहले जिम लीडर विक्रम को हराकर स्टेडियम बैज जीतकर आओ, फिर मुझसे फ़ाइनल लड़ना!"
                         : "Defeat Gym Leader Vikram to earn the Stadium Badge first — then face me in the Final!"
                }, null);
                return;
            }
            if (already && !"rival_final".equals(tr.id)) {
                openDialog(spName, new String[]{
                    hi() ? "वाह! पिछला मैच बहुत मज़ेदार था। क्या फिर से रिमैच करना चाहते हो?"
                         : "That was an awesome battle! Ready for a friendly rematch?"
                }, () -> startTrainerBattle(tr));
            } else {
                String intro = hi()
                    ? (tr.id.equals("rival_champion") ? "ग्रैंड फ़ाइनल में स्वागत है! मेरा चारीज़ार्ड तुम्हारे लिए तैयार है!"
                       : tr.id.equals("gym_vikram") ? "मैं जिम लीडर विक्रम हूँ! इस स्टेडियम का बैज जीतना आसान नहीं होगा!"
                       : "चलो एक शानदार ऐनिमे बैटल करते हैं!")
                    : (tr.id.equals("rival_champion") ? "Welcome to the Grand Final! My Charizard is unstoppable!"
                       : tr.id.equals("gym_vikram") ? "I'm Gym Leader Vikram! Prove you deserve the Stadium Badge!"
                       : "Let's have an awesome anime Pokémon battle!");
                openDialog(spName, new String[]{intro}, () -> startTrainerBattle(tr));
            }
        }
    }

    private void healTeam() {
        for (GameData.Pokemon m : party) m.fullHeal();
        if (bagPoke < 5) bagPoke = 6;
        sound.heal();
        vfx.spawnHeal(px, py - 30);
    }

    private void openDialog(String speaker, String[] lines, Runnable after) {
        dialogSpeaker = speaker;
        dialogQueue.clear();
        for (String l : lines) dialogQueue.add(l);
        dialogAfter = after;
        subOverlay = SUB_DIALOG;
    }

    private void advanceDialog() {
        sound.click();
        if (!dialogQueue.isEmpty()) dialogQueue.remove(0);
        if (dialogQueue.isEmpty()) {
            subOverlay = SUB_NONE;
            Runnable r = dialogAfter;
            dialogAfter = null;
            if (r != null) r.run();
        }
    }

    // ============== BATTLE LOGIC ==============
    private void startWildBattle(String spId, int lv, String bgKey) {
        sound.encounter();
        bIsTrainer = false;
        bTrainerId = null;
        bArenaKey = bgKey;
        bEnemyTeam.clear();
        bEnemyTeam.add(GameData.Pokemon.create(spId, lv));
        beginBattleSetup();
    }

    private void startTrainerBattle(GameData.TrainerTeam tr) {
        sound.encounter();
        bIsTrainer = true;
        bTrainerId = tr.id;
        bArenaKey = "bg_battle_stadium";
        bEnemyTeam.clear();
        for (int i = 0; i < tr.species.length; i++) {
            bEnemyTeam.add(GameData.Pokemon.create(tr.species[i], tr.levels[i]));
        }
        beginBattleSetup();
    }

    private void beginBattleSetup() {
        if (firstHealthyIdx() < 0) healTeam();
        startTransition(() -> {
            bActive = true;
            bPlayerIdx = Math.max(0, firstHealthyIdx());
            bEnemyIdx = 0;
            bEnemyFainted = false;
            bPlayerFainted = false;
            bBallVisible = false;
            bBallProgress = -1f;
            bBallWobblesLeft = 0;
            bCutinTimer = 0f;
            bMenu = "main";
            bPhase = "intro";
            bPhaseTimer = 1.4f;
            animQueue.clear();
            GameData.Pokemon e = bEnemyTeam.get(0);
            String en = GameData.SPECIES.get(e.speciesId).name(lang);
            bMsg = bIsTrainer
                ? (hi() ? GameData.TRAINERS.get(bTrainerId).nameHi + " ने " + en + " को भेजा!" : GameData.TRAINERS.get(bTrainerId).nameEn + " sent out " + en + "!")
                : (hi() ? "जंगली " + en + " सामने आया!" : "A wild " + en + " appeared!");
            vfx.spawnSpeedLines(0.75f);
            switchScene(SCENE_BATTLE);
        });
    }

    private int firstHealthyIdx() {
        for (int i = 0; i < party.size(); i++) if (party.get(i).hp > 0) return i;
        return -1;
    }

    private void updateBattle(float dt) {
        bPlayerLunge = Math.max(0f, bPlayerLunge - dt * 3.0f);
        bEnemyLunge = Math.max(0f, bEnemyLunge - dt * 3.0f);
        bPlayerHit = Math.max(0f, bPlayerHit - dt * 2.5f);
        bEnemyHit = Math.max(0f, bEnemyHit - dt * 2.5f);
        bCalloutTimer = Math.max(0f, bCalloutTimer - dt);
        bCutinTimer = Math.max(0f, bCutinTimer - dt);

        if (bBallVisible && bBallProgress >= 0f && bBallProgress < 1f) {
            bBallProgress = Math.min(1f, bBallProgress + dt * 2.3f);
            if (bBallProgress >= 1f) {
                vfx.flash(0xFFFFFFFF, 0.35f);
                bBallWobblePhase = 0f;
            }
        } else if (bBallVisible && bBallWobblesLeft > 0 && bBallProgress >= 1f) {
            bBallWobblePhase += dt;
            if (bBallWobblePhase > 0.62f) {
                bBallWobblePhase = 0f;
                bBallWobblesLeft--;
                sound.ballWobble();
            }
        }

        if ("intro".equals(bPhase)) {
            bPhaseTimer -= dt;
            if (bPhaseTimer <= 0f) enterPlayerTurn();
        } else if ("anim".equals(bPhase)) {
            bPhaseTimer -= dt;
            if (bPhaseTimer <= 0f) {
                if (!animQueue.isEmpty()) {
                    Runnable step = animQueue.remove(0);
                    step.run();
                } else {
                    enterPlayerTurn();
                }
            }
        }
    }

    private void enterPlayerTurn() {
        if (!bActive || bEnemyTeam.isEmpty() || bPlayerIdx >= party.size()) return;
        bPhase = "player_turn";
        bMenu = "main";
        GameData.Pokemon pm = party.get(bPlayerIdx);
        String n = GameData.SPECIES.get(pm.speciesId).name(lang);
        bMsg = hi() ? n + " क्या करेगा?" : "What will " + n + " do?";
    }

    private void queueStep(float delaySec, Runnable r) {
        animQueue.add(() -> {
            r.run();
            bPhaseTimer = delaySec;
        });
    }

    private void startAnimQueue() {
        bPhase = "anim";
        if (!animQueue.isEmpty()) {
            Runnable first = animQueue.remove(0);
            first.run();
            // bPhaseTimer set by first step if not set
            if (bPhaseTimer <= 0f) bPhaseTimer = 0.7f;
        } else enterPlayerTurn();
    }

    private void onPlayerChooseMove(String moveId) {
        if (!"player_turn".equals(bPhase)) return;
        GameData.Pokemon pm = party.get(bPlayerIdx);
        GameData.Pokemon em = bEnemyTeam.get(bEnemyIdx);
        GameData.MoveSlot slot = null;
        for (GameData.MoveSlot ms : pm.moves) if (ms.id.equals(moveId)) slot = ms;
        if (slot != null && slot.pp <= 0) return;
        if (slot != null) slot.pp--;

        String eMoveId = em.moves.get(rng.nextInt(em.moves.size())).id;
        boolean pFirst = GameData.MOVES.get(moveId).priority > GameData.MOVES.get(eMoveId).priority || pm.spd >= em.spd;

        animQueue.clear();
        if (pFirst) {
            enqueueMove(true, pm, em, moveId);
            enqueuePostCheck(em, pm, true, eMoveId);
        } else {
            enqueueMove(false, em, pm, eMoveId);
            enqueuePostCheck(pm, em, false, moveId);
        }
        startAnimQueue();
    }

    private void enqueueMove(boolean isPlayer, GameData.Pokemon atk, GameData.Pokemon def, String moveId) {
        GameData.Move mv = GameData.MOVES.get(moveId);
        String atkName = GameData.SPECIES.get(atk.speciesId).name(lang);
        int col = GameData.TYPE_COLOR.get(mv.type);

        if (mv.cutin) {
            queueStep(0.75f, () -> {
                bMsg = hi() ? atkName + " ने " + mv.name(lang) + " का इस्तेमाल किया!" : atkName + " used " + mv.name(lang) + "!";
                bCutinMon = atk.speciesId;
                bCutinMove = mv.name(lang);
                bCutinColor = col;
                bCutinTimer = 0.85f;
                vfx.spawnSpeedLines(0.7f);
                sound.click();
            });
        }
        queueStep(0.85f, () -> {
            if (def.hp <= 0 || atk.hp <= 0) { bPhaseTimer = 0.05f; return; }
            bMsg = hi() ? atkName + " ने " + mv.name(lang) + " का इस्तेमाल किया!" : atkName + " used " + mv.name(lang) + "!";
            if (isPlayer) bPlayerLunge = 1f; else bEnemyLunge = 1f;
            float fx0 = isPlayer ? 355 : 895, fy0 = isPlayer ? 430 : 365;
            float tx = isPlayer ? 895 : 355, ty = isPlayer ? 365 : 430;
            sound.attack(mv.type);
            vfx.spawnAttack(mv.fx, fx0, fy0, tx, ty, col);

            float mult = GameData.typeMultiplier(mv.type, GameData.SPECIES.get(def.speciesId).type);
            float crit = rng.nextFloat() < 0.14f ? 1.5f : 1.0f;
            float rand = 0.88f + rng.nextFloat() * 0.22f;
            int dmg = Math.max(8, Math.round(((atk.level * 0.45f + 2f) * mv.power * ((float) atk.atk / Math.max(25, def.def)) / 24f + 5f) * mult * crit * rand));
            def.hp = Math.max(0, def.hp - dmg);
            if (isPlayer) bEnemyHit = 1f; else bPlayerHit = 1f;
            sound.hit(mult > 1.2f || crit > 1f);
            if (mult > 1.2f || crit > 1f || mv.power >= 75) vfx.shake(0.32f);

            if (mult > 1.2f) {
                bCallout = "-" + dmg + "  " + (hi() ? "सुपर इफेक्टिव!" : "SUPER EFFECTIVE!");
                bCalloutColor = 0xFFFFEA3B;
            } else if (crit > 1f) {
                bCallout = "-" + dmg + "  " + (hi() ? "क्रिटिकल हिट!" : "CRITICAL!");
                bCalloutColor = 0xFFFF9B42;
            } else if (mult < 0.9f) {
                bCallout = "-" + dmg + "  " + (hi() ? "असर कम रहा..." : "Not very effective");
                bCalloutColor = 0xFFE2E8F0;
            } else {
                bCallout = "-" + dmg;
                bCalloutColor = 0xFFFFFFFF;
            }
            bCalloutTimer = 0.95f;
        });
    }

    private void enqueuePostCheck(GameData.Pokemon firstTarget, GameData.Pokemon firstAttacker,
                                  boolean playerWentFirst, String secondMoveId) {
        queueStep(0.6f, () -> {
            if (firstTarget.hp <= 0) {
                animQueue.clear();
                if (playerWentFirst) handleEnemyFainted(); else handlePlayerFainted();
                bPhaseTimer = 0.8f;
            } else {
                bPhaseTimer = 0.05f;
            }
        });
        enqueueMove(!playerWentFirst, firstTarget, firstAttacker, secondMoveId);
        queueStep(0.6f, () -> {
            if (firstAttacker.hp <= 0) {
                animQueue.clear();
                if (playerWentFirst) handlePlayerFainted(); else handleEnemyFainted();
                bPhaseTimer = 0.8f;
            } else {
                bPhaseTimer = 0.05f;
            }
        });
    }

    private void handleEnemyFainted() {
        bEnemyFainted = true;
        GameData.Pokemon pm = party.get(bPlayerIdx);
        GameData.Pokemon em = bEnemyTeam.get(bEnemyIdx);
        String en = GameData.SPECIES.get(em.speciesId).name(lang);
        String pn = GameData.SPECIES.get(pm.speciesId).name(lang);
        bMsg = hi() ? en + " हार गया!" : en + " fainted!";
        int xpGain = em.level * 28 + 26;
        pm.xp += xpGain;
        coins += em.level * 25;

        queueStep(0.95f, () -> {
            bMsg = hi() ? pn + " जीत गया! +" + xpGain + " XP!" : pn + " gained +" + xpGain + " XP!";
            if (pm.xp >= pm.xpToNext) {
                pm.xp -= pm.xpToNext;
                pm.level++;
                pm.xpToNext = pm.level * 42 + 30;
                pm.maxHp += 10;
                pm.hp = Math.min(pm.maxHp, pm.hp + 18);
                pm.atk += 5; pm.def += 4; pm.spd += 5;
                sound.levelUp();
                vfx.spawnHeal(355, 430);
                bCallout = "LEVEL UP! Lv." + pm.level;
                bCalloutColor = 0xFFFFE44D;
                bCalloutTimer = 1.15f;
                bMsg = hi() ? pn + " का लेवल बढ़कर Lv." + pm.level + " हो गया!" : pn + " grew to Lv." + pm.level + "!";
            }
        });

        queueStep(1.05f, () -> {
            if (bIsTrainer && bEnemyIdx + 1 < bEnemyTeam.size()) {
                bEnemyIdx++;
                bEnemyFainted = false;
                GameData.Pokemon nxt = bEnemyTeam.get(bEnemyIdx);
                String nn = GameData.SPECIES.get(nxt.speciesId).name(lang);
                bMsg = hi() ? GameData.TRAINERS.get(bTrainerId).nameHi + " ने " + nn + " को भेजा!"
                            : GameData.TRAINERS.get(bTrainerId).nameEn + " sent out " + nn + "!";
                vfx.spawnSparks(895, 365, 0xFFFFFFFF, 0xFFFFD84D, 16, 180);
            } else {
                sound.victory();
                if (bIsTrainer) {
                    GameData.TrainerTeam tr = GameData.TRAINERS.get(bTrainerId);
                    defeatedTrainers.add(tr.id);
                    coins += tr.rewardCoins;
                    if (tr.givesBadge && badges < 2) badges++;
                    if (storyStep < tr.storyAdvanceTo) storyStep = tr.storyAdvanceTo;
                    saveGame(false);
                    if ("rival_champion".equals(tr.id)) {
                        bActive = false;
                        startTransition(() -> switchScene(SCENE_HOF));
                        return;
                    }
                    bActive = false;
                    startTransition(() -> {
                        switchScene(SCENE_OVERWORLD);
                        toast(hi() ? "जीत! +" + tr.rewardCoins + " कॉइन मिले!" : "Victory! Earned " + tr.rewardCoins + " Coins!");
                    });
                } else {
                    saveGame(false);
                    bActive = false;
                    startTransition(() -> switchScene(SCENE_OVERWORLD));
                }
            }
        });
    }

    private void handlePlayerFainted() {
        bPlayerFainted = true;
        GameData.Pokemon pm = party.get(bPlayerIdx);
        bMsg = hi() ? GameData.SPECIES.get(pm.speciesId).name(lang) + " थक गया!"
                    : GameData.SPECIES.get(pm.speciesId).name(lang) + " fainted!";
        queueStep(1.0f, () -> {
            int nxt = firstHealthyIdx();
            if (nxt >= 0) {
                bPlayerIdx = nxt;
                bPlayerFainted = false;
                bMsg = hi() ? "जाओ, " + GameData.SPECIES.get(party.get(nxt).speciesId).name(lang) + "!"
                            : "Go, " + GameData.SPECIES.get(party.get(nxt).speciesId).name(lang) + "!";
            } else {
                healTeam();
                bActive = false;
                startTransition(() -> {
                    switchScene(SCENE_OVERWORLD);
                    toast(hi() ? "पूरी टीम हील हो गई! दोबारा कोशिश करें!" : "Team healed! Try again!");
                });
            }
        });
    }

    private void onPlayerUseItem(String key) {
        if (!"player_turn".equals(bPhase)) return;
        GameData.Pokemon pm = party.get(bPlayerIdx);
        GameData.Pokemon em = bEnemyTeam.get(bEnemyIdx);

        if ("potion".equals(key) || "superpotion".equals(key)) {
            int cnt = "superpotion".equals(key) ? bagSuper : bagPotion;
            if (cnt <= 0) return;
            if ("superpotion".equals(key)) bagSuper--; else bagPotion--;
            int amt = "superpotion".equals(key) ? 100 : 45;
            pm.hp = Math.min(pm.maxHp, pm.hp + amt);
            sound.heal();
            vfx.spawnHeal(355, 430);
            animQueue.clear();
            queueStep(0.8f, () -> {
                bMsg = hi() ? "+" + amt + " HP ठीक हुआ!" : "Restored +" + amt + " HP!";
                bCallout = "+" + amt + " HP";
                bCalloutColor = 0xFF4BFF91;
                bCalloutTimer = 0.9f;
            });
            String eMove = em.moves.get(rng.nextInt(em.moves.size())).id;
            enqueueMove(false, em, pm, eMove);
            queueStep(0.5f, () -> { if (pm.hp <= 0) { animQueue.clear(); handlePlayerFainted(); } });
            startAnimQueue();
            return;
        }

        // Pokéball throw!
        if (bIsTrainer) {
            bMsg = hi() ? "ट्रेनर का पोकेमॉन नहीं पकड़ सकते!" : "Can't catch a trainer's Pokémon!";
            return;
        }
        boolean great = "greatball".equals(key);
        if (great ? bagGreat <= 0 : bagPoke <= 0) return;
        if (great) bagGreat--; else bagPoke--;

        float hpRatio = (float) em.hp / em.maxHp;
        float chance = Math.min(0.95f, Math.max(0.30f, GameData.SPECIES.get(em.speciesId).catchRate * (great ? 1.5f : 1.0f) * (1.28f - hpRatio * 0.72f)));
        bBallCaught = rng.nextFloat() < chance;
        bBallGreat = great;
        bBallVisible = true;
        bBallProgress = 0f;
        bBallWobblesLeft = bBallCaught ? 3 : 2;
        sound.ballThrow();

        animQueue.clear();
        queueStep(bBallWobblesLeft * 0.65f + 0.55f, () -> {
            bMsg = hi() ? itemLabel(key) + " फेंकी!" : "Threw a " + itemLabel(key) + "!";
        });
        queueStep(1.25f, () -> {
            if (bBallCaught) {
                sound.catchSuccess();
                vfx.spawnCatchBurst(895, 365, true);
                caughtSpecies.add(em.speciesId);
                em.hp = Math.max(Math.round(em.maxHp * 0.7f), em.hp);
                if (party.size() < 6) party.add(em);
                else box.add(em);
                bMsg = hi() ? "शाबाश! " + GameData.SPECIES.get(em.speciesId).name(lang) + " पकड़ा गया!"
                            : "Gotcha! " + GameData.SPECIES.get(em.speciesId).name(lang) + " was caught!";
                saveGame(false);
                queueStep(0.9f, () -> {
                    bBallVisible = false;
                    bActive = false;
                    startTransition(() -> switchScene(SCENE_OVERWORLD));
                });
            } else {
                vfx.spawnCatchBurst(895, 365, false);
                bBallVisible = false;
                bMsg = hi() ? "अरे! बाहर निकल गया!" : "Oh no! It broke free!";
                String eMove = em.moves.get(rng.nextInt(em.moves.size())).id;
                enqueueMove(false, em, pm, eMove);
                queueStep(0.5f, () -> { if (pm.hp <= 0) { animQueue.clear(); handlePlayerFainted(); } });
            }
        });
        startAnimQueue();
    }

    private void onPlayerSwitch(int idx) {
        if (!"player_turn".equals(bPhase) || idx == bPlayerIdx || idx >= party.size() || party.get(idx).hp <= 0) return;
        bPlayerIdx = idx;
        bPlayerFainted = false;
        GameData.Pokemon em = bEnemyTeam.get(bEnemyIdx);
        animQueue.clear();
        queueStep(0.75f, () -> {
            sound.click();
            vfx.spawnSparks(355, 430, 0xFFFFFFFF, 0xFFFFE875, 14, 150);
            bMsg = hi() ? "जाओ, " + GameData.SPECIES.get(party.get(idx).speciesId).name(lang) + "!"
                        : "Go, " + GameData.SPECIES.get(party.get(idx).speciesId).name(lang) + "!";
        });
        String eMove = em.moves.get(rng.nextInt(em.moves.size())).id;
        enqueueMove(false, em, party.get(idx), eMove);
        queueStep(0.5f, () -> { if (party.get(idx).hp <= 0) { animQueue.clear(); handlePlayerFainted(); } });
        startAnimQueue();
    }

    // ============== RENDERING ==============
    private void renderFrame(Canvas c) {
        uiButtons.clear();
        c.drawColor(0xFF0F172A);
        c.save();
        c.translate(viewOffX, viewOffY);
        c.scale(viewScale, viewScale);

        // Clip cleanly to 1280x720 stage
        c.clipRect(0, 0, LW, LH);

        if (vfx.shakeTime > 0f) {
            c.translate((rng.nextFloat() - 0.5f) * 16f, (rng.nextFloat() - 0.5f) * 12f);
        }

        if (scene == SCENE_TITLE) drawTitle(c);
        else if (scene == SCENE_OVERWORLD) drawOverworld(c);
        else if (scene == SCENE_BATTLE) drawBattle(c);
        else if (scene == SCENE_HOF) drawHallOfFame(c);

        vfx.render(c, timeSec, scene == SCENE_OVERWORLD && mapId == GameData.MAP_ROUTE1);

        if (subOverlay == SUB_DIALOG) drawDialogOverlay(c);
        else if (subOverlay == SUB_MENU) drawMenuOverlay(c);
        else if (subOverlay == SUB_MART) drawMartOverlay(c);

        // Top-right persistent mini utility pills (Language + Mute)
        drawTopUtilityButtons(c);

        if (transitionAlpha > 0.01f) {
            pFill.setShader(null);
            pFill.setColor(Color.argb((int) (transitionAlpha * 255), 20, 32, 68));
            c.drawRect(0, 0, LW, LH, pFill);
        }

        c.restore();
        hitBtnsSnapshot = new ArrayList<>(uiButtons);
    }

    private void drawBg(Canvas c, String key) {
        Bitmap b = bitmaps.get(key);
        if (b != null) {
            rf.set(0, 0, LW, LH);
            c.drawBitmap(b, null, rf, pFill);
        } else {
            pFill.setShader(new LinearGradient(0, 0, 0, LH, 0xFF3A8DDE, 0xFF8BE28E, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, LW, LH, pFill);
            pFill.setShader(null);
        }
    }

    private void drawTopUtilityButtons(Canvas c) {
        drawPillBtn(c, "lang", 1126, 20, 1188, 60, hi() ? "EN" : "हिं", 0xEEFFFFFF, 0xFF1C2333, 20f);
        drawPillBtn(c, "mute", 1198, 20, 1260, 60, sound.isMuted() ? "🔇" : "🔊", 0xEEFFFFFF, 0xFF1C2333, 20f);
    }

    private void drawTitle(Canvas c) {
        drawBg(c, "bg_title");
        // Subtle sunlit ground vignette for title readability
        pFill.setShader(new LinearGradient(0, 0, 760, 0, 0x88102040, 0x00102040, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 760, LH, pFill);
        pFill.setShader(null);

        // Anime subtitle pill
        drawRoundCard(c, 74, 145, 420, 192, 24, 0xEEFFFFFF, 0xFFF5A300, 3.2f);
        drawCenteredText(c, hi() ? "ऐनिमे रीमास्टर्ड · नेटिव APK" : "ANIME REMASTERED · NATIVE APK", 247, 175, 19f, 0xFF8A4F00);

        // Bold glossy anime title
        String logo = hi() ? "लेट्स गो पिकाचू!" : "LET'S GO! PIKACHU";
        pText.setTextSize(68f);
        pText.setTextAlign(Paint.Align.LEFT);
        pStroke.setColor(0xFF122C75);
        pStroke.setStrokeWidth(11f);
        pStroke.setStyle(Paint.Style.STROKE);
        c.drawText(logo, 76, 272, pStroke);
        pText.setColor(0xFFFFD91A);
        c.drawText(logo, 76, 272, pText);
        // Quick subtitle
        drawRoundCard(c, 74, 304, 650, 354, 16, 0x99102044, 0x55FFFFFF, 2f);
        pText.setTextSize(22f);
        pText.setColor(0xFFFFFFFF);
        c.drawText(hi() ? "फुल स्टोरी मोड · 4-दिशा ऐनिमे मूवमेंट · असली GBA बैटल"
                        : "Full Story Mode · 4-Dir Anime Motion · GBA Battle Engine", 96, 336, pText);

        // Action Buttons
        if (hasSave) {
            drawGlossBtn(c, "title_continue", 74, 392, 344, 466, hi() ? "जारी रखें" : "Continue", 0xFFFFE240, 0xFFF59E0B, 0xFF2A1900, 26f);
            drawGlossBtn(c, "title_new", 362, 392, 594, 466, hi() ? "नया गेम" : "New Game", 0xFF3DA0FF, 0xFF1C67E0, 0xFFFFFFFF, 25f);
        } else {
            drawGlossBtn(c, "title_new", 74, 392, 390, 466, hi() ? "एडवेंचर शुरू करें" : "Start Adventure", 0xFFFFE240, 0xFFF59E0B, 0xFF2A1900, 26f);
        }
        drawGlossBtn(c, "title_quick", 74, 488, 340, 550, hi() ? "सीधा स्टेडियम बैटल" : "Quick Stadium Battle", 0xFF36C96E, 0xFF168A44, 0xFFFFFFFF, 21f);

        // Floating waving anime Pikachu!
        Bitmap pika = bitmaps.get("pikachu_front");
        if (pika != null) {
            float by = (float) Math.sin(timeSec * 2.8f) * 11f;
            float dw = 390f, dh = dw * pika.getHeight() / pika.getWidth();
            rf.set(810, 585 - dh + by, 810 + dw, 585 + by);
            c.drawBitmap(pika, null, rf, pFill);
        }
    }

    private void drawOverworld(Canvas c) {
        GameData.MapDef map = GameData.MAPS.get(mapId);
        drawBg(c, map.bgKey);

        // Soft glowing meadow floor overlay on Pallet / Forest / Stadium so walking plane reads clearly
        if (mapId == GameData.MAP_PALLET || mapId == GameData.MAP_FOREST || mapId == GameData.MAP_STADIUM) {
            pFill.setColor(mapId == GameData.MAP_STADIUM ? 0x33FFF0C2 : 0x22266B2F);
            rf.set(map.minX - 24, map.minY - 10, map.maxX + 24, map.maxY + 24);
            c.drawRoundRect(rf, 42, 42, pFill);
            // Highlight tall grass patches visually in Viridian Forest
            if (mapId == GameData.MAP_FOREST) {
                for (GameData.GrassZone gz : map.grass) {
                    pFill.setColor(0x5522B560);
                    rf.set(gz.x, gz.y, gz.x + gz.w, gz.y + gz.h);
                    c.drawRoundRect(rf, 24, 24, pFill);
                    pStroke.setColor(0x9984F0A0);
                    pStroke.setStrokeWidth(3f);
                    c.drawRoundRect(rf, 24, 24, pStroke);
                }
            }
        }

        // Portal labels
        for (GameData.Portal po : map.portals) {
            float bob = (float) Math.sin(timeSec * 3.5f) * 4f;
            charDraw.drawFloatingPrompt(c, po.x, po.y - 48f + bob, hi() ? po.labelHi : po.labelEn,
                storyStep < po.minStoryStep ? 0xCC64748B : 0xEE1E66D6, 0xFFFFFFFF);
        }

        // Collect & Y-sort all entities (NPCs + Items + Hero + Pikachu) for true GBA depth!
        List<Runnable> drawCalls = new ArrayList<>();
        List<Float> ys = new ArrayList<>();

        for (GameData.ItemSpot it : map.items) {
            if (!collectedItems.contains(it.id)) {
                ys.add(it.y);
                final GameData.ItemSpot fi = it;
                drawCalls.add(() -> {
                    float bob = (float) Math.sin(timeSec * 3.2f) * 5f;
                    charDraw.drawPokeball(c, fi.x, fi.y - 16f + bob, 16f, "greatball".equals(fi.itemKey));
                });
            }
        }
        for (GameData.Npc n : map.npcs) {
            ys.add(n.y);
            final GameData.Npc fn = n;
            drawCalls.add(() -> {
                charDraw.drawCharacter(c, fn.role, fn.x, fn.y, 1.0f, fn.dir, 0f, false, timeSec);
                boolean questTarget = ("mom".equals(fn.id) && storyStep == 0)
                    || ("oak".equals(fn.id) && storyStep == 1)
                    || ("rival1".equals(fn.id) && storyStep == 2)
                    || ("rohan".equals(fn.id) && storyStep == 3)
                    || ("aarav".equals(fn.id) && storyStep == 4)
                    || ("vikram".equals(fn.id) && storyStep == 5)
                    || ("rival_final".equals(fn.id) && storyStep == 6);
                if (questTarget) {
                    charDraw.drawFloatingPrompt(c, fn.x, fn.y - 102f + (float) Math.sin(timeSec * 5f) * 4f,
                        "!", 0xFFEE3038, 0xFFFFFFFF);
                } else if ("nurse".equals(fn.id) || "nurse_st".equals(fn.id)) {
                    charDraw.drawFloatingPrompt(c, fn.x, fn.y - 98f, hi() ? "✚ हील" : "✚ Heal", 0xEE1FA855, 0xFFFFFFFF);
                } else if ("mart".equals(fn.id)) {
                    charDraw.drawFloatingPrompt(c, fn.x, fn.y - 98f, hi() ? "मार्ट" : "Mart", 0xEE1C87CC, 0xFFFFFFFF);
                }
            });
        }
        // Pikachu follower
        ys.add(fy);
        drawCalls.add(() -> {
            Bitmap pika = bitmaps.get("pikachu_front");
            if (pika != null) {
                float hop = fWalking ? -Math.abs((float) Math.sin(fWalkPhase)) * 10f : (float) Math.sin(timeSec * 3f) * 2.5f;
                pFill.setColor(0x55122618);
                rf.set(fx - 22, fy - 6, fx + 22, fy + 6);
                c.drawOval(rf, pFill);
                float dw = 56f, dh = dw * pika.getHeight() / pika.getWidth();
                c.save();
                c.translate(fx, fy + hop);
                if (fDir == AnimeCharacterRenderer.DIR_RIGHT) c.scale(-1f, 1f);
                rf.set(-dw / 2f, -dh, dw / 2f, 0);
                c.drawBitmap(pika, null, rf, pFill);
                c.restore();
            }
        });
        // Hero Trainer
        ys.add(py);
        drawCalls.add(() -> charDraw.drawCharacter(c, "hero", px, py, 1.06f, pDir, pWalkPhase, pWalking, timeSec));

        // Simple insertion sort by Y
        for (int i = 0; i < ys.size(); i++) {
            for (int j = i + 1; j < ys.size(); j++) {
                if (ys.get(j) < ys.get(i)) {
                    float ty = ys.get(i); ys.set(i, ys.get(j)); ys.set(j, ty);
                    Runnable tr = drawCalls.get(i); drawCalls.set(i, drawCalls.get(j)); drawCalls.set(j, tr);
                }
            }
        }
        for (Runnable r : drawCalls) r.run();

        // Top-left Story Quest + Map + Coins HUD
        drawRoundCard(c, 18, 16, 610, 66, 25, 0xE8FFFFFF, 0xFFFFD21E, 2.6f);
        pText.setTextSize(19f);
        pText.setTextAlign(Paint.Align.LEFT);
        pText.setColor(0xFF1C2333);
        c.drawText((hi() ? map.nameHi : map.nameEn) + "   ·   " + coins + "₹   ·   ★" + badges + "/2", 38, 47, pText);

        drawRoundCard(c, 18, 74, 520, 112, 16, 0xD0162244, 0x88FFD21E, 2f);
        pText.setTextSize(16.5f);
        pText.setColor(0xFFFFEE88);
        c.drawText(GameData.questText(storyStep, lang), 34, 99, pText);

        // Mini Party strip top-right below utility buttons
        drawPillBtn(c, "ow_menu", 974, 20, 1116, 60, hi() ? "टीम / बैग" : "Menu", 0xEE1E66D6, 0xFFFFFFFF, 18f);
        drawPillBtn(c, "ow_save", 864, 20, 964, 60, hi() ? "सेव" : "Save", 0xEE22B560, 0xFFFFFFFF, 18f);

        // Toast Notification
        if (toastTimer > 0f) {
            drawRoundCard(c, 340, 636, 940, 694, 20, 0xF2FFFFFF, 0xFFFFD21E, 3f);
            drawCenteredText(c, toastText, 640, 672, 20f, 0xFF1C2333);
        }

        // Virtual GBA Controls (Left D-Pad + Right A / B Buttons)
        drawVirtualControls(c);
    }

    private void drawVirtualControls(Canvas c) {
        drawPadBtn(c, "pad_UP", 112, 488, 178, 554, "▲");
        drawPadBtn(c, "pad_LEFT", 44, 556, 110, 622, "◀");
        drawPadBtn(c, "pad_RIGHT", 180, 556, 246, 622, "▶");
        drawPadBtn(c, "pad_DOWN", 112, 624, 178, 690, "▼");

        // Big Glossy Anime A (Interact) & B (Menu/Back) Buttons
        pFill.setColor(0xCCEE3038);
        c.drawCircle(1168, 616, 52, pFill);
        pStroke.setColor(0xEEFFFFFF); pStroke.setStrokeWidth(4f);
        c.drawCircle(1168, 616, 52, pStroke);
        drawCenteredText(c, "A", 1168, 628, 36f, 0xFFFFFFFF);
        uiButtons.add(new HitBtn("btn_A", 1110, 558, 1226, 674));

        pFill.setColor(0xCC2381F2);
        c.drawCircle(1048, 646, 40, pFill);
        c.drawCircle(1048, 646, 40, pStroke);
        drawCenteredText(c, "B", 1048, 656, 28f, 0xFFFFFFFF);
        uiButtons.add(new HitBtn("btn_B", 1004, 602, 1092, 690));
    }

    private void drawPadBtn(Canvas c, String id, float l, float t, float r, float b, String label) {
        boolean held = false;
        String dir = id.substring(4);
        for (int i = 0; i < dpadPointers.size(); i++) if (dir.equals(dpadPointers.valueAt(i))) held = true;
        rf.set(l, t, r, b);
        pFill.setColor(held ? 0xDDFFD21E : 0x77101C36);
        c.drawRoundRect(rf, 16, 16, pFill);
        pStroke.setColor(0xCCFFFFFF);
        pStroke.setStrokeWidth(2.6f);
        c.drawRoundRect(rf, 16, 16, pStroke);
        drawCenteredText(c, label, (l + r) / 2f, (t + b) / 2f + 10f, 28f, held ? 0xFF1C2333 : 0xFFFFFFFF);
    }

    private void drawBattle(Canvas c) {
        drawBg(c, bArenaKey);
        if (bEnemyTeam.isEmpty()) return;
        GameData.Pokemon pm = party.get(bPlayerIdx);
        GameData.Pokemon em = bEnemyTeam.get(bEnemyIdx);

        // Ground shadows
        pFill.setColor(0x660B1A14);
        rf.set(235, 498, 475, 534);
        c.drawOval(rf, pFill);
        rf.set(785, 424, 1005, 456);
        c.drawOval(rf, pFill);

        // Enemy Pokémon sprite (grounded inside stadium ring!)
        if (!bEnemyFainted && !(bBallVisible && bBallProgress >= 1f)) {
            Bitmap eb = bitmaps.get(GameData.SPECIES.get(em.speciesId).spriteKey);
            if (eb != null) {
                float idle = (float) Math.sin(timeSec * 2.5f) * 7f;
                float lx = -bEnemyLunge * 80f + (bEnemyHit > 0.2f ? (float) Math.sin(timeSec * 55f) * 14f : 0f);
                float dw = 255f * GameData.SPECIES.get(em.speciesId).scale;
                float dh = dw * eb.getHeight() / eb.getWidth();
                c.save();
                c.translate(895 + lx, 446 + idle);
                if (bEnemyHit > 0.6f) pFill.setAlpha(185);
                rf.set(-dw / 2f, -dh, dw / 2f, 0);
                c.drawBitmap(eb, null, rf, pFill);
                pFill.setAlpha(255);
                c.restore();
            }
        }

        // Player Pokémon sprite (Pikachu dedicated 3/4 back pose, caught Pokémon flipped horizontally!)
        if (!bPlayerFainted) {
            boolean isPika = "pikachu".equals(pm.speciesId);
            Bitmap pb = bitmaps.get(isPika ? "pikachu_back" : GameData.SPECIES.get(pm.speciesId).spriteKey);
            if (pb != null) {
                float idle = (float) Math.sin(timeSec * 2.2f) * 6f;
                float lx = bPlayerLunge * 90f - (bPlayerHit > 0.2f ? (float) Math.sin(timeSec * 55f) * 14f : 0f);
                float dw = 285f * GameData.SPECIES.get(pm.speciesId).scale;
                float dh = dw * pb.getHeight() / pb.getWidth();
                c.save();
                c.translate(355 + lx, 522 + idle);
                if (!isPika) c.scale(-1f, 1f);
                if (bPlayerHit > 0.6f) pFill.setAlpha(185);
                rf.set(-dw / 2f, -dh, dw / 2f, 0);
                c.drawBitmap(pb, null, rf, pFill);
                pFill.setAlpha(255);
                c.restore();
            }
        }

        // Trainer intro slide-ins
        if ("intro".equals(bPhase)) {
            charDraw.drawCharacter(c, "hero", 130, 560, 1.45f, AnimeCharacterRenderer.DIR_RIGHT, 0f, false, timeSec);
            if (bIsTrainer) {
                charDraw.drawCharacter(c, GameData.TRAINERS.get(bTrainerId).role, 1110, 440, 1.25f,
                    AnimeCharacterRenderer.DIR_LEFT, 0f, false, timeSec);
            }
        }

        // Flying / wobbling Pokéball
        if (bBallVisible) {
            float pr = Math.max(0f, bBallProgress);
            float bx = 355 + (895 - 355) * pr;
            float by = 460 + (415 - 460) * pr - (float) Math.sin(pr * Math.PI) * 170f;
            c.save();
            c.translate(bx, by);
            if (pr >= 1f && bBallWobblesLeft > 0) {
                c.rotate((float) Math.sin(bBallWobblePhase * 12f) * 26f);
            }
            charDraw.drawPokeball(c, 0, 0, 26f, bBallGreat);
            c.restore();
        }

        // Status Cards (wider with dynamic type badge width — zero overlap on long Hindi names!)
        drawStatusCard(c, em, 40, 34, 425, 134, true);
        drawStatusCard(c, pm, 855, 422, 1240, 524, false);

        // Dramatic Anime Move Cut-in Banner
        if (bCutinTimer > 0f) {
            float f = 1f - bCutinTimer / 0.85f;
            float ox = f < 0.2f ? (-1300 + f / 0.2f * 1300) : (f > 0.78f ? (f - 0.78f) / 0.22f * 1300 : 0);
            c.save();
            c.translate(ox, 270);
            c.rotate(-4f);
            pFill.setColor(0xEE101A38);
            c.drawRect(-120, -70, LW + 120, 70, pFill);
            pFill.setColor(bCutinColor);
            c.drawRect(-120, -52, LW + 120, 52, pFill);
            pFill.setColor(0xFFFFFFFF);
            c.drawRect(-120, -70, LW + 120, -64, pFill);
            c.drawRect(-120, 64, LW + 120, 70, pFill);
            Bitmap cm = bitmaps.get("pikachu".equals(bCutinMon) ? "pikachu_front" : GameData.SPECIES.get(bCutinMon).spriteKey);
            if (cm != null) {
                float cw = 165f, ch = cw * cm.getHeight() / cm.getWidth();
                rf.set(310, -ch / 2f, 310 + cw, ch / 2f);
                c.drawBitmap(cm, null, rf, pFill);
            }
            pText.setTextSize(54f);
            pText.setTextAlign(Paint.Align.LEFT);
            pStroke.setColor(0xFF101A38); pStroke.setStrokeWidth(7f); pStroke.setStyle(Paint.Style.STROKE);
            c.drawText(bCutinMove, 505, 18, pStroke);
            pText.setColor(0xFFFFFFFF);
            c.drawText(bCutinMove, 505, 18, pText);
            c.restore();
        }

        // Floating damage / effectiveness callout
        if (bCalloutTimer > 0f) {
            float y = 175f - (1f - bCalloutTimer / 0.95f) * 34f;
            pText.setTextSize(34f);
            pText.setTextAlign(Paint.Align.CENTER);
            pStroke.setColor(0xFF18142C); pStroke.setStrokeWidth(6f); pStroke.setStyle(Paint.Style.STROKE);
            c.drawText(bCallout, 640, y, pStroke);
            pText.setColor(bCalloutColor);
            c.drawText(bCallout, 640, y, pText);
        }

        // Bottom GBA Command Console
        drawRoundCard(c, 26, 540, 1254, 702, 24, 0xDF121C34, 0xEEFFFFFF, 3.2f);
        drawRoundCard(c, 42, 556, 628, 686, 16, 0xF5FFFFFF, 0xFFD9E2F2, 2.5f);
        pText.setTextSize(23.5f);
        pText.setTextAlign(Paint.Align.LEFT);
        pText.setColor(0xFF1A2438);
        drawWrappedText(c, bMsg, 64, 608, 542, 32f);

        if ("player_turn".equals(bPhase)) {
            drawBattleMenu(c, pm, em);
        }
    }

    private void drawStatusCard(Canvas c, GameData.Pokemon m, float l, float t, float r, float b, boolean isEnemy) {
        drawRoundCard(c, l, t, r, b, 18, 0xEDFFFFFF, 0xFFFFFFFF, 3f);
        GameData.Species sp = GameData.SPECIES.get(m.speciesId);
        pText.setTextSize(22f);
        pText.setTextAlign(Paint.Align.LEFT);
        pText.setColor(0xFF161F33);
        c.drawText(sp.name(lang), l + 18, t + 34, pText);

        float nameW = pText.measureText(sp.name(lang));
        String tLbl = GameData.typeLabel(sp.type, lang);
        pText.setTextSize(12.5f);
        float badgeW = Math.max(66f, pText.measureText(tLbl) + 20f);
        int tc = GameData.TYPE_COLOR.get(sp.type);
        float bx0 = l + 26 + nameW;
        float bx1 = Math.min(r - 78, bx0 + badgeW);
        if (bx1 > bx0 + 38) {
            drawRoundCard(c, bx0, t + 14, bx1, t + 38, 12, tc, 0x00000000, 0f);
            drawCenteredText(c, tLbl, (bx0 + bx1) / 2f, t + 30, 12.5f, 0xFFFFFFFF);
        }

        pText.setTextSize(19.5f);
        pText.setTextAlign(Paint.Align.RIGHT);
        pText.setColor(0xFF465369);
        c.drawText("Lv." + m.level, r - 18, t + 33, pText);

        // HP bar
        float pct = Math.max(0f, (float) m.hp / m.maxHp);
        rf.set(l + 18, t + 48, r - 18, t + 63);
        pFill.setColor(0xFFDCE3EE);
        c.drawRoundRect(rf, 8, 8, pFill);
        pFill.setColor(pct > 0.5f ? 0xFF19B85B : (pct > 0.2f ? 0xFFF5A300 : 0xFFDC2626));
        rf.set(l + 18, t + 48, l + 18 + (r - l - 36) * pct, t + 63);
        c.drawRoundRect(rf, 8, 8, pFill);

        pText.setTextSize(16f);
        pText.setTextAlign(Paint.Align.LEFT);
        pText.setColor(0xFF3D4A61);
        c.drawText("HP", l + 18, t + 85, pText);
        pText.setTextAlign(Paint.Align.RIGHT);
        c.drawText(m.hp + " / " + m.maxHp, r - 18, t + 85, pText);

        if (!isEnemy) {
            float xpPct = Math.min(1f, (float) m.xp / m.xpToNext);
            rf.set(l + 18, t + 91, r - 18, t + 97);
            pFill.setColor(0xFFD5E2F5);
            c.drawRoundRect(rf, 4, 4, pFill);
            pFill.setColor(0xFF2B8CFF);
            rf.set(l + 18, t + 91, l + 18 + (r - l - 36) * xpPct, t + 97);
            c.drawRoundRect(rf, 4, 4, pFill);
        } else if (bIsTrainer) {
            for (int i = 0; i < bEnemyTeam.size(); i++) {
                boolean alive = bEnemyTeam.get(i).hp > 0;
                if (alive) charDraw.drawPokeball(c, l + 28 + i * 24, t + 92, 8f, false);
                else {
                    pFill.setColor(0x55475569);
                    c.drawCircle(l + 28 + i * 24, t + 92, 8f, pFill);
                }
            }
        }
    }

    private void drawBattleMenu(Canvas c, GameData.Pokemon pm, GameData.Pokemon em) {
        if ("main".equals(bMenu)) {
            drawGlossBtn(c, "b_fight", 648, 556, 938, 616, hi() ? "लड़ो" : "FIGHT", 0xFFFF6147, 0xFFD92626, 0xFFFFFFFF, 24f);
            drawGlossBtn(c, "b_bag", 950, 556, 1240, 616, hi() ? "बैग" : "BAG", 0xFFFFB82E, 0xFFD97706, 0xFFFFFFFF, 24f);
            drawGlossBtn(c, "b_poke", 648, 626, 938, 686, hi() ? "पोकेमॉन" : "POKÉMON", 0xFF36C96E, 0xFF168A44, 0xFFFFFFFF, 24f);
            drawGlossBtn(c, "b_run", 950, 626, 1240, 686, hi() ? "भागो" : "RUN", 0xFF4B9EFF, 0xFF1C60D1, 0xFFFFFFFF, 24f);
        } else if ("fight".equals(bMenu)) {
            for (int i = 0; i < pm.moves.size() && i < 4; i++) {
                GameData.MoveSlot ms = pm.moves.get(i);
                GameData.Move mv = GameData.MOVES.get(ms.id);
                float l = (i % 2 == 0) ? 648 : 950;
                float t = (i < 2) ? 556 : 610;
                int top = GameData.TYPE_COLOR.get(mv.type), bot = GameData.TYPE_DARK.get(mv.type);
                drawGlossBtn(c, "mv_" + mv.id, l, t, l + 290, t + 48,
                    mv.name(lang) + " (" + ms.pp + ")", top, bot, 0xFFFFFFFF, 19f);
                float mult = GameData.typeMultiplier(mv.type, GameData.SPECIES.get(em.speciesId).type);
                if (mult > 1.2f) {
                    drawRoundCard(c, l + 206, t - 9, l + 286, t + 11, 10, 0xFFFFF04D, 0xFF2B1800, 1.8f);
                    drawCenteredText(c, "×1.8!", l + 246, t + 6, 12f, 0xFF2B1800);
                }
            }
            drawPillBtn(c, "b_back", 648, 662, 1240, 692, hi() ? "← वापस" : "← Back", 0x44FFFFFF, 0xFFFFFFFF, 17f);
        } else if ("bag".equals(bMenu)) {
            drawGlossBtn(c, "it_pokeball", 648, 556, 938, 604, itemLabel("pokeball") + " ×" + bagPoke, 0xFFFFFFFF, 0xFFE2E8F0, 0xFF1C2333, 18f);
            drawGlossBtn(c, "it_greatball", 950, 556, 1240, 604, itemLabel("greatball") + " ×" + bagGreat, 0xFFFFFFFF, 0xFFE2E8F0, 0xFF1C2333, 18f);
            drawGlossBtn(c, "it_potion", 648, 610, 938, 656, itemLabel("potion") + " ×" + bagPotion, 0xFFFFFFFF, 0xFFE2E8F0, 0xFF1C2333, 18f);
            drawGlossBtn(c, "it_superpotion", 950, 610, 1240, 656, itemLabel("superpotion") + " ×" + bagSuper, 0xFFFFFFFF, 0xFFE2E8F0, 0xFF1C2333, 18f);
            drawPillBtn(c, "b_back", 648, 662, 1240, 692, hi() ? "← वापस" : "← Back", 0x44FFFFFF, 0xFFFFFFFF, 17f);
        } else if ("party".equals(bMenu)) {
            int count = Math.min(6, party.size());
            boolean compact = count > 4;
            int cols = compact ? 3 : 2;
            float bw = compact ? 190f : 290f;
            float gap = 12f;
            for (int i = 0; i < count; i++) {
                GameData.Pokemon m = party.get(i);
                float l = 648 + (i % cols) * (bw + gap);
                float t = (i < cols) ? 556 : 610;
                String lbl = GameData.SPECIES.get(m.speciesId).name(lang) + " L" + m.level + " (" + m.hp + ")";
                int bgTop = (m.hp <= 0) ? 0xFFCBD5E1 : (i == bPlayerIdx ? 0xFFC7F9CC : 0xFFFFFFFF);
                drawGlossBtn(c, "sw_" + i, l, t, l + bw, t + 48, lbl, bgTop, 0xFFE2E8F0, 0xFF1C2333, compact ? 14.5f : 17f);
            }
            drawPillBtn(c, "b_back", 648, 662, 1240, 692, hi() ? "← वापस" : "← Back", 0x44FFFFFF, 0xFFFFFFFF, 17f);
        }
    }

    private void drawHallOfFame(Canvas c) {
        drawBg(c, "bg_battle_stadium");
        pFill.setColor(0xBB0E1833);
        c.drawRect(0, 0, LW, LH, pFill);

        drawRoundCard(c, 180, 64, 1100, 656, 30, 0xF5FFFFFF, 0xFFFFD21E, 5f);
        charDraw.drawBadge(c, 580, 138, 34, true);
        charDraw.drawBadge(c, 700, 138, 34, true);
        drawCenteredText(c, hi() ? "चैंपियन हॉल ऑफ़ फ़ेम!" : "CHAMPION HALL OF FAME!", 640, 218, 42f, 0xFF1A2859);
        drawCenteredText(c, (hi() ? "पकड़े: " : "Caught: ") + caughtSpecies.size() + "/8   ·   "
            + (hi() ? "बैज: " : "Badges: ") + badges + "/2   ·   " + coins + "₹", 640, 260, 23f, 0xFF475569);

        // Team Showcase!
        int cnt = Math.min(6, party.size());
        float startX = 640 - (cnt - 1) * 140 / 2f;
        for (int i = 0; i < cnt; i++) {
            GameData.Pokemon m = party.get(i);
            Bitmap b = bitmaps.get(GameData.SPECIES.get(m.speciesId).spriteKey);
            float cx = startX + i * 140;
            if (b != null) {
                float dw = 110f, dh = dw * b.getHeight() / b.getWidth();
                rf.set(cx - dw / 2f, 440 - dh, cx + dw / 2f, 440);
                c.drawBitmap(b, null, rf, pFill);
            }
            drawCenteredText(c, GameData.SPECIES.get(m.speciesId).name(lang) + " Lv." + m.level, cx, 474, 16f, 0xFF1C2333);
        }

        drawGlossBtn(c, "hof_keep", 355, 530, 625, 602, hi() ? "आगे खेलें" : "Keep Exploring", 0xFFFFE240, 0xFFF59E0B, 0xFF2A1900, 24f);
        drawGlossBtn(c, "hof_rematch", 655, 530, 925, 602, hi() ? "राइवल रिमैच" : "Rematch Rival", 0xFF3DA0FF, 0xFF1C67E0, 0xFFFFFFFF, 24f);
    }

    private void drawDialogOverlay(Canvas c) {
        String text = dialogQueue.isEmpty() ? "" : dialogQueue.get(0);
        drawRoundCard(c, 80, 512, 1200, 694, 24, 0xF7FFFFFF, 0xFFFFD21E, 4f);
        drawRoundCard(c, 108, 480, 355, 524, 18, 0xFF1E66D6, 0xFFFFFFFF, 3f);
        drawCenteredText(c, dialogSpeaker, 231, 509, 21f, 0xFFFFFFFF);
        pText.setTextSize(26f);
        pText.setTextAlign(Paint.Align.LEFT);
        pText.setColor(0xFF1C2333);
        drawWrappedText(c, text, 114, 574, 1045, 34f);
        drawCenteredText(c, hi() ? "टैप / A →" : "Tap / A →", 1110, 670, 18f, 0xFF1E66D6);
        uiButtons.add(new HitBtn("dlg_next", 0, 0, LW, LH));
    }

    private void drawMenuOverlay(Canvas c) {
        pFill.setColor(0x880B132B);
        c.drawRect(0, 0, LW, LH, pFill);
        drawRoundCard(c, 160, 72, 1120, 648, 26, 0xF7FFFFFF, 0xFFFFD21E, 4f);
        pText.setTextSize(30f); pText.setTextAlign(Paint.Align.LEFT); pText.setColor(0xFF1C2333);
        c.drawText((hi() ? "आपकी टीम व बैग" : "Party & Bag") + "  (" + party.size() + "/6)", 200, 126, pText);
        drawPillBtn(c, "ov_close", 965, 92, 1085, 134, hi() ? "वापस" : "Close", 0xFFEE363E, 0xFFFFFFFF, 19f);

        for (int i = 0; i < party.size() && i < 6; i++) {
            GameData.Pokemon m = party.get(i);
            float col = (i % 2) * 445f, row = (i / 2) * 116f;
            float l = 200 + col, t = 158 + row;
            drawRoundCard(c, l, t, l + 425, t + 102, 18, 0xFFF1F5F9, 0xFFCBD5E1, 2f);
            Bitmap b = bitmaps.get(GameData.SPECIES.get(m.speciesId).spriteKey);
            if (b != null) {
                float dh = 82f, dw = dh * b.getWidth() / b.getHeight();
                rf.set(l + 14, t + 10, l + 14 + dw, t + 92);
                c.drawBitmap(b, null, rf, pFill);
            }
            pText.setTextSize(21f); pText.setColor(0xFF1C2333);
            c.drawText(GameData.SPECIES.get(m.speciesId).name(lang) + "  Lv." + m.level, l + 114, t + 40, pText);
            pText.setTextSize(17f); pText.setColor(0xFF475569);
            c.drawText("HP: " + m.hp + " / " + m.maxHp + "  ·  " + GameData.typeLabel(GameData.SPECIES.get(m.speciesId).type, lang), l + 114, t + 72, pText);
        }

        drawRoundCard(c, 200, 522, 1080, 616, 18, 0xFFEFF6FF, 0xFF93C5FD, 2f);
        pText.setTextSize(20f); pText.setColor(0xFF1E3A8A);
        c.drawText(itemLabel("pokeball") + ": " + bagPoke + "    " + itemLabel("greatball") + ": " + bagGreat
            + "    " + itemLabel("potion") + ": " + bagPotion + "    " + itemLabel("superpotion") + ": " + bagSuper, 224, 560, pText);
        pText.setTextSize(18f); pText.setColor(0xFF334155);
        c.drawText((hi() ? "कॉइन: " : "Coins: ") + coins + "₹    ·    "
            + (hi() ? "पकड़े: " : "Caught: ") + caughtSpecies.size() + "/8    ·    "
            + (hi() ? "बैज: " : "Badges: ") + badges + "/2", 224, 595, pText);
    }

    private void drawMartOverlay(Canvas c) {
        pFill.setColor(0x880B132B);
        c.drawRect(0, 0, LW, LH, pFill);
        drawRoundCard(c, 230, 110, 1050, 610, 26, 0xF7FFFFFF, 0xFF1C87CC, 4f);
        pText.setTextSize(30f); pText.setTextAlign(Paint.Align.LEFT); pText.setColor(0xFF1C2333);
        c.drawText((hi() ? "पोके मार्ट" : "Poké Mart") + "   ·   " + coins + "₹", 270, 166, pText);
        drawPillBtn(c, "ov_close", 895, 132, 1015, 174, hi() ? "वापस" : "Close", 0xFFEE363E, 0xFFFFFFFF, 19f);

        drawMartRow(c, "buy_pokeball", 270, 210, itemLabel("pokeball") + " (×" + bagPoke + ")", "200₹");
        drawMartRow(c, "buy_greatball", 270, 300, itemLabel("greatball") + " (×" + bagGreat + ")", "450₹");
        drawMartRow(c, "buy_potion", 270, 390, itemLabel("potion") + " (×" + bagPotion + ")", "250₹");
        drawMartRow(c, "buy_superpotion", 270, 480, itemLabel("superpotion") + " (×" + bagSuper + ")", "500₹");
    }

    private void drawMartRow(Canvas c, String id, float l, float t, String label, String price) {
        drawRoundCard(c, l, t, l + 740, t + 72, 16, 0xFFF1F5F9, 0xFFCBD5E1, 2f);
        pText.setTextSize(23f); pText.setTextAlign(Paint.Align.LEFT); pText.setColor(0xFF1C2333);
        c.drawText(label, l + 24, t + 45, pText);
        drawGlossBtn(c, id, l + 540, t + 12, l + 720, t + 60, (hi() ? "खरीदें " : "Buy ") + price, 0xFF22B560, 0xFF15803D, 0xFFFFFFFF, 20f);
    }

    // ============== DRAW HELPERS ==============
    private void drawRoundCard(Canvas c, float l, float t, float r, float b, float rad, int fill, int stroke, float sw) {
        rf.set(l, t, r, b);
        pFill.setShader(null);
        pFill.setColor(fill);
        c.drawRoundRect(rf, rad, rad, pFill);
        if (sw > 0f) {
            pStroke.setColor(stroke);
            pStroke.setStrokeWidth(sw);
            c.drawRoundRect(rf, rad, rad, pStroke);
        }
    }

    private void drawPillBtn(Canvas c, String id, float l, float t, float r, float b, String text, int bg, int fg, float ts) {
        drawRoundCard(c, l, t, r, b, (b - t) / 2f, bg, 0xDDFFFFFF, 2.4f);
        drawCenteredText(c, text, (l + r) / 2f, (t + b) / 2f + ts * 0.34f, ts, fg);
        uiButtons.add(new HitBtn(id, l, t, r, b));
    }

    private void drawGlossBtn(Canvas c, String id, float l, float t, float r, float b, String text,
                              int topCol, int botCol, int fg, float ts) {
        rf.set(l, t, r, b);
        pFill.setShader(new LinearGradient(0, t, 0, b, topCol, botCol, Shader.TileMode.CLAMP));
        c.drawRoundRect(rf, 18f, 18f, pFill);
        pFill.setShader(null);
        pStroke.setColor(0xEEFFFFFF);
        pStroke.setStrokeWidth(3f);
        c.drawRoundRect(rf, 18f, 18f, pStroke);
        drawCenteredText(c, text, (l + r) / 2f, (t + b) / 2f + ts * 0.34f, ts, fg);
        uiButtons.add(new HitBtn(id, l, t, r, b));
    }

    private void drawCenteredText(Canvas c, String text, float cx, float cy, float size, int color) {
        pText.setTextSize(size);
        pText.setTextAlign(Paint.Align.CENTER);
        pText.setColor(color);
        c.drawText(text, cx, cy, pText);
    }

    private void drawWrappedText(Canvas c, String text, float x, float y, float maxW, float lineH) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        float curY = y;
        for (String w : words) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (pText.measureText(test) > maxW) {
                c.drawText(line.toString(), x, curY, pText);
                line = new StringBuilder(w);
                curY += lineH;
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) c.drawText(line.toString(), x, curY, pText);
    }

    // ============== INPUT (Multi-touch D-Pad + Buttons + Tap-to-Walk) ==============
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        int idx = ev.getActionIndex();
        int pid = ev.getPointerId(idx);
        float lx = (ev.getX(idx) - viewOffX) / viewScale;
        float ly = (ev.getY(idx) - viewOffY) / viewScale;

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (scene == SCENE_OVERWORLD && subOverlay == SUB_NONE) {
                String ddir = hitDpad(lx, ly);
                if (ddir != null) {
                    synchronized (dpadLock) { dpadPointers.put(pid, ddir); }
                    return true;
                }
            }
            List<HitBtn> snap = hitBtnsSnapshot;
            for (int i = snap.size() - 1; i >= 0; i--) {
                HitBtn hb = snap.get(i);
                if (hb.rect.contains(lx, ly)) {
                    final String bid = hb.id;
                    pendingActions.add(() -> handleButton(bid));
                    return true;
                }
            }
            if (scene == SCENE_OVERWORLD && subOverlay == SUB_NONE && lx >= 0 && lx <= LW && ly >= 0 && ly <= LH) {
                final float tx = lx, ty = ly;
                pendingActions.add(() -> { targetX = tx; targetY = ty; });
                return true;
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            synchronized (dpadLock) {
                for (int i = 0; i < ev.getPointerCount(); i++) {
                    int id = ev.getPointerId(i);
                    if (dpadPointers.indexOfKey(id) >= 0) {
                        float mx = (ev.getX(i) - viewOffX) / viewScale;
                        float my = (ev.getY(i) - viewOffY) / viewScale;
                        String ddir = hitDpad(mx, my);
                        if (ddir != null) dpadPointers.put(id, ddir);
                        else dpadPointers.remove(id);
                    }
                }
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
            synchronized (dpadLock) { dpadPointers.remove(pid); }
        }
        return true;
    }

    private String hitDpad(float x, float y) {
        if (x >= 106 && x <= 184 && y >= 482 && y <= 560) return "UP";
        if (x >= 38 && x <= 116 && y >= 550 && y <= 628) return "LEFT";
        if (x >= 174 && x <= 252 && y >= 550 && y <= 628) return "RIGHT";
        if (x >= 106 && x <= 184 && y >= 618 && y <= 696) return "DOWN";
        return null;
    }

    private void handleButton(String id) {
        if ("lang".equals(id)) {
            lang = hi() ? "en" : "hi";
            sound.click();
            if (scene == SCENE_BATTLE && "player_turn".equals(bPhase)) enterPlayerTurn();
        } else if ("mute".equals(id)) {
            sound.toggleMute();
        } else if ("title_new".equals(id)) {
            sound.click();
            initNewGameState();
            startTransition(() -> {
                switchScene(SCENE_OVERWORLD);
                toast(hi() ? "पैलेट हिल में मॉम से मिलें!" : "Talk to Mom in Pallet Hill!");
            });
        } else if ("title_continue".equals(id)) {
            sound.click();
            startTransition(this::loadGame);
        } else if ("title_quick".equals(id)) {
            sound.click();
            startTrainerBattle(GameData.TRAINERS.get("rival_champion"));
        } else if ("btn_A".equals(id)) {
            interactNearest();
        } else if ("btn_B".equals(id) || "ow_menu".equals(id)) {
            sound.click();
            subOverlay = SUB_MENU;
        } else if ("ow_save".equals(id)) {
            sound.click();
            saveGame(true);
        } else if ("dlg_next".equals(id)) {
            advanceDialog();
        } else if ("ov_close".equals(id)) {
            sound.click();
            subOverlay = SUB_NONE;
        } else if (id.startsWith("buy_")) {
            buyItem(id.substring(4));
        } else if ("b_fight".equals(id)) {
            sound.click(); bMenu = "fight";
        } else if ("b_bag".equals(id)) {
            sound.click(); bMenu = "bag";
        } else if ("b_poke".equals(id)) {
            sound.click(); bMenu = "party";
        } else if ("b_run".equals(id)) {
            if (bIsTrainer) {
                bMsg = hi() ? "ट्रेनर बैटल से भाग नहीं सकते!" : "Can't run from a trainer battle!";
            } else {
                sound.click();
                bActive = false;
                startTransition(() -> switchScene(SCENE_OVERWORLD));
            }
        } else if ("b_back".equals(id)) {
            sound.click(); bMenu = "main";
        } else if (id.startsWith("mv_")) {
            onPlayerChooseMove(id.substring(3));
        } else if (id.startsWith("it_")) {
            onPlayerUseItem(id.substring(3));
        } else if (id.startsWith("sw_")) {
            onPlayerSwitch(Integer.parseInt(id.substring(3)));
        } else if ("hof_keep".equals(id)) {
            sound.click();
            startTransition(() -> switchScene(SCENE_OVERWORLD));
        } else if ("hof_rematch".equals(id)) {
            sound.click();
            startTrainerBattle(GameData.TRAINERS.get("rival_champion"));
        }
    }

    private void buyItem(String key) {
        int price = "pokeball".equals(key) ? 200 : ("greatball".equals(key) ? 450 : ("potion".equals(key) ? 250 : 500));
        if (coins < price) {
            toast(hi() ? "कॉइन कम हैं!" : "Not enough Coins!");
            return;
        }
        coins -= price;
        addItem(key, 1);
        sound.itemGet();
        saveGame(false);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_W) { kUp = true; return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || keyCode == KeyEvent.KEYCODE_S) { kDown = true; return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_A) { kLeft = true; return true; }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || keyCode == KeyEvent.KEYCODE_D) { kRight = true; return true; }
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_SPACE) {
            pendingActions.add(() -> {
                if (subOverlay == SUB_DIALOG) advanceDialog();
                else if (scene == SCENE_OVERWORLD) interactNearest();
            });
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_W) kUp = false;
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN || keyCode == KeyEvent.KEYCODE_S) kDown = false;
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_A) kLeft = false;
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || keyCode == KeyEvent.KEYCODE_D) kRight = false;
        return super.onKeyUp(keyCode, event);
    }
}
