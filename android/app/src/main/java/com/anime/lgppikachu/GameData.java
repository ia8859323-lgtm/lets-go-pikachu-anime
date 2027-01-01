package com.anime.lgppikachu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete Full Story Mode data (4 connected anime maps, 8 Pokémon, 23 moves,
 * NPC story dialogues, Trainers, Gym Leader, Rival Finale, Poké Mart & Save/Load).
 */
public class GameData {
    public static final int LOGICAL_W = 1280;
    public static final int LOGICAL_H = 720;

    public static final int MAP_PALLET = 0;
    public static final int MAP_ROUTE1 = 1;
    public static final int MAP_FOREST = 2;
    public static final int MAP_STADIUM = 3;

    public static class Move {
        public final String id, en, hi, type, fx;
        public final int power, maxPp, priority;
        public final boolean cutin;

        public Move(String id, String en, String hi, String type, int power, int maxPp, int priority, boolean cutin, String fx) {
            this.id = id; this.en = en; this.hi = hi; this.type = type;
            this.power = power; this.maxPp = maxPp; this.priority = priority;
            this.cutin = cutin; this.fx = fx;
        }
        public String name(String lang) { return "hi".equals(lang) ? hi : en; }
    }

    public static class Species {
        public final String id, en, hi, type, spriteKey;
        public final int baseHp, atk, def, spd;
        public final float scale, catchRate;
        public final String[] moves;

        public Species(String id, String en, String hi, String type, String spriteKey,
                       int baseHp, int atk, int def, int spd, float scale, float catchRate, String[] moves) {
            this.id = id; this.en = en; this.hi = hi; this.type = type; this.spriteKey = spriteKey;
            this.baseHp = baseHp; this.atk = atk; this.def = def; this.spd = spd;
            this.scale = scale; this.catchRate = catchRate; this.moves = moves;
        }
        public String name(String lang) { return "hi".equals(lang) ? hi : en; }
    }

    public static class MoveSlot {
        public String id;
        public int pp, maxPp;
        public MoveSlot(String id, int pp, int maxPp) {
            this.id = id; this.pp = pp; this.maxPp = maxPp;
        }
    }

    public static class Pokemon {
        public String speciesId;
        public int level, xp, xpToNext, maxHp, hp, atk, def, spd;
        public List<MoveSlot> moves = new ArrayList<>();

        public static Pokemon create(String speciesId, int level) {
            Species sp = SPECIES.get(speciesId);
            float sc = 1f + (level - 5) * 0.085f;
            Pokemon p = new Pokemon();
            p.speciesId = speciesId;
            p.level = level;
            p.xp = 0;
            p.xpToNext = level * 42 + 30;
            p.maxHp = Math.round(sp.baseHp * sc);
            p.hp = p.maxHp;
            p.atk = Math.round(sp.atk * sc);
            p.def = Math.round(sp.def * sc);
            p.spd = Math.round(sp.spd * sc);
            for (String mid : sp.moves) {
                Move m = MOVES.get(mid);
                p.moves.add(new MoveSlot(mid, m.maxPp, m.maxPp));
            }
            return p;
        }

        public void fullHeal() {
            hp = maxHp;
            for (MoveSlot ms : moves) ms.pp = ms.maxPp;
        }
    }

    public static class GrassZone {
        public float x, y, w, h;
        public String[] pool;
        public int minLv, maxLv;
        public GrassZone(float x, float y, float w, float h, String[] pool, int minLv, int maxLv) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.pool = pool; this.minLv = minLv; this.maxLv = maxLv;
        }
        public boolean contains(float px, float py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }

    public static class Obstacle {
        public float x, y, w, h;
        public Obstacle(float x, float y, float w, float h) {
            this.x = x; this.y = y; this.w = w; this.h = h;
        }
        public boolean contains(float px, float py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }

    public static class Portal {
        public float x, y, r;
        public int targetMap;
        public float targetX, targetY;
        public String labelHi, labelEn;
        public int minStoryStep;
        public Portal(float x, float y, float r, int targetMap, float targetX, float targetY,
                      String labelHi, String labelEn, int minStoryStep) {
            this.x = x; this.y = y; this.r = r;
            this.targetMap = targetMap; this.targetX = targetX; this.targetY = targetY;
            this.labelHi = labelHi; this.labelEn = labelEn; this.minStoryStep = minStoryStep;
        }
    }

