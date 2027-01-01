"""
Game data & Full Story Mode definitions for Let's Go Pikachu! — Anime Remastered (Python pygame edition).
Zero pixel art, bilingual Hindi + English, 4 connected anime maps, 8 Pokémon, 23 GBA moves.
"""
from dataclasses import dataclass, field
from typing import Dict, List, Tuple
import json, os, random

LW, LH = 1280, 720

DIR_DOWN, DIR_UP, DIR_LEFT, DIR_RIGHT = 0, 1, 2, 3
MAP_PALLET, MAP_ROUTE1, MAP_FOREST, MAP_STADIUM = 0, 1, 2, 3

TYPE_COLORS: Dict[str, Tuple[int, int, int]] = {
    "electric": (245, 184, 0),
    "fire": (242, 100, 34),
    "water": (43, 147, 240),
    "grass": (52, 180, 86),
    "normal": (154, 158, 168),
    "flying": (108, 162, 245),
    "ghost": (126, 84, 200),
    "steel": (127, 147, 168),
    "dragon": (92, 90, 224),
}

TYPE_HI = {
    "electric": "इलेक्ट्रिक", "fire": "फ़ायर", "water": "वॉटर", "grass": "ग्रास",
    "normal": "नॉर्मल", "flying": "फ़्लाइंग", "ghost": "घोस्ट", "steel": "स्टील", "dragon": "ड्रैगन",
}

TYPE_CHART = {
    "electric": {"water": 1.8, "flying": 1.8, "grass": 0.6, "electric": 0.6, "dragon": 0.6},
    "fire": {"grass": 1.8, "steel": 1.8, "water": 0.6, "fire": 0.6, "dragon": 0.6},
    "water": {"fire": 1.8, "grass": 0.6, "water": 0.6, "dragon": 0.6},
    "grass": {"water": 1.8, "fire": 0.6, "grass": 0.6, "flying": 0.6, "steel": 0.6},
    "flying": {"grass": 1.8, "electric": 0.6, "steel": 0.6},
    "ghost": {"ghost": 1.8},
    "dragon": {"dragon": 1.8, "steel": 0.6},
    "normal": {"ghost": 0.6, "steel": 0.6},
}

