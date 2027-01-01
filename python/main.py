"""
Let's Go Pikachu! — 2D HD Anime Remastered (Python / pygame Desktop Edition v2.1)
Full Story Mode · 4 Connected Anime Maps · 4-Directional Walking Animation
Classic GBA Battle Engine · Party Switcher · Poké Mart · Hall of Fame · HI/EN Toggle
Run: pip install -r requirements.txt && python main.py
"""
import math, os, random, sys
import pygame
from story_data import (
    LW, LH, DIR_DOWN, DIR_UP, DIR_LEFT, DIR_RIGHT,
    MAP_PALLET, MAP_ROUTE1, MAP_FOREST, MAP_STADIUM,
    TYPE_COLORS, TYPE_HI, MOVES, SPECIES, TRAINERS, MAPS,
    Pokemon, type_mult, quest_text, save_state, load_state,
)

ASSETS_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets")
SAVE_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "save_data.json")

UI_TEXT = {
    "hi": {
        "title": "लेट्स गो पिकाचू!",
        "start": "एडवेंचर शुरू करें",
        "continue": "जारी रखें",
        "quick": "सीधा स्टेडियम बैटल",
        "save": "सेव",
        "menu": "टीम / बैग",
        "close": "वापस",
        "fight": "लड़ो",
        "bag": "बैग",
        "pokemon": "पोकेमॉन",
        "run": "भागो",
        "back": "← वापस",
        "mart": "पोके मार्ट",
        "buy": "खरीदें",
        "hof": "चैंपियन हॉल ऑफ़ फ़ेम!",
        "keep": "आगे खेलें",
        "rematch": "राइवल रिमैच",
        "saved": "गेम सेव हो गया! ✓",
        "healed": "सभी पोकेमॉन पूरी तरह ठीक हो गए! ✨",
        "pika_joy": "पिका-पिका! पिकाचू बहुत खुश है! ⚡",
        "no_run": "ट्रेनर बैटल से भाग नहीं सकते!",
        "low_coins": "कॉइन कम हैं!",
        "pokeball": "पोकेबॉल", "greatball": "ग्रेट बॉल",
        "potion": "पोशन", "superpotion": "सुपर पोशन",
    },
    "en": {
        "title": "LET'S GO! PIKACHU",
        "start": "Start Adventure",
        "continue": "Continue",
        "quick": "Quick Stadium Battle",
        "save": "Save",
        "menu": "Party / Bag",
        "close": "Close",
        "fight": "FIGHT",
        "bag": "BAG",
        "pokemon": "POKÉMON",
        "run": "RUN",
        "back": "← Back",
        "mart": "Poké Mart",
        "buy": "Buy",
        "hof": "CHAMPION HALL OF FAME!",
        "keep": "Keep Exploring",
        "rematch": "Rematch Rival",
        "saved": "Game saved! ✓",
        "healed": "All Pokémon fully healed! ✨",
        "pika_joy": "Pika-pika! Pikachu is happy! ⚡",
        "no_run": "Can't run from a trainer battle!",
        "low_coins": "Not enough Coins!",
        "pokeball": "Poké Ball", "greatball": "Great Ball",
        "potion": "Potion", "superpotion": "Super Potion",
    },
}