    public static class Npc {
        public String id, role, nameHi, nameEn, trainerId;
        public float x, y;
        public int dir;
        public Npc(String id, String role, String nameHi, String nameEn, float x, float y, int dir, String trainerId) {
            this.id = id; this.role = role; this.nameHi = nameHi; this.nameEn = nameEn;
            this.x = x; this.y = y; this.dir = dir; this.trainerId = trainerId;
        }
    }

    public static class ItemSpot {
        public String id, itemKey;
        public int qty;
        public float x, y;
        public ItemSpot(String id, float x, float y, String itemKey, int qty) {
            this.id = id; this.x = x; this.y = y; this.itemKey = itemKey; this.qty = qty;
        }
    }

    public static class MapDef {
        public int id;
        public String nameHi, nameEn, bgKey, battleBgKey;
        public float minX, maxX, minY, maxY;
        public List<Obstacle> obstacles = new ArrayList<>();
        public List<GrassZone> grass = new ArrayList<>();
        public List<Portal> portals = new ArrayList<>();
        public List<Npc> npcs = new ArrayList<>();
        public List<ItemSpot> items = new ArrayList<>();
    }

    public static class TrainerTeam {
        public String id, nameHi, nameEn, role;
        public String[] species;
        public int[] levels;
        public int rewardCoins;
        public int storyAdvanceTo;
        public boolean givesBadge;
        public TrainerTeam(String id, String nameHi, String nameEn, String role,
                           String[] species, int[] levels, int rewardCoins, int storyAdvanceTo, boolean givesBadge) {
            this.id = id; this.nameHi = nameHi; this.nameEn = nameEn; this.role = role;
            this.species = species; this.levels = levels;
            this.rewardCoins = rewardCoins; this.storyAdvanceTo = storyAdvanceTo; this.givesBadge = givesBadge;
        }
    }

    public static final Map<String, Move> MOVES = new HashMap<>();
    public static final Map<String, Species> SPECIES = new HashMap<>();
    public static final Map<String, Integer> TYPE_COLOR = new HashMap<>();
    public static final Map<String, Integer> TYPE_DARK = new HashMap<>();
    public static final Map<String, String> TYPE_HI = new HashMap<>();
    public static final Map<String, TrainerTeam> TRAINERS = new HashMap<>();
    public static final List<MapDef> MAPS = new ArrayList<>();