MOVES = {
    "thunderbolt":  {"en": "Thunderbolt",  "hi": "थंडरबोल्ट",   "type": "electric", "power": 82, "pp": 15, "prio": 0, "cutin": True,  "fx": "lightning"},
    "quick_attack": {"en": "Quick Attack", "hi": "क्विक अटैक",  "type": "normal",   "power": 48, "pp": 25, "prio": 1, "cutin": False, "fx": "dash"},
    "iron_tail":    {"en": "Iron Tail",    "hi": "आयरन टेल",     "type": "steel",    "power": 75, "pp": 15, "prio": 0, "cutin": True,  "fx": "slash"},
    "electro_ball": {"en": "Electro Ball", "hi": "इलेक्ट्रो बॉल","type": "electric", "power": 68, "pp": 15, "prio": 0, "cutin": False, "fx": "orb"},
    "flamethrower": {"en": "Flamethrower", "hi": "फ्लेमथ्रोअर",  "type": "fire",     "power": 82, "pp": 15, "prio": 0, "cutin": True,  "fx": "flame"},
    "ember":        {"en": "Ember",        "hi": "एम्बर",        "type": "fire",     "power": 46, "pp": 25, "prio": 0, "cutin": False, "fx": "flame"},
    "scratch":      {"en": "Scratch",      "hi": "स्क्रैच",      "type": "normal",   "power": 42, "pp": 30, "prio": 0, "cutin": False, "fx": "slash"},
    "fire_blast":   {"en": "Fire Blast",   "hi": "फायर ब्लास्ट", "type": "fire",     "power": 96, "pp": 8,  "prio": 0, "cutin": True,  "fx": "flame"},
    "water_gun":    {"en": "Water Gun",    "hi": "वॉटर गन",      "type": "water",    "power": 52, "pp": 25, "prio": 0, "cutin": False, "fx": "water"},
    "bubble_beam":  {"en": "Bubble Beam",  "hi": "बबल बीम",      "type": "water",    "power": 74, "pp": 15, "prio": 0, "cutin": True,  "fx": "water"},
    "tackle":       {"en": "Tackle",       "hi": "टैकल",         "type": "normal",   "power": 42, "pp": 30, "prio": 0, "cutin": False, "fx": "dash"},
    "rapid_spin":   {"en": "Rapid Spin",   "hi": "रैपिड स्पिन",  "type": "normal",   "power": 56, "pp": 20, "prio": 0, "cutin": False, "fx": "dash"},
    "razor_leaf":   {"en": "Razor Leaf",   "hi": "रेज़र लीफ़",    "type": "grass",    "power": 68, "pp": 20, "prio": 0, "cutin": True,  "fx": "leaf"},
    "vine_whip":    {"en": "Vine Whip",    "hi": "वाइन व्हिप",   "type": "grass",    "power": 52, "pp": 25, "prio": 0, "cutin": False, "fx": "leaf"},
    "solar_beam":   {"en": "Solar Beam",   "hi": "सोलर बीम",     "type": "grass",    "power": 92, "pp": 10, "prio": 0, "cutin": True,  "fx": "leaf"},
    "swift":        {"en": "Swift",        "hi": "स्विफ्ट",       "type": "normal",   "power": 60, "pp": 20, "prio": 0, "cutin": False, "fx": "orb"},
    "bite":         {"en": "Bite",         "hi": "बाइट",         "type": "normal",   "power": 56, "pp": 25, "prio": 0, "cutin": False, "fx": "slash"},
    "gust":         {"en": "Gust",         "hi": "गस्ट",         "type": "flying",   "power": 48, "pp": 25, "prio": 0, "cutin": False, "fx": "wind"},
    "wing_attack":  {"en": "Wing Attack",  "hi": "विंग अटैक",    "type": "flying",   "power": 64, "pp": 20, "prio": 0, "cutin": False, "fx": "wind"},
    "air_slash":    {"en": "Air Slash",    "hi": "एयर स्लैश",    "type": "flying",   "power": 76, "pp": 15, "prio": 0, "cutin": True,  "fx": "wind"},
    "shadow_ball":  {"en": "Shadow Ball",  "hi": "शैडो बॉल",     "type": "ghost",    "power": 80, "pp": 15, "prio": 0, "cutin": True,  "fx": "ghost"},
    "night_shade":  {"en": "Night Shade",  "hi": "नाइट शेड",     "type": "ghost",    "power": 60, "pp": 15, "prio": 0, "cutin": False, "fx": "ghost"},
    "dragon_claw":  {"en": "Dragon Claw",  "hi": "ड्रैगन क्लॉ",  "type": "dragon",   "power": 80, "pp": 15, "prio": 0, "cutin": True,  "fx": "slash"},
}

SPECIES = {
    "pikachu":    {"en": "Pikachu",    "hi": "पिकाचू",     "type": "electric", "sprite": "pikachu_front", "hp": 84,  "atk": 60, "def": 44, "spd": 92, "scale": 1.00, "catch": 0.35, "moves": ["thunderbolt", "iron_tail", "electro_ball", "quick_attack"]},
    "charmander": {"en": "Charmander", "hi": "चारमैंडर",   "type": "fire",     "sprite": "charmander",    "hp": 76,  "atk": 56, "def": 44, "spd": 65, "scale": 0.96, "catch": 0.45, "moves": ["flamethrower", "ember", "scratch", "quick_attack"]},
    "squirtle":   {"en": "Squirtle",   "hi": "स्क्वर्टल",   "type": "water",    "sprite": "squirtle",      "hp": 80,  "atk": 52, "def": 62, "spd": 48, "scale": 0.95, "catch": 0.45, "moves": ["bubble_beam", "water_gun", "rapid_spin", "tackle"]},
    "bulbasaur":  {"en": "Bulbasaur",  "hi": "बल्बासॉर",    "type": "grass",    "sprite": "bulbasaur",     "hp": 82,  "atk": 54, "def": 54, "spd": 50, "scale": 0.96, "catch": 0.45, "moves": ["razor_leaf", "vine_whip", "solar_beam", "tackle"]},
    "eevee":      {"en": "Eevee",      "hi": "ईवी",        "type": "normal",   "sprite": "eevee",         "hp": 78,  "atk": 56, "def": 50, "spd": 62, "scale": 0.94, "catch": 0.48, "moves": ["swift", "quick_attack", "bite", "tackle"]},
    "pidgey":     {"en": "Pidgey",     "hi": "पिजी",       "type": "flying",   "sprite": "pidgey",        "hp": 68,  "atk": 48, "def": 42, "spd": 68, "scale": 0.96, "catch": 0.65, "moves": ["wing_attack", "gust", "quick_attack", "air_slash"]},
    "gengar":     {"en": "Gengar",     "hi": "गैंगर",      "type": "ghost",    "sprite": "gengar",        "hp": 86,  "atk": 68, "def": 52, "spd": 86, "scale": 1.02, "catch": 0.30, "moves": ["shadow_ball", "night_shade", "bite", "quick_attack"]},
    "charizard":  {"en": "Charizard",  "hi": "चारीज़ार्ड",  "type": "fire",     "sprite": "charizard",     "hp": 118, "atk": 84, "def": 66, "spd": 82, "scale": 1.22, "catch": 0.12, "moves": ["flamethrower", "dragon_claw", "air_slash", "fire_blast"]},
}