def draw_anime_character(surf, shadow_surf, role, cx, foot_y, direction, walk_phase, walking, t):
    """Crisp anti-aliased 4-directional cel-shaded anime trainer / NPC renderer."""
    palettes = {
        "hero":   ((31, 108, 224), (83, 163, 255), (31, 36, 48),  (238, 48, 56),  True,  True),
        "rival":  ((74, 46, 168),  (123, 93, 240), (117, 59, 36), (57, 66, 92),   False, False),
        "oak":    ((242, 245, 250),(255, 255, 255),(140, 146, 158),(74, 53, 37),  False, False),
        "mom":    ((232, 106, 140),(255, 157, 183),(110, 59, 37), (143, 78, 46),  False, False),
        "nurse":  ((255, 178, 200),(255, 219, 230),(240, 110, 150),(217, 74, 118),False, False),
        "mart":   ((31, 158, 122), (76, 209, 171), (42, 59, 76),  (28, 135, 204), True,  False),
        "rohan":  ((240, 154, 31), (255, 201, 94), (59, 40, 30),  (31, 158, 80),  True,  False),
        "aarav":  ((47, 148, 74),  (98, 201, 125), (43, 51, 30),  (107, 142, 35), True,  False),
        "vikram": ((217, 48, 64),  (255, 110, 117),(28, 29, 46),  (156, 22, 34),  False, False),
    }
    jacket, jacket_hi, hair, cap_col, has_cap, has_pack = palettes.get(role, palettes["hero"])
    skin = (255, 217, 184)
    outline = (29, 25, 38)
    bob = -abs(math.sin(walk_phase * 2)) * 7 if walking else math.sin(t * 2.4) * 1.8
    stride = math.sin(walk_phase) * 9 if walking else 0
    swing = math.sin(walk_phase) * 8 if walking else 0

    # Soft translucent SRCALPHA ground shadow
    surf.blit(shadow_surf, (int(cx) - 26, int(foot_y) - 8))
    y = foot_y + bob
    side = direction in (DIR_LEFT, DIR_RIGHT)
    back = direction == DIR_UP
    flip = -1 if direction == DIR_LEFT else 1

    if has_pack and not back:
        px = cx - 18 if not side else cx - 14 * flip - 8
        pygame.draw.rect(surf, (242, 184, 36), (px, y - 50, 36 if not side else 18, 26), border_radius=8)
        pygame.draw.rect(surf, outline, (px, y - 50, 36 if not side else 18, 26), 3, border_radius=8)

    lx_off = (-8, 8) if not side else (0, 0)
    for idx, ox in enumerate(lx_off):
        sy = stride if idx == 0 else -stride
        pygame.draw.rect(surf, (45, 60, 84), (cx + ox - 5, y - 20, 10, max(10, 17 + sy * 0.45)), border_radius=4)
        pygame.draw.rect(surf, outline, (cx + ox - 5, y - 20, 10, max(10, 17 + sy * 0.45)), 2, border_radius=4)
        pygame.draw.rect(surf, cap_col if role == "hero" else (59, 66, 92), (cx + ox - 6, y - 7 + sy * 0.45, 13, 8), border_radius=4)

    if not side:
        pygame.draw.line(surf, outline, (cx - 18, y - 46), (cx - 21, y - 24 - swing * 0.7), 10)
        pygame.draw.line(surf, jacket, (cx - 18, y - 46), (cx - 21, y - 24 - swing * 0.7), 6)
        pygame.draw.line(surf, outline, (cx + 18, y - 46), (cx + 21, y - 24 + swing * 0.7), 10)
        pygame.draw.line(surf, jacket, (cx + 18, y - 46), (cx + 21, y - 24 + swing * 0.7), 6)

    tw = 26 if side else 36
    pygame.draw.rect(surf, jacket, (cx - tw // 2, y - 50, tw, 32), border_radius=9)
    if not back and not side:
        pygame.draw.rect(surf, (255, 255, 255), (cx - 5, y - 48, 10, 28))
        pygame.draw.rect(surf, jacket_hi, (cx - 2, y - 48, 4, 28))
    pygame.draw.rect(surf, outline, (cx - tw // 2, y - 50, tw, 32), 3, border_radius=9)

    if has_pack and back:
        pygame.draw.rect(surf, (242, 184, 36), (cx - 16, y - 48, 32, 26), border_radius=8)
        pygame.draw.rect(surf, outline, (cx - 16, y - 48, 32, 26), 3, border_radius=8)

    hy = y - 68
    pygame.draw.circle(surf, skin, (int(cx), int(hy)), 18)
    pygame.draw.circle(surf, outline, (int(cx), int(hy)), 18, 3)

    if back:
        pygame.draw.circle(surf, hair, (int(cx), int(hy - 2)), 19)
        pygame.draw.circle(surf, outline, (int(cx), int(hy - 2)), 19, 3)
    else:
        if (t % 4.3) <= 4.18:
            ex_list = (cx + 7 * flip,) if side else (cx - 6, cx + 6)
            for ex in ex_list:
                pygame.draw.ellipse(surf, (26, 30, 43), (ex - 3, hy - 3, 6, 9))
                pygame.draw.circle(surf, (255, 255, 255), (int(ex + 1), int(hy - 1)), 1)
        pygame.draw.arc(surf, (107, 50, 32), (cx - 5 + (5 * flip if side else 0), hy + 5, 10, 7), 3.3, 6.1, 2)

    if has_cap:
        pygame.draw.arc(surf, cap_col, (cx - 19, hy - 22, 38, 34), 0, math.pi, 18)
        brim_x = cx - 2 if (side and flip > 0) else (cx - 22 if side else cx - 18)
        brim_w = 24 if side else 36
        pygame.draw.rect(surf, cap_col, (brim_x, hy - 7, brim_w, 7), border_radius=3)
        pygame.draw.rect(surf, outline, (brim_x, hy - 7, brim_w, 7), 2, border_radius=3)
    elif not back:
        pts = [(cx - 18, hy - 4), (cx - 21, hy - 14), (cx - 9, hy - 13), (cx - 3, hy - 24),
               (cx + 5, hy - 15), (cx + 13, hy - 23), (cx + 20, hy - 10), (cx + 17, hy - 2)]
        pygame.draw.polygon(surf, hair, pts)
        pygame.draw.polygon(surf, outline, pts, 2)


class AnimeGameApp:
    def __init__(self):
        pygame.init()
        pygame.display.set_caption("Let's Go! Pikachu — 2D HD Anime Remastered (Python v2.1)")
        self.screen = pygame.display.set_mode((LW, LH))
        self.clock = pygame.time.Clock()
        self.font_lg = pygame.font.SysFont(["Noto Sans Devanagari", "Segoe UI", "DejaVu Sans"], 52, bold=True)
        self.font_md = pygame.font.SysFont(["Noto Sans Devanagari", "Segoe UI", "DejaVu Sans"], 24, bold=True)
        self.font_sm = pygame.font.SysFont(["Noto Sans Devanagari", "Segoe UI", "DejaVu Sans"], 18, bold=True)
        self.images = self._load_images()
        self.shadow = pygame.Surface((52, 16), pygame.SRCALPHA)
        pygame.draw.ellipse(self.shadow, (18, 38, 24, 96), (0, 0, 52, 16))
        if "app_icon" in self.images:
            pygame.display.set_icon(self.images["app_icon"])

        self.lang = "en"
        self.scene = "title"  # title | overworld | battle | hof
        self.overlay = None   # None | menu | mart
        self.has_save = os.path.exists(SAVE_FILE)
        self.map_id = MAP_PALLET
        self.story_step = 0
        self.coins = 500
        self.badges = 0
        self.party = [Pokemon.create("pikachu", 8)]
        self.caught = {"pikachu"}
        self.defeated = set()
        self.collected = set()
        self.bag = {"pokeball": 8, "greatball": 3, "potion": 4, "superpotion": 1}

        self.px, self.py, self.pdir, self.pwalk_p = 290.0, 545.0, DIR_DOWN, 0.0
        self.fx, self.fy, self.fdir, self.fwalk_p = 235.0, 550.0, DIR_DOWN, 0.0
        self.trail = []
        self.grass_cd = 0.0
        self.toast = ""
        self.toast_t = 0.0
        self.dialog = []
        self.dialog_speaker = ""
        self.dialog_after = None

        self.battle = None
        self.petals = [[random.uniform(0, LW), random.uniform(0, LH), random.uniform(14, 28)] for _ in range(24)]
        self.confetti = []
        self.t = 0.0
        self.buttons = []
        self._walking_flag = False

    def tr(self, key):
        return UI_TEXT[self.lang][key]

    def _load_images(self):
        imgs = {}
        icon_p = os.path.join(ASSETS_DIR, "app_icon.png")
        if os.path.exists(icon_p):
            imgs["app_icon"] = pygame.image.load(icon_p).convert_alpha()
        for sub in ("bg", "sprites"):
            d = os.path.join(ASSETS_DIR, sub)
            if not os.path.isdir(d):
                continue
            for fn in os.listdir(d):
                if fn.endswith((".png", ".jpg")):
                    key = os.path.splitext(fn)[0]
                    im = pygame.image.load(os.path.join(d, fn))
                    imgs[key] = im.convert_alpha() if fn.endswith(".png") else im.convert()
        return imgs

    def _save(self):
        save_state(SAVE_FILE, {
            "lang": self.lang, "map_id": self.map_id, "story_step": self.story_step,
            "coins": self.coins, "badges": self.badges, "px": self.px, "py": self.py,
            "bag": self.bag, "caught": list(self.caught), "defeated": list(self.defeated),
            "collected": list(self.collected),
            "party": [m.__dict__ for m in self.party],
        })
        self.has_save = True
        self.toast, self.toast_t = self.tr("saved"), 2.0

    def _load(self):
        d = load_state(SAVE_FILE)
        if not d:
            return
        self.lang = d.get("lang", "en")
        self.map_id = d.get("map_id", MAP_PALLET)
        self.story_step = d.get("story_step", 0)
        self.coins = d.get("coins", 500)
        self.badges = d.get("badges", 0)
        self.px, self.py = d.get("px", 290.0), d.get("py", 545.0)
        self.fx, self.fy = self.px - 42, self.py + 6
        self.bag = d.get("bag", self.bag)
        self.caught = set(d.get("caught", ["pikachu"]))
        self.defeated = set(d.get("defeated", []))
        self.collected = set(d.get("collected", []))
        self.party = [Pokemon(**p) for p in d.get("party", [])] or [Pokemon.create("pikachu", 8)]
        self.scene = "overworld"

    def _name(self, sp_id):
        return SPECIES[sp_id][self.lang]

    def _move_name(self, mid):
        return MOVES[mid][self.lang]

    def _start_battle(self, is_trainer, trainer_id=None, wild_sp=None, wild_lv=8, bg_key="bg_battle_forest"):
        self.overlay = None
        if is_trainer:
            tr = TRAINERS[trainer_id]
            team = [Pokemon.create(sp, lv) for sp, lv in tr["team"]]
            msg = f"{tr[self.lang]} sent out {self._name(team[0].species_id)}!"
        else:
            team = [Pokemon.create(wild_sp, wild_lv)]
            msg = f"A wild {self._name(wild_sp)} appeared!"
        self.battle = {
            "is_trainer": is_trainer, "trainer_id": trainer_id, "bg": bg_key,
            "p_idx": next((i for i, m in enumerate(self.party) if m.hp > 0), 0),
            "enemy_team": team, "e_idx": 0, "menu": "main", "msg": msg,
            "fx": None, "fx_t": 0.0, "fx_col": (255, 232, 77),
        }
        self.scene = "battle"

    def _spawn_confetti(self):
        cols = [(255, 212, 38), (255, 77, 106), (63, 168, 255), (75, 224, 122), (255, 255, 255), (178, 123, 255)]
        self.confetti = [[random.uniform(0, LW), random.uniform(-240, 0), random.uniform(110, 210), random.choice(cols)] for _ in range(85)]

    def _interact(self):
        if self.dialog:
            self.dialog.pop(0)
            if not self.dialog and self.dialog_after:
                fn = self.dialog_after
                self.dialog_after = None
                fn()
            return
        m = MAPS[self.map_id]
        for npc in m["npcs"]:
            if math.hypot(self.px - npc["x"], self.py - npc["y"]) < 98:
                if npc["id"] == "mom":
                    if self.story_step == 0:
                        self.story_step = 1
                    for pm in self.party:
                        pm.heal()
                    self.dialog_speaker = npc[self.lang]
                    self.dialog = ["Prof. Oak is waiting ahead with your partner Pikachu!", "Your team is healed & ready!"]
                elif npc["id"] == "oak":
                    if self.story_step <= 1:
                        self.story_step = 2
                    self.dialog_speaker = npc[self.lang]
                    self.dialog = ["Take care of Pikachu! Challenge Rival Blue ahead!", "Then travel through Route 1 & Viridian Forest to the Grand Stadium!"]
                elif npc["id"] in ("nurse", "nurse_st"):
                    for pm in self.party:
                        pm.heal()
                    self.toast, self.toast_t = self.tr("healed"), 2.4
                elif npc["id"] == "mart":
                    self.overlay = "mart"
                elif npc["trainer"]:
                    tid = npc["trainer"]
                    tr = TRAINERS[tid]
                    if tid == "rival_champion" and "gym_vikram" not in self.defeated:
                        self.dialog_speaker = npc[self.lang]
                        self.dialog = ["Defeat Gym Leader Vikram first to earn the Stadium Badge!"]
                        return
                    self.dialog_speaker = npc[self.lang]
                    self.dialog = [f"Let's battle, Trainer! ({tr[self.lang]})"]
                    self.dialog_after = lambda t_id=tid: self._start_battle(True, t_id, bg_key="bg_battle_stadium")
                return
        self.toast, self.toast_t = self.tr("pika_joy"), 2.0

    def _buy_item(self, key):
        prices = {"pokeball": 200, "greatball": 450, "potion": 250, "superpotion": 500}
        price = prices[key]
        if self.coins < price:
            self.toast, self.toast_t = self.tr("low_coins"), 1.8
            return
        self.coins -= price
        self.bag[key] = self.bag.get(key, 0) + 1
        self._save()

    def _handle_battle_btn(self, bid):
        b = self.battle
        if not b:
            return
        pm = self.party[b["p_idx"]]
        em = b["enemy_team"][b["e_idx"]]
        if bid == "fight":
            b["menu"] = "fight"
        elif bid == "bag":
            b["menu"] = "bag"
        elif bid == "party":
            b["menu"] = "party"
        elif bid == "back":
            b["menu"] = "main"
        elif bid == "run":
            if b["is_trainer"]:
                b["msg"] = self.tr("no_run")
            else:
                self.battle = None
                self.scene = "overworld"
        elif bid.startswith("sw_"):
            idx = int(bid[3:])
            if idx != b["p_idx"] and idx < len(self.party) and self.party[idx].hp > 0:
                b["p_idx"] = idx
                pm = self.party[idx]
                emid = random.choice(em.moves)["id"]
                edmg, _, _ = em.calc_damage(emid, pm)
                pm.hp = max(0, pm.hp - edmg)
                b["msg"] = f"Go, {self._name(pm.species_id)}! ({self._name(em.species_id)} hit -{edmg})"
                b["menu"] = "main"
        elif bid.startswith("mv_"):
            mid = bid[3:]
            slot = next((s for s in pm.moves if s["id"] == mid), None)
            if not slot or slot["pp"] <= 0:
                return
            slot["pp"] -= 1
            dmg, mult, crit = pm.calc_damage(mid, em)
            em.hp = max(0, em.hp - dmg)
            b["fx"], b["fx_t"] = MOVES[mid]["fx"], 0.65
            b["fx_col"] = TYPE_COLORS[MOVES[mid]["type"]]
            tag = " SUPER EFFECTIVE!" if mult > 1.2 else (" CRITICAL!" if crit else "")
            b["msg"] = f"{self._name(pm.species_id)} used {self._move_name(mid)}! (-{dmg}){tag}"
            if em.hp <= 0:
                xp = em.level * 28 + 24
                lv_up = pm.gain_xp(xp)
                self.coins += em.level * 25
                if b["is_trainer"] and b["e_idx"] + 1 < len(b["enemy_team"]):
                    b["e_idx"] += 1
                    b["msg"] = f"Opponent fainted! Sent out {self._name(b['enemy_team'][b['e_idx']].species_id)}!"
                else:
                    is_champ = b["is_trainer"] and b["trainer_id"] == "rival_champion"
                    if b["is_trainer"]:
                        tr = TRAINERS[b["trainer_id"]]
                        self.defeated.add(b["trainer_id"])
                        self.coins += tr["coins"]
                        if tr["badge"] and self.badges < 2:
                            self.badges += 1
                        self.story_step = max(self.story_step, tr["story"])
                    self._save()
                    self.battle = None
                    if is_champ:
                        self._spawn_confetti()
                        self.scene = "hof"
                    else:
                        self.scene = "overworld"
                        self.toast, self.toast_t = f"Victory! +{xp} XP" + (" · LEVEL UP!" if lv_up else ""), 2.6
                return
            emid = random.choice(em.moves)["id"]
            edmg, _, _ = em.calc_damage(emid, pm)
            pm.hp = max(0, pm.hp - edmg)
            b["menu"] = "main"
            if pm.hp <= 0:
                nxt = next((i for i, m in enumerate(self.party) if m.hp > 0), -1)
                if nxt >= 0:
                    b["p_idx"] = nxt
                else:
                    for m in self.party:
                        m.heal()
                    self.battle = None
                    self.scene = "overworld"
                    self.toast, self.toast_t = self.tr("healed"), 2.4
        elif bid.startswith("it_"):
            item = bid[3:]
            if self.bag.get(item, 0) <= 0:
                return
            if item in ("potion", "superpotion"):
                self.bag[item] -= 1
                amt = 100 if item == "superpotion" else 45
                pm.hp = min(pm.max_hp, pm.hp + amt)
                b["msg"] = f"Healed +{amt} HP!"
                b["menu"] = "main"
            elif not b["is_trainer"]:
                self.bag[item] -= 1
                rate = SPECIES[em.species_id]["catch"] * (1.5 if item == "greatball" else 1.0) * (1.28 - (em.hp / em.max_hp) * 0.72)
                if random.random() < min(0.95, max(0.3, rate)):
                    self.caught.add(em.species_id)
                    if len(self.party) < 6:
                        self.party.append(em)
                    self._save()
                    self.battle = None
                    self.scene = "overworld"
                    self.toast, self.toast_t = f"Gotcha! Caught {self._name(em.species_id)}!", 2.6
                else:
                    b["msg"] = f"Oh no! {self._name(em.species_id)} broke free!"
                    b["menu"] = "main"

    def _draw_btn(self, bid, rect, label, fill, fg=(255, 255, 255)):
        pygame.draw.rect(self.screen, fill, rect, border_radius=14)
        pygame.draw.rect(self.screen, (255, 255, 255), rect, 3, border_radius=14)
        txt = self.font_sm.render(label, True, fg)
        self.screen.blit(txt, txt.get_rect(center=rect.center))
        self.buttons.append((bid, rect))

    def _draw_battle_fx(self, b):
        fx, col = b["fx"], b["fx_col"]
        if fx == "lightning":
            pygame.draw.line(self.screen, (255, 232, 77), (895, 0), (895, 390), 22)
            pygame.draw.line(self.screen, (255, 255, 255), (895, 0), (895, 390), 8)
            pygame.draw.ellipse(self.screen, (255, 232, 77), (795, 340, 200, 90), 6)
        elif fx == "flame":
            for i in range(6):
                t = i / 5.0
                x = int(355 + (895 - 355) * t)
                y = int(430 + (365 - 430) * t + math.sin(self.t * 20 + i) * 18)
                pygame.draw.circle(self.screen, (255, 145, 28) if i % 2 else (255, 240, 140), (x, y), 24 + i * 5)
        elif fx == "water":
            pygame.draw.line(self.screen, (40, 155, 255), (355, 430), (895, 365), 26)
            pygame.draw.line(self.screen, (185, 240, 255), (355, 430), (895, 365), 10)
        elif fx in ("leaf", "wind"):
            for i in range(5):
                x = int(420 + i * 105)
                y = int(420 - i * 14 + math.sin(self.t * 16 + i) * 28)
                pygame.draw.ellipse(self.screen, col if fx == "leaf" else (255, 255, 255), (x - 18, y - 9, 36, 18))
        elif fx in ("ghost", "orb"):
            pygame.draw.circle(self.screen, col, (820, 375), 48)
            pygame.draw.circle(self.screen, (255, 255, 255), (820, 375), 22)
        else:
            pygame.draw.line(self.screen, (255, 255, 255), (820, 290), (960, 420), 10)
            pygame.draw.circle(self.screen, col, (895, 365), 52, 5)

    def run(self):
        while True:
            dt = min(0.05, self.clock.tick(60) / 1000.0)
            self.t += dt
            if self.toast_t > 0:
                self.toast_t = max(0, self.toast_t - dt)
            for pt in self.petals:
                pt[0] -= pt[2] * dt
                pt[1] += pt[2] * 0.55 * dt
                if pt[0] < -10: pt[0] = LW + 10
                if pt[1] > LH + 10: pt[1], pt[0] = -10, random.uniform(0, LW)
            for cf in self.confetti:
                cf[1] += cf[2] * dt
                cf[0] += math.sin(self.t * 4 + cf[2]) * 30 * dt
                if cf[1] > LH + 20: cf[1] = -20

            for ev in pygame.event.get():
                if ev.type == pygame.QUIT:
                    pygame.quit(); sys.exit(0)
                elif ev.type == pygame.KEYDOWN:
                    if ev.key == pygame.K_ESCAPE:
                        self.overlay = None
                    elif ev.key in (pygame.K_e, pygame.K_SPACE, pygame.K_RETURN) and self.scene == "overworld" and not self.overlay:
                        self._interact()
                    elif ev.key == pygame.K_l:
                        self.lang = "hi" if self.lang == "en" else "en"
                    elif ev.key == pygame.K_F5:
                        self._save()
                elif ev.type == pygame.MOUSEBUTTONDOWN and ev.button == 1:
                    pos = ev.pos
                    if self.dialog:
                        self._interact(); continue
                    for bid, rect in reversed(self.buttons):
                        if rect.collidepoint(pos):
                            if bid == "start": self.scene = "overworld"
                            elif bid == "continue": self._load()
                            elif bid == "quick": self._start_battle(True, "rival_champion", bg_key="bg_battle_stadium")
                            elif bid == "lang": self.lang = "hi" if self.lang == "en" else "en"
                            elif bid == "save": self._save()
                            elif bid == "open_menu": self.overlay = "menu"
                            elif bid == "close_ov": self.overlay = None
                            elif bid == "hof_keep": self.scene = "overworld"
                            elif bid == "hof_rematch": self._start_battle(True, "rival_champion", bg_key="bg_battle_stadium")
                            elif bid.startswith("buy_"): self._buy_item(bid[4:])
                            else: self._handle_battle_btn(bid)
                            break

            if self.scene == "overworld" and not self.dialog and not self.overlay:
                keys = pygame.key.get_pressed()
                vx = (keys[pygame.K_d] or keys[pygame.K_RIGHT]) - (keys[pygame.K_a] or keys[pygame.K_LEFT])
                vy = (keys[pygame.K_s] or keys[pygame.K_DOWN]) - (keys[pygame.K_w] or keys[pygame.K_UP])
                walking = (vx != 0 or vy != 0)
                if walking:
                    ln = math.hypot(vx, vy)
                    vx, vy = vx / ln, vy / ln
                    self.pdir = (DIR_LEFT if vx < 0 else DIR_RIGHT) if abs(vx) > abs(vy) else (DIR_UP if vy < 0 else DIR_DOWN)
                    m = MAPS[self.map_id]
                    nx, ny = self.px + vx * 235 * dt, self.py + vy * 235 * dt
                    minx, maxx, miny, maxy = m["bounds"]
                    if minx <= nx <= maxx and not any(ox <= nx <= ox + ow and oy <= self.py <= oy + oh for ox, oy, ow, oh in m["obstacles"]):
                        self.px = nx
                    if miny <= ny <= maxy and not any(ox <= self.px <= ox + ow and oy <= ny <= oy + oh for ox, oy, ow, oh in m["obstacles"]):
                        self.py = ny
                    self.pwalk_p += dt * 11
                    self.trail.insert(0, (self.px, self.py, self.pdir))
                    self.trail = self.trail[:24]
                    tx, ty, td = self.trail[min(10, len(self.trail) - 1)]
                    self.fx += (tx - self.fx) * min(1.0, dt * 8.5)
                    self.fy += (ty - self.fy) * min(1.0, dt * 8.5)
                    self.fdir = td; self.fwalk_p += dt * 12

                    for po in m["portals"]:
                        if math.hypot(self.px - po["x"], self.py - po["y"]) < po["r"] * 0.72 and self.story_step >= po["min_story"]:
                            self.map_id, self.px, self.py = po["target"], po["tx"], po["ty"]
                            self.fx, self.fy = self.px - 40, self.py + 6
                            self.trail.clear(); break
                    self.grass_cd = max(0.0, self.grass_cd - dt)
                    if self.grass_cd <= 0:
                        for gx, gy, gw, gh, pool, lo, hi_lv in m["grass"]:
                            if gx <= self.px <= gx + gw and gy <= self.py <= gy + gh and random.random() < dt * 0.65:
                                self.grass_cd = 2.6
                                self._start_battle(False, wild_sp=random.choice(pool), wild_lv=random.randint(lo, hi_lv), bg_key=m["battle_bg"])
                                break
                self._walking_flag = walking
            else:
                self._walking_flag = False

            self._render()
            pygame.display.flip()

    def _render(self):
        self.buttons = []
        if self.scene == "title":
            self.screen.blit(self.images["bg_title"], (0, 0))
            title = self.font_lg.render(self.tr("title"), True, (255, 217, 26))
            self.screen.blit(title, (76, 195))
            self._draw_btn("start", pygame.Rect(76, 330, 260, 62), self.tr("start"), (245, 175, 10), (30, 20, 0))
            if self.has_save:
                self._draw_btn("continue", pygame.Rect(356, 330, 200, 62), self.tr("continue"), (35, 129, 242))
            self._draw_btn("quick", pygame.Rect(76, 412, 260, 56), self.tr("quick"), (34, 181, 96))
            pika = self.images.get("pikachu_front")
            if pika:
                self.screen.blit(pika, (820, 200 + math.sin(self.t * 2.8) * 10))
        elif self.scene == "overworld":
            m = MAPS[self.map_id]
            self.screen.blit(self.images[m["bg"]], (0, 0))
            for po in m["portals"]:
                lbl = self.font_sm.render(po[self.lang], True, (255, 255, 255))
                bg_r = lbl.get_rect(center=(po["x"], po["y"] - 44)).inflate(20, 10)
                pygame.draw.rect(self.screen, (30, 102, 214), bg_r, border_radius=12)
                self.screen.blit(lbl, lbl.get_rect(center=bg_r.center))
            entities = [(npc["y"], lambda n=npc: draw_anime_character(self.screen, self.shadow, n["role"], n["x"], n["y"], n["dir"], 0, False, self.t)) for npc in m["npcs"]]
            pika = self.images.get("pikachu_front")
            if pika:
                ps = pygame.transform.smoothscale(pika, (56, int(56 * pika.get_height() / pika.get_width())))
                if self.fdir == DIR_RIGHT:
                    ps = pygame.transform.flip(ps, True, False)
                entities.append((self.fy, lambda s=ps: (self.screen.blit(self.shadow, (int(self.fx) - 26, int(self.fy) - 8)), self.screen.blit(s, (self.fx - s.get_width() // 2, self.fy - s.get_height())))))
            entities.append((self.py, lambda: draw_anime_character(self.screen, self.shadow, "hero", self.px, self.py, self.pdir, self.pwalk_p, self._walking_flag, self.t)))
            for _, fn in sorted(entities, key=lambda it: it[0]):
                fn()
            pygame.draw.rect(self.screen, (255, 255, 255), (18, 16, 660, 48), border_radius=20)
            hud = self.font_sm.render(f"{m[self.lang]}  |  {self.coins}₹  |  ★{self.badges}/2  |  {quest_text(self.story_step, self.lang)}", True, (28, 35, 51))
            self.screen.blit(hud, (34, 29))
            self._draw_btn("save", pygame.Rect(870, 18, 92, 40), self.tr("save"), (34, 181, 96))
            self._draw_btn("open_menu", pygame.Rect(974, 18, 144, 40), self.tr("menu"), (30, 102, 214))
            if self.overlay == "menu":
                pygame.draw.rect(self.screen, (255, 255, 255), (180, 90, 920, 540), border_radius=24)
                pygame.draw.rect(self.screen, (255, 210, 30), (180, 90, 920, 540), 4, border_radius=24)
                self.screen.blit(self.font_md.render(f"{self.tr('menu')} ({len(self.party)}/6)", True, (28, 35, 51)), (215, 118))
                self._draw_btn("close_ov", pygame.Rect(945, 110, 120, 40), self.tr("close"), (238, 54, 62))
                for i, mon in enumerate(self.party[:6]):
                    rx, ry = 215 + (i % 2) * 430, 178 + (i // 2) * 102
                    pygame.draw.rect(self.screen, (241, 245, 249), (rx, ry, 410, 86), border_radius=14)
                    self.screen.blit(self.font_sm.render(f"{self._name(mon.species_id)} Lv.{mon.level}  ·  HP {mon.hp}/{mon.max_hp}", True, (28, 35, 51)), (rx + 18, ry + 30))
                self.screen.blit(self.font_sm.render(f"{self.tr('pokeball')}: {self.bag['pokeball']}   {self.tr('greatball')}: {self.bag['greatball']}   {self.tr('potion')}: {self.bag['potion']}   {self.tr('superpotion')}: {self.bag['superpotion']}", True, (30, 58, 138)), (215, 515))
            elif self.overlay == "mart":
                pygame.draw.rect(self.screen, (255, 255, 255), (240, 110, 800, 500), border_radius=24)
                pygame.draw.rect(self.screen, (28, 135, 204), (240, 110, 800, 500), 4, border_radius=24)
                self.screen.blit(self.font_md.render(f"{self.tr('mart')}  ·  {self.coins}₹", True, (28, 35, 51)), (280, 138))
                self._draw_btn("close_ov", pygame.Rect(890, 130, 120, 40), self.tr("close"), (238, 54, 62))
                for i, (k, price) in enumerate([("pokeball", 200), ("greatball", 450), ("potion", 250), ("superpotion", 500)]):
                    ry = 200 + i * 90
                    pygame.draw.rect(self.screen, (241, 245, 249), (280, ry, 720, 72), border_radius=14)
                    self.screen.blit(self.font_sm.render(f"{self.tr(k)} (×{self.bag[k]})", True, (28, 35, 51)), (305, ry + 24))
                    self._draw_btn("buy_" + k, pygame.Rect(810, ry + 14, 170, 44), f"{self.tr('buy')} {price}₹", (34, 181, 96))
            elif self.dialog:
                pygame.draw.rect(self.screen, (255, 255, 255), (80, 520, 1120, 168), border_radius=22)
                pygame.draw.rect(self.screen, (255, 210, 30), (80, 520, 1120, 168), 4, border_radius=22)
                self.screen.blit(self.font_md.render(self.dialog_speaker, True, (30, 102, 214)), (110, 538))
                self.screen.blit(self.font_md.render(self.dialog[0], True, (28, 35, 51)), (110, 588))
        elif self.scene == "battle" and self.battle:
            b = self.battle
            self.screen.blit(self.images[b["bg"]], (0, 0))
            pm, em = self.party[b["p_idx"]], b["enemy_team"][b["e_idx"]]
            espr = self.images[SPECIES[em.species_id]["sprite"]]
            pspr = self.images["pikachu_back" if pm.species_id == "pikachu" else SPECIES[pm.species_id]["sprite"]]
            if pm.species_id != "pikachu":
                pspr = pygame.transform.flip(pspr, True, False)
            ew = int(255 * SPECIES[em.species_id]["scale"])
            pw = int(285 * SPECIES[pm.species_id]["scale"])
            es = pygame.transform.smoothscale(espr, (ew, int(ew * espr.get_height() / espr.get_width())))
            ps = pygame.transform.smoothscale(pspr, (pw, int(pw * pspr.get_height() / pspr.get_width())))
            self.screen.blit(es, (895 - es.get_width() // 2, 446 - es.get_height() + int(math.sin(self.t * 2.5) * 6)))
            self.screen.blit(ps, (355 - ps.get_width() // 2, 522 - ps.get_height() + int(math.sin(self.t * 2.2) * 5)))
            if b["fx_t"] > 0:
                b["fx_t"] -= 0.016
                self._draw_battle_fx(b)
            for mon, rect in ((em, (40, 34, 385, 96)), (pm, (855, 422, 385, 98))):
                pygame.draw.rect(self.screen, (255, 255, 255), rect, border_radius=16)
                self.screen.blit(self.font_sm.render(f"{self._name(mon.species_id)}  Lv.{mon.level}", True, (22, 31, 51)), (rect[0] + 16, rect[1] + 12))
                pct = max(0.0, mon.hp / mon.max_hp)
                pygame.draw.rect(self.screen, (220, 227, 238), (rect[0] + 16, rect[1] + 46, rect[2] - 32, 14), border_radius=7)
                col = (25, 184, 91) if pct > 0.5 else ((245, 163, 0) if pct > 0.2 else (220, 38, 38))
                pygame.draw.rect(self.screen, col, (rect[0] + 16, rect[1] + 46, int((rect[2] - 32) * pct), 14), border_radius=7)
                self.screen.blit(self.font_sm.render(f"HP {mon.hp}/{mon.max_hp}", True, (61, 74, 97)), (rect[0] + 16, rect[1] + 66))
            pygame.draw.rect(self.screen, (18, 28, 52), (26, 540, 1228, 160), border_radius=22)
            pygame.draw.rect(self.screen, (255, 255, 255), (42, 556, 586, 128), border_radius=16)
            self.screen.blit(self.font_sm.render(b["msg"][:54], True, (26, 36, 56)), (62, 608))
            if b["menu"] == "main":
                self._draw_btn("fight", pygame.Rect(648, 556, 290, 58), self.tr("fight"), (238, 54, 62))
                self._draw_btn("bag", pygame.Rect(950, 556, 290, 58), self.tr("bag"), (245, 158, 11))
                self._draw_btn("party", pygame.Rect(648, 626, 290, 58), self.tr("pokemon"), (34, 181, 96))
                self._draw_btn("run", pygame.Rect(950, 626, 290, 58), self.tr("run"), (35, 129, 242))
            elif b["menu"] == "fight":
                for i, slot in enumerate(pm.moves[:4]):
                    mv = MOVES[slot["id"]]
                    self._draw_btn("mv_" + slot["id"], pygame.Rect(648 + (i % 2) * 302, 556 + (i // 2) * 52, 290, 44), f"{self._move_name(slot['id'])} ({slot['pp']})", TYPE_COLORS[mv["type"]])
                self._draw_btn("back", pygame.Rect(648, 662, 592, 28), self.tr("back"), (80, 96, 128))
            elif b["menu"] == "bag":
                for i, k in enumerate(("pokeball", "greatball", "potion", "superpotion")):
                    self._draw_btn("it_" + k, pygame.Rect(648 + (i % 2) * 302, 556 + (i // 2) * 52, 290, 44), f"{self.tr(k)} ×{self.bag[k]}", (255, 255, 255), (28, 35, 51))
                self._draw_btn("back", pygame.Rect(648, 662, 592, 28), self.tr("back"), (80, 96, 128))
            elif b["menu"] == "party":
                cnt = min(6, len(self.party))
                cols = 3 if cnt > 4 else 2
                bw = 190 if cnt > 4 else 290
                for i, mon in enumerate(self.party[:cnt]):
                    col_bg = (199, 249, 204) if i == b["p_idx"] else (255, 255, 255)
                    self._draw_btn(f"sw_{i}", pygame.Rect(648 + (i % cols) * (bw + 12), 556 + (i // cols) * 52, bw, 44),
                                   f"{self._name(mon.species_id)} ({mon.hp})", col_bg, (28, 35, 51))
                self._draw_btn("back", pygame.Rect(648, 662, 592, 28), self.tr("back"), (80, 96, 128))
        elif self.scene == "hof":
            self.screen.blit(self.images["bg_battle_stadium"], (0, 0))
            pygame.draw.rect(self.screen, (255, 255, 255), (180, 74, 920, 560), border_radius=28)
            pygame.draw.rect(self.screen, (255, 210, 30), (180, 74, 920, 560), 5, border_radius=28)
            t_hof = self.font_lg.render(self.tr("hof"), True, (26, 40, 89))
            self.screen.blit(t_hof, t_hof.get_rect(center=(640, 170)))
            stats = self.font_md.render(f"Caught: {len(self.caught)}/8   ·   Badges: {self.badges}/2   ·   {self.coins}₹", True, (71, 85, 105))
            self.screen.blit(stats, stats.get_rect(center=(640, 232)))
            for i, mon in enumerate(self.party[:6]):
                cx = 640 - (len(self.party[:6]) - 1) * 125 // 2 + i * 125
                spr = self.images.get(SPECIES[mon.species_id]["sprite"])
                if spr:
                    sm = pygame.transform.smoothscale(spr, (100, int(100 * spr.get_height() / spr.get_width())))
                    self.screen.blit(sm, (cx - sm.get_width() // 2, 420 - sm.get_height()))
                nm = self.font_sm.render(f"{self._name(mon.species_id)} Lv.{mon.level}", True, (28, 35, 51))
                self.screen.blit(nm, nm.get_rect(center=(cx, 452)))
            self._draw_btn("hof_keep", pygame.Rect(355, 520, 260, 62), self.tr("keep"), (245, 175, 10), (30, 20, 0))
            self._draw_btn("hof_rematch", pygame.Rect(665, 520, 260, 62), self.tr("rematch"), (35, 129, 242))
            for cf in self.confetti:
                pygame.draw.rect(self.screen, cf[3], (int(cf[0]), int(cf[1]), 10, 14))

        self._draw_btn("lang", pygame.Rect(1130, 18, 126, 40), "EN/हिं", (245, 248, 255), (28, 35, 51))
        for pt in self.petals:
            pygame.draw.ellipse(self.screen, (255, 232, 138), (pt[0], pt[1], 8, 4))
        if self.toast_t > 0:
            pygame.draw.rect(self.screen, (255, 255, 255), (340, 646, 600, 48), border_radius=18)
            tx = self.font_sm.render(self.toast, True, (28, 35, 51))
            self.screen.blit(tx, tx.get_rect(center=(640, 670)))


if __name__ == "__main__":
    AnimeGameApp().run()