    static {
        TYPE_COLOR.put("electric", 0xFFF5B800); TYPE_DARK.put("electric", 0xFFA87400); TYPE_HI.put("electric", "इलेक्ट्रिक");
        TYPE_COLOR.put("fire", 0xFFF26422);     TYPE_DARK.put("fire", 0xFF9B2F08);     TYPE_HI.put("fire", "फ़ायर");
        TYPE_COLOR.put("water", 0xFF2B93F0);    TYPE_DARK.put("water", 0xFF0E4E96);    TYPE_HI.put("water", "वॉटर");
        TYPE_COLOR.put("grass", 0xFF34B456);    TYPE_DARK.put("grass", 0xFF14662A);    TYPE_HI.put("grass", "ग्रास");
        TYPE_COLOR.put("normal", 0xFF9A9EA8);   TYPE_DARK.put("normal", 0xFF545862);   TYPE_HI.put("normal", "नॉर्मल");
        TYPE_COLOR.put("flying", 0xFF6CA2F5);   TYPE_DARK.put("flying", 0xFF2E56A3);   TYPE_HI.put("flying", "फ़्लाइंग");
        TYPE_COLOR.put("ghost", 0xFF7E54C8);    TYPE_DARK.put("ghost", 0xFF3E2074);    TYPE_HI.put("ghost", "घोस्ट");
        TYPE_COLOR.put("steel", 0xFF7F93A8);    TYPE_DARK.put("steel", 0xFF3D4E60);    TYPE_HI.put("steel", "स्टील");
        TYPE_COLOR.put("dragon", 0xFF5C5AE0);   TYPE_DARK.put("dragon", 0xFF2B2891);   TYPE_HI.put("dragon", "ड्रैगन");

        addMove("thunderbolt", "Thunderbolt", "थंडरबोल्ट", "electric", 82, 15, 0, true, "lightning");
        addMove("quick_attack", "Quick Attack", "क्विक अटैक", "normal", 48, 25, 1, false, "dash");
        addMove("iron_tail", "Iron Tail", "आयरन टेल", "steel", 75, 15, 0, true, "slash");
        addMove("electro_ball", "Electro Ball", "इलेक्ट्रो बॉल", "electric", 68, 15, 0, false, "orb");
        addMove("flamethrower", "Flamethrower", "फ्लेमथ्रोअर", "fire", 82, 15, 0, true, "flame");
        addMove("ember", "Ember", "एम्बर", "fire", 46, 25, 0, false, "flame");
        addMove("scratch", "Scratch", "स्क्रैच", "normal", 42, 30, 0, false, "slash");
        addMove("fire_blast", "Fire Blast", "फायर ब्लास्ट", "fire", 96, 8, 0, true, "flame");
        addMove("water_gun", "Water Gun", "वॉटर गन", "water", 52, 25, 0, false, "water");
        addMove("bubble_beam", "Bubble Beam", "बबल बीम", "water", 74, 15, 0, true, "water");
        addMove("tackle", "Tackle", "टैकल", "normal", 42, 30, 0, false, "dash");
        addMove("rapid_spin", "Rapid Spin", "रैपिड स्पिन", "normal", 56, 20, 0, false, "dash");
        addMove("razor_leaf", "Razor Leaf", "रेज़र लीफ़", "grass", 68, 20, 0, true, "leaf");
        addMove("vine_whip", "Vine Whip", "वाइन व्हिप", "grass", 52, 25, 0, false, "leaf");
        addMove("solar_beam", "Solar Beam", "सोलर बीम", "grass", 92, 10, 0, true, "leaf");
        addMove("swift", "Swift", "स्विफ्ट", "normal", 60, 20, 0, false, "orb");
        addMove("bite", "Bite", "बाइट", "normal", 56, 25, 0, false, "slash");
        addMove("gust", "Gust", "गस्ट", "flying", 48, 25, 0, false, "wind");
        addMove("wing_attack", "Wing Attack", "विंग अटैक", "flying", 64, 20, 0, false, "wind");
        addMove("air_slash", "Air Slash", "एयर स्लैश", "flying", 76, 15, 0, true, "wind");
        addMove("shadow_ball", "Shadow Ball", "शैडो बॉल", "ghost", 80, 15, 0, true, "ghost");
        addMove("night_shade", "Night Shade", "नाइट शेड", "ghost", 60, 15, 0, false, "ghost");
        addMove("dragon_claw", "Dragon Claw", "ड्रैगन क्लॉ", "dragon", 80, 15, 0, true, "slash");

        addSpecies("pikachu", "Pikachu", "पिकाचू", "electric", "pikachu_front", 84, 60, 44, 92, 1.0f, 0.35f,
            new String[]{"thunderbolt", "iron_tail", "electro_ball", "quick_attack"});
        addSpecies("charmander", "Charmander", "चारमैंडर", "fire", "charmander", 76, 56, 44, 65, 0.96f, 0.45f,
            new String[]{"flamethrower", "ember", "scratch", "quick_attack"});
        addSpecies("squirtle", "Squirtle", "स्क्वर्टल", "water", "squirtle", 80, 52, 62, 48, 0.95f, 0.45f,
            new String[]{"bubble_beam", "water_gun", "rapid_spin", "tackle"});
        addSpecies("bulbasaur", "Bulbasaur", "बल्बासॉर", "grass", "bulbasaur", 82, 54, 54, 50, 0.96f, 0.45f,
            new String[]{"razor_leaf", "vine_whip", "solar_beam", "tackle"});
        addSpecies("eevee", "Eevee", "ईवी", "normal", "eevee", 78, 56, 50, 62, 0.94f, 0.48f,
            new String[]{"swift", "quick_attack", "bite", "tackle"});
        addSpecies("pidgey", "Pidgey", "पिजी", "flying", "pidgey", 68, 48, 42, 68, 0.96f, 0.65f,
            new String[]{"wing_attack", "gust", "quick_attack", "air_slash"});
        addSpecies("gengar", "Gengar", "गैंगर", "ghost", "gengar", 86, 68, 52, 86, 1.02f, 0.30f,
            new String[]{"shadow_ball", "night_shade", "bite", "quick_attack"});
        addSpecies("charizard", "Charizard", "चारीज़ार्ड", "fire", "charizard", 118, 84, 66, 82, 1.22f, 0.12f,
            new String[]{"flamethrower", "dragon_claw", "air_slash", "fire_blast"});

        // Trainers across the Full Story Mode!
        TRAINERS.put("rival_intro", new TrainerTeam("rival_intro", "राइवल ब्लू", "Rival Blue", "rival",
            new String[]{"eevee"}, new int[]{7}, 350, 3, false));
        TRAINERS.put("youngster_rohan", new TrainerTeam("youngster_rohan", "रोहन ट्रेनर", "Youngster Rohan", "rohan",
            new String[]{"pidgey", "squirtle"}, new int[]{7, 8}, 450, 4, false));
        TRAINERS.put("scout_aarav", new TrainerTeam("scout_aarav", "स्काउट आरव", "Scout Aarav", "aarav",
            new String[]{"bulbasaur", "pidgey"}, new int[]{9, 10}, 650, 5, false));
        TRAINERS.put("gym_vikram", new TrainerTeam("gym_vikram", "जिम लीडर विक्रम", "Leader Vikram", "vikram",
            new String[]{"squirtle", "gengar"}, new int[]{11, 12}, 1000, 6, true));
        TRAINERS.put("rival_champion", new TrainerTeam("rival_champion", "चैंपियन राइवल", "Champion Rival", "rival",
            new String[]{"pidgey", "gengar", "charizard"}, new int[]{11, 12, 14}, 2500, 7, true));

        // MAP 0: Pallet Hill (Chapter 1 Story Opening!)
        MapDef pallet = new MapDef();
        pallet.id = MAP_PALLET; pallet.nameHi = "पैलेट हिल गाँव"; pallet.nameEn = "Pallet Hill";
        pallet.bgKey = "bg_title"; pallet.battleBgKey = "bg_battle_forest";
        pallet.minX = 110; pallet.maxX = 1170; pallet.minY = 390; pallet.maxY = 640;
        pallet.npcs.add(new Npc("mom", "mom", "मॉम", "Mom", 260, 505, AnimeCharacterRenderer.DIR_DOWN, null));
        pallet.npcs.add(new Npc("oak", "oak", "प्रोफ़ेसर ओक", "Prof. Oak", 610, 485, AnimeCharacterRenderer.DIR_DOWN, null));
        pallet.npcs.add(new Npc("rival1", "rival", "राइवल ब्लू", "Rival Blue", 915, 505, AnimeCharacterRenderer.DIR_LEFT, "rival_intro"));
        pallet.items.add(new ItemSpot("pallet_ball", 440, 585, "pokeball", 3));
        pallet.portals.add(new Portal(1135, 515, 65, MAP_ROUTE1, 145, 360, "रूट 1 →", "Route 1 →", 2));
        MAPS.add(pallet);

        // MAP 1: Route 1 Viridian Meadow (Matches bg_overworld.jpg!)
        MapDef r1 = new MapDef();
        r1.id = MAP_ROUTE1; r1.nameHi = "रूट 1 · विरिडियन मैदान"; r1.nameEn = "Route 1 Meadow";
        r1.bgKey = "bg_overworld"; r1.battleBgKey = "bg_battle_forest";
        r1.minX = 72; r1.maxX = 1135; r1.minY = 138; r1.maxY = 630;
        r1.obstacles.add(new Obstacle(0, 0, 342, 288));
        r1.obstacles.add(new Obstacle(330, 0, 620, 128));
        r1.obstacles.add(new Obstacle(935, 0, 350, 315));
        r1.obstacles.add(new Obstacle(1112, 310, 175, 145));
        r1.obstacles.add(new Obstacle(0, 582, 392, 140));
        r1.obstacles.add(new Obstacle(562, 552, 720, 170));
        r1.obstacles.add(new Obstacle(392, 650, 175, 72));
        r1.grass.add(new GrassZone(470, 180, 185, 118, new String[]{"bulbasaur", "eevee", "pidgey"}, 6, 9));
        r1.grass.add(new GrassZone(710, 270, 195, 125, new String[]{"charmander", "gengar", "eevee"}, 7, 10));
        r1.grass.add(new GrassZone(445, 405, 210, 120, new String[]{"squirtle", "bulbasaur", "pidgey"}, 6, 9));
        r1.grass.add(new GrassZone(755, 445, 260, 100, new String[]{"squirtle", "charmander", "gengar"}, 7, 10));
        r1.grass.add(new GrassZone(135, 435, 165, 100, new String[]{"pidgey", "eevee", "bulbasaur"}, 5, 8));
        r1.npcs.add(new Npc("nurse", "nurse", "नर्स जॉय", "Nurse Joy", 248, 326, AnimeCharacterRenderer.DIR_DOWN, null));
        r1.npcs.add(new Npc("mart", "mart", "पोके मार्ट", "Poké Mart", 372, 290, AnimeCharacterRenderer.DIR_DOWN, null));
        r1.npcs.add(new Npc("rohan", "rohan", "रोहन ट्रेनर", "Rohan", 685, 365, AnimeCharacterRenderer.DIR_LEFT, "youngster_rohan"));
        r1.items.add(new ItemSpot("r1_great", 635, 150, "greatball", 3));
        r1.items.add(new ItemSpot("r1_pot", 1068, 475, "superpotion", 2));
        r1.portals.add(new Portal(95, 360, 52, MAP_PALLET, 1055, 515, "← पैलेट हिल", "← Pallet Hill", 0));
        r1.portals.add(new Portal(785, 165, 48, MAP_FOREST, 185, 540, "↑ विरिडियन वन", "↑ Viridian Forest", 0));
        r1.portals.add(new Portal(1035, 355, 54, MAP_STADIUM, 200, 540, "स्टेडियम →", "Stadium →", 0));
        MAPS.add(r1);

        // MAP 2: Viridian Forest Clearing
        MapDef fr = new MapDef();
        fr.id = MAP_FOREST; fr.nameHi = "विरिडियन वन"; fr.nameEn = "Viridian Forest";
        fr.bgKey = "bg_battle_forest"; fr.battleBgKey = "bg_battle_forest";
        fr.minX = 95; fr.maxX = 1185; fr.minY = 390; fr.maxY = 640;
        fr.grass.add(new GrassZone(265, 435, 210, 155, new String[]{"bulbasaur", "charmander", "eevee"}, 8, 11));
        fr.grass.add(new GrassZone(605, 420, 225, 165, new String[]{"gengar", "squirtle", "charmander"}, 9, 12));
        fr.grass.add(new GrassZone(875, 455, 165, 130, new String[]{"pikachu", "eevee", "gengar"}, 9, 12));
        fr.npcs.add(new Npc("aarav", "aarav", "स्काउट आरव", "Scout Aarav", 545, 505, AnimeCharacterRenderer.DIR_LEFT, "scout_aarav"));
        fr.items.add(new ItemSpot("fr_ball", 365, 595, "greatball", 3));
        fr.items.add(new ItemSpot("fr_pot", 965, 415, "superpotion", 2));
        fr.portals.add(new Portal(115, 540, 52, MAP_ROUTE1, 785, 245, "← रूट 1", "← Route 1", 0));
        fr.portals.add(new Portal(1155, 515, 54, MAP_STADIUM, 200, 540, "स्टेडियम →", "Stadium →", 0));
        MAPS.add(fr);

        // MAP 3: Grand Anime Stadium (Semi-Final Gym Leader + Champion Rival!)
        MapDef st = new MapDef();
        st.id = MAP_STADIUM; st.nameHi = "ग्रैंड ऐनिमे स्टेडियम"; st.nameEn = "Grand Stadium";
        st.bgKey = "bg_battle_stadium"; st.battleBgKey = "bg_battle_stadium";
        st.minX = 115; st.maxX = 1165; st.minY = 435; st.maxY = 638;
        st.npcs.add(new Npc("nurse_st", "nurse", "हीलर", "Healer", 265, 495, AnimeCharacterRenderer.DIR_DOWN, null));
        st.npcs.add(new Npc("vikram", "vikram", "जिम लीडर विक्रम", "Leader Vikram", 645, 505, AnimeCharacterRenderer.DIR_LEFT, "gym_vikram"));
        st.npcs.add(new Npc("rival_final", "rival", "चैंपियन राइवल", "Champion Rival", 995, 505, AnimeCharacterRenderer.DIR_LEFT, "rival_champion"));
        st.portals.add(new Portal(135, 540, 52, MAP_ROUTE1, 935, 365, "← रूट 1", "← Route 1", 0));
        MAPS.add(st);
    }