TRAINERS = {
    "rival_intro":    {"hi": "राइवल ब्लू",      "en": "Rival Blue",      "role": "rival",  "team": [("eevee", 7)],                                  "coins": 350,  "story": 3, "badge": False},
    "youngster_rohan":{"hi": "रोहन ट्रेनर",     "en": "Youngster Rohan", "role": "rohan",  "team": [("pidgey", 7), ("squirtle", 8)],                "coins": 450,  "story": 4, "badge": False},
    "scout_aarav":    {"hi": "स्काउट आरव",     "en": "Scout Aarav",     "role": "aarav",  "team": [("bulbasaur", 9), ("pidgey", 10)],              "coins": 650,  "story": 5, "badge": False},
    "gym_vikram":     {"hi": "जिम लीडर विक्रम","en": "Leader Vikram",   "role": "vikram", "team": [("squirtle", 11), ("gengar", 12)],              "coins": 1000, "story": 6, "badge": True},
    "rival_champion": {"hi": "चैंपियन राइवल",   "en": "Champion Rival",  "role": "rival",  "team": [("pidgey", 11), ("gengar", 12), ("charizard", 14)], "coins": 2500, "story": 7, "badge": True},
}

MAPS = [
    {
        "id": MAP_PALLET, "hi": "पैलेट हिल गाँव", "en": "Pallet Hill", "bg": "bg_title", "battle_bg": "bg_battle_forest",
        "bounds": (110, 1170, 390, 640), "obstacles": [], "grass": [],
        "npcs": [
            {"id": "mom", "role": "mom", "hi": "मॉम", "en": "Mom", "x": 260, "y": 505, "dir": DIR_DOWN, "trainer": None},
            {"id": "oak", "role": "oak", "hi": "प्रोफ़ेसर ओक", "en": "Prof. Oak", "x": 610, "y": 485, "dir": DIR_DOWN, "trainer": None},
            {"id": "rival1", "role": "rival", "hi": "राइवल ब्लू", "en": "Rival Blue", "x": 915, "y": 505, "dir": DIR_LEFT, "trainer": "rival_intro"},
        ],
        "items": [{"id": "pallet_ball", "x": 440, "y": 585, "item": "pokeball", "qty": 3}],
        "portals": [{"x": 1135, "y": 515, "r": 65, "target": MAP_ROUTE1, "tx": 155, "ty": 360, "hi": "रूट 1 →", "en": "Route 1 →", "min_story": 2}],
    },
    {
        "id": MAP_ROUTE1, "hi": "रूट 1 · विरिडियन मैदान", "en": "Route 1 Meadow", "bg": "bg_overworld", "battle_bg": "bg_battle_forest",
        "bounds": (72, 1135, 138, 630),
        "obstacles": [(0,0,342,288),(330,0,620,128),(935,0,350,315),(1112,310,175,145),(0,582,392,140),(562,552,720,170),(392,650,175,72)],
        "grass": [
            (470,180,185,118,["bulbasaur","eevee","pidgey"],6,9),
            (710,270,195,125,["charmander","gengar","eevee"],7,10),
            (445,405,210,120,["squirtle","bulbasaur","pidgey"],6,9),
            (755,445,260,100,["squirtle","charmander","gengar"],7,10),
            (135,435,165,100,["pidgey","eevee","bulbasaur"],5,8),
        ],
        "npcs": [
            {"id": "nurse", "role": "nurse", "hi": "नर्स जॉय", "en": "Nurse Joy", "x": 248, "y": 326, "dir": DIR_DOWN, "trainer": None},
            {"id": "mart", "role": "mart", "hi": "पोके मार्ट", "en": "Poké Mart", "x": 372, "y": 290, "dir": DIR_DOWN, "trainer": None},
            {"id": "rohan", "role": "rohan", "hi": "रोहन ट्रेनर", "en": "Rohan", "x": 685, "y": 365, "dir": DIR_LEFT, "trainer": "youngster_rohan"},
        ],
        "items": [
            {"id": "r1_great", "x": 635, "y": 150, "item": "greatball", "qty": 3},
            {"id": "r1_pot", "x": 1068, "y": 475, "item": "superpotion", "qty": 2},
        ],
        "portals": [
            {"x": 95, "y": 360, "r": 52, "target": MAP_PALLET, "tx": 1055, "ty": 515, "hi": "← पैलेट हिल", "en": "← Pallet Hill", "min_story": 0},
            {"x": 785, "y": 165, "r": 48, "target": MAP_FOREST, "tx": 185, "ty": 540, "hi": "↑ विरिडियन वन", "en": "↑ Viridian Forest", "min_story": 0},
            {"x": 1035, "y": 355, "r": 54, "target": MAP_STADIUM, "tx": 200, "ty": 540, "hi": "स्टेडियम →", "en": "Stadium →", "min_story": 0},
        ],
    },
    {
        "id": MAP_FOREST, "hi": "विरिडियन वन", "en": "Viridian Forest", "bg": "bg_battle_forest", "battle_bg": "bg_battle_forest",
        "bounds": (95, 1185, 390, 640), "obstacles": [],
        "grass": [
            (265,435,210,155,["bulbasaur","charmander","eevee"],8,11),
            (605,420,225,165,["gengar","squirtle","charmander"],9,12),
            (875,455,165,130,["pikachu","eevee","gengar"],9,12),
        ],
        "npcs": [{"id": "aarav", "role": "aarav", "hi": "स्काउट आरव", "en": "Scout Aarav", "x": 545, "y": 505, "dir": DIR_LEFT, "trainer": "scout_aarav"}],
        "items": [
            {"id": "fr_ball", "x": 365, "y": 595, "item": "greatball", "qty": 3},
            {"id": "fr_pot", "x": 965, "y": 415, "item": "superpotion", "qty": 2},
        ],
        "portals": [
            {"x": 115, "y": 540, "r": 52, "target": MAP_ROUTE1, "tx": 785, "ty": 245, "hi": "← रूट 1", "en": "← Route 1", "min_story": 0},
            {"x": 1155, "y": 515, "r": 54, "target": MAP_STADIUM, "tx": 200, "ty": 540, "hi": "स्टेडियम →", "en": "Stadium →", "min_story": 0},
        ],
    },
    {
        "id": MAP_STADIUM, "hi": "ग्रैंड ऐनिमे स्टेडियम", "en": "Grand Stadium", "bg": "bg_battle_stadium", "battle_bg": "bg_battle_stadium",
        "bounds": (115, 1165, 435, 638), "obstacles": [], "grass": [],
        "npcs": [
            {"id": "nurse_st", "role": "nurse", "hi": "हीलर", "en": "Healer", "x": 265, "y": 495, "dir": DIR_DOWN, "trainer": None},
            {"id": "vikram", "role": "vikram", "hi": "जिम लीडर विक्रम", "en": "Leader Vikram", "x": 645, "y": 505, "dir": DIR_LEFT, "trainer": "gym_vikram"},
            {"id": "rival_final", "role": "rival", "hi": "चैंपियन राइवल", "en": "Champion Rival", "x": 995, "y": 505, "dir": DIR_LEFT, "trainer": "rival_champion"},
        ],
        "items": [],
        "portals": [{"x": 135, "y": 540, "r": 52, "target": MAP_ROUTE1, "tx": 935, "ty": 365, "hi": "← रूट 1", "en": "← Route 1", "min_story": 0}],
    },
]

def type_mult(atk_t: str, def_t: str) -> float:
    return TYPE_CHART.get(atk_t, {}).get(def_t, 1.0)

@dataclass
class Pokemon:
    species_id: str
    level: int
    xp: int = 0
    xp_next: int = 60
    max_hp: int = 80
    hp: int = 80
    atk: int = 50
    def_: int = 44
    spd: int = 60
    moves: List[dict] = field(default_factory=list)

    @classmethod
    def create(cls, species_id: str, level: int = 8) -> "Pokemon":
        sp = SPECIES[species_id]
        sc = 1.0 + (level - 5) * 0.085
        mhp = round(sp["hp"] * sc)
        return cls(
            species_id=species_id, level=level, xp=0, xp_next=level * 42 + 30,
            max_hp=mhp, hp=mhp, atk=round(sp["atk"] * sc),
            def_=round(sp["def"] * sc), spd=round(sp["spd"] * sc),
            moves=[{"id": mid, "pp": MOVES[mid]["pp"], "max_pp": MOVES[mid]["pp"]} for mid in sp["moves"]],
        )

    def heal(self):
        self.hp = self.max_hp
        for m in self.moves:
            m["pp"] = m["max_pp"]

    def calc_damage(self, move_id: str, target: "Pokemon", crit_roll: float = None):
        mv = MOVES[move_id]
        mult = type_mult(mv["type"], SPECIES[target.species_id]["type"])
        crit = 1.5 if (random.random() if crit_roll is None else crit_roll) < 0.14 else 1.0
        rand_f = 0.88 + random.random() * 0.22
        dmg = max(8, round(((self.level * 0.45 + 2) * mv["power"] * (self.atk / max(25, target.def_)) / 24 + 5) * mult * crit * rand_f))
        return dmg, mult, crit > 1.0

    def gain_xp(self, amount: int) -> bool:
        self.xp += amount
        if self.xp >= self.xp_next:
            self.xp -= self.xp_next
            self.level += 1
            self.xp_next = self.level * 42 + 30
            self.max_hp += 10
            self.hp = min(self.max_hp, self.hp + 18)
            self.atk += 5
            self.def_ += 4
            self.spd += 5
            return True
        return False