    private static void addMove(String id, String en, String hi, String type, int pwr, int pp, int prio, boolean cut, String fx) {
        MOVES.put(id, new Move(id, en, hi, type, pwr, pp, prio, cut, fx));
    }

    private static void addSpecies(String id, String en, String hi, String type, String spr,
                                   int hp, int atk, int def, int spd, float sc, float cr, String[] moves) {
        SPECIES.put(id, new Species(id, en, hi, type, spr, hp, atk, def, spd, sc, cr, moves));
    }

    public static float typeMultiplier(String atkType, String defType) {
        if ("electric".equals(atkType)) {
            if ("water".equals(defType) || "flying".equals(defType)) return 1.8f;
            if ("grass".equals(defType) || "electric".equals(defType) || "dragon".equals(defType)) return 0.6f;
        } else if ("fire".equals(atkType)) {
            if ("grass".equals(defType) || "steel".equals(defType)) return 1.8f;
            if ("water".equals(defType) || "fire".equals(defType) || "dragon".equals(defType)) return 0.6f;
        } else if ("water".equals(atkType)) {
            if ("fire".equals(defType)) return 1.8f;
            if ("grass".equals(defType) || "water".equals(defType) || "dragon".equals(defType)) return 0.6f;
        } else if ("grass".equals(atkType)) {
            if ("water".equals(defType)) return 1.8f;
            if ("fire".equals(defType) || "grass".equals(defType) || "flying".equals(defType) || "steel".equals(defType)) return 0.6f;
        } else if ("flying".equals(atkType)) {
            if ("grass".equals(defType)) return 1.8f;
            if ("electric".equals(defType) || "steel".equals(defType)) return 0.6f;
        } else if ("ghost".equals(atkType) && "ghost".equals(defType)) {
            return 1.8f;
        } else if ("dragon".equals(atkType)) {
            if ("dragon".equals(defType)) return 1.8f;
            if ("steel".equals(defType)) return 0.6f;
        } else if ("normal".equals(atkType)) {
            if ("ghost".equals(defType) || "steel".equals(defType)) return 0.6f;
        }
        return 1.0f;
    }