def quest_text(step: int, lang: str) -> str:
    hi_map = {
        0: "मिशन: पैलेट हिल में मॉम से मिलें",
        1: "मिशन: प्रोफ़ेसर ओक से अपना पिकाचू लें",
        2: "मिशन: राइवल ब्लू को हराएँ (या रूट 1 जाएँ)",
        3: "मिशन: रूट 1 में रोहन ट्रेनर से लड़ें",
        4: "मिशन: विरिडियन वन में स्काउट आरव को हराएँ",
        5: "मिशन: स्टेडियम में जिम लीडर विक्रम से बैज जीतें",
        6: "मिशन: ग्रैंड फ़ाइनल में चैंपियन राइवल को हराएँ!",
    }
    en_map = {
        0: "Quest: Talk to Mom at Pallet Hill",
        1: "Quest: Receive Pikachu from Prof. Oak",
        2: "Quest: Battle Rival Blue & head to Route 1",
        3: "Quest: Defeat Youngster Rohan on Route 1",
        4: "Quest: Defeat Scout Aarav in Viridian Forest",
        5: "Quest: Win the Badge from Leader Vikram",
        6: "Quest: Beat Champion Rival in the Grand Final!",
    }
    if lang == "hi":
        return hi_map.get(step, "चैंपियन! सभी 8 पोकेमॉन पकड़ें!")
    return en_map.get(step, "Champion! Catch all 8 Pokémon!")

def save_state(path: str, data: dict):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

def load_state(path: str) -> dict:
    if not os.path.exists(path):
        return {}
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)