    public static String typeLabel(String type, String lang) {
        if ("hi".equals(lang)) {
            String v = TYPE_HI.get(type);
            return v != null ? v : type;
        }
        return type.toUpperCase();
    }

    public static String questText(int storyStep, String lang) {
        if ("hi".equals(lang)) {
            switch (storyStep) {
                case 0: return "मिशन: पैलेट हिल में मॉम से मिलें";
                case 1: return "मिशन: प्रोफ़ेसर ओक से अपना पिकाचू लें";
                case 2: return "मिशन: राइवल ब्लू को हराएँ (या रूट 1 जाएँ)";
                case 3: return "मिशन: रूट 1 में रोहन ट्रेनर से लड़ें";
                case 4: return "मिशन: विरिडियन वन में स्काउट आरव को हराएँ";
                case 5: return "मिशन: स्टेडियम में जिम लीडर विक्रम से बैज जीतें";
                case 6: return "मिशन: ग्रैंड फ़ाइनल में चैंपियन राइवल को हराएँ!";
                default: return "चैंपियन! सभी 7 पोकेमॉन पकड़ें और रिमैच खेलें!";
            }
        }
        switch (storyStep) {
            case 0: return "Quest: Talk to Mom at Pallet Hill";
            case 1: return "Quest: Receive Pikachu from Prof. Oak";
            case 2: return "Quest: Battle Rival Blue & head to Route 1";
            case 3: return "Quest: Defeat Youngster Rohan on Route 1";
            case 4: return "Quest: Defeat Scout Aarav in Viridian Forest";
            case 5: return "Quest: Win the Badge from Leader Vikram";
            case 6: return "Quest: Beat Champion Rival in the Grand Final!";
            default: return "Champion! Catch all 7 Pokémon or rematch anytime!";
        }
    }
}
