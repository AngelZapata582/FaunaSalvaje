"""Genera las texturas de Fauna Salvaje (pixel art) a partir del layout UV de cada modelo.

Cada caja se pinta con su "red" de Minecraft: para una caja de tamaño (w, h, d) con texOffs (u, v):
  arriba   (u+d,     v)     w x d        abajo   (u+d+w,   v)     w x d
  derecha  (u,       v+d)   d x h        frente  (u+d,     v+d)   w x h
  izquierda(u+d+w,   v+d)   d x h        detrás  (u+2d+w,  v+d)   w x h
Los (u, v, w, h, d) de este archivo DEBEN coincidir con los texOffs/addBox de client/model/*Model.java.

Ejecutar (desde la raíz del repo; en este PC, con el Python que ya tiene uv):
  uv run --no-project --python 3.14 --with pillow python tools/generate_textures.py
Es determinista (semillas fijas): volver a ejecutarlo pisa todas las PNG con el mismo resultado.
"""
from __future__ import annotations

import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/faunasalvaje/textures"
ENTITY = ASSETS / "entity"
ITEM = ASSETS / "item"

Color = tuple[int, int, int, int]


def hexc(s: str) -> Color:
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


def shade(c: Color, f: float) -> Color:
    return (*(max(0, min(255, round(v * f))) for v in c[:3]), c[3])


def mix(a: Color, b: Color, t: float) -> Color:
    return (*(round(a[i] + (b[i] - a[i]) * t) for i in range(3)), 255)


class Face:
    def __init__(self, tex: "Tex", x: int, y: int, w: int, h: int):
        self.tex, self.x, self.y, self.w, self.h = tex, x, y, w, h

    def px(self, x: int, y: int, c: Color) -> None:
        """Pixel relativo a la cara (se recorta si se sale)."""
        if 0 <= x < self.w and 0 <= y < self.h:
            self.tex.img.putpixel((self.x + x, self.y + y), c)

    def fill(self, c: Color, noise: float = 0.06) -> None:
        self.tex.rect(self.x, self.y, self.w, self.h, c, noise)

    def rows(self, y0: int, y1: int, c: Color, noise: float = 0.05) -> None:
        """Rellena las filas [y0, y1) de la cara (negativas = contando desde abajo)."""
        y0 = y0 if y0 >= 0 else self.h + y0
        y1 = y1 if y1 > 0 else self.h + y1
        self.tex.rect(self.x, self.y + y0, self.w, max(0, y1 - y0), c, noise)


class Box:
    def __init__(self, tex: "Tex", u: int, v: int, w: int, h: int, d: int):
        self.top = Face(tex, u + d, v, w, d)
        self.bottom = Face(tex, u + d + w, v, w, d)
        self.right = Face(tex, u, v + d, d, h)
        self.front = Face(tex, u + d, v + d, w, h)
        self.left = Face(tex, u + d + w, v + d, d, h)
        self.back = Face(tex, u + 2 * d + w, v + d, w, h)

    @property
    def sides(self) -> list[Face]:
        return [self.right, self.front, self.left, self.back]

    @property
    def all(self) -> list[Face]:
        return [self.top, self.bottom, *self.sides]


class Tex:
    def __init__(self, w: int, h: int, seed: int):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def rect(self, x: int, y: int, w: int, h: int, c: Color, noise: float = 0.06) -> None:
        """Rellena con 3 tonos del color (sombreado simple de pixel art)."""
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                r = self.rng.random()
                f = 1.0 - noise if r < 0.22 else 1.0 + noise if r > 0.86 else 1.0
                self.img.putpixel((xx, yy), shade(c, f))

    def box(self, u, v, w, h, d, side: Color, top: Color | None = None, bottom: Color | None = None,
            noise: float = 0.06) -> Box:
        b = Box(self, u, v, w, h, d)
        for f in b.sides:
            f.fill(side, noise)
        b.top.fill(top or shade(side, 1.08), noise)
        b.bottom.fill(bottom or shade(side, 0.82), noise)
        return b

    def save(self, path: Path) -> None:
        path.parent.mkdir(parents=True, exist_ok=True)
        self.img.save(path)
        print("  ", path.relative_to(ROOT))


def eyes(face: Face, row: int, cols: tuple[int, ...], sleeping: bool, eye: Color, lid: Color) -> None:
    """Ojos abiertos, o cerrados (párpado del color de la piel oscurecido) en la textura de dormir."""
    for c in cols:
        face.px(c, row, lid if sleeping else eye)


# --------------------------------------------------------------------------------------------------
# Venado (DeerModel, 64x64)
# --------------------------------------------------------------------------------------------------
DEER_BROWN = hexc("#A8734A")
DEER_BELLY = hexc("#E8D3B5")
HOOF = hexc("#3A2A1E")
ANTLER = hexc("#D9C9A3")
BLACK = hexc("#1B1410")


def deer(variant: str, sleeping: bool) -> Tex:
    seed = {"female": 11, "male": 12, "fawn": 13}[variant]
    t = Tex(64, 64, seed)
    brown = {"female": DEER_BROWN, "male": shade(DEER_BROWN, 0.88), "fawn": mix(DEER_BROWN, hexc("#C0703A"), 0.35)}[variant]
    dark = shade(brown, 0.8)

    body = t.box(0, 0, 7, 7, 14, brown, top=shade(brown, 0.92), bottom=DEER_BELLY)
    for f in (body.right, body.left):
        f.rows(-2, 0, DEER_BELLY, 0.03)
        f.rows(-3, -2, mix(brown, DEER_BELLY, 0.5), 0.03)
    body.front.fill(mix(brown, DEER_BELLY, 0.35))
    # Grupa blanca alrededor de la cola.
    body.back.fill(brown)
    for y in range(1, 6):
        for x in range(1, 6):
            body.back.px(x, y, shade(DEER_BELLY, 1.05))
    # Raya oscura en el lomo.
    for z in range(14):
        body.top.px(3, z, dark)
    if variant == "fawn":
        rng = random.Random(99)
        for f in (body.top, body.right, body.left):
            for _ in range(14 if f is body.top else 9):
                x, y = rng.randrange(f.w), rng.randrange(max(1, f.h - 2) if f is not body.top else f.h)
                f.px(x, y, hexc("#F6EEDF"))

    neck = t.box(44, 0, 3, 8, 4, brown)
    neck.front.fill(mix(brown, DEER_BELLY, 0.6))
    if variant == "male":
        neck.top.fill(shade(brown, 0.75))
        neck.back.fill(shade(brown, 0.8))

    head = t.box(10, 22, 5, 5, 6, brown)
    eyes(head.front, 1, (0, 4), sleeping, BLACK, dark)
    for f in (head.right, head.left):
        eyes(f, 1, (1,), sleeping, BLACK, dark)
    muzzle = t.box(34, 22, 3, 3, 3, mix(brown, DEER_BELLY, 0.45), top=brown)
    muzzle.front.rows(0, 1, BLACK, 0.0)
    muzzle.bottom.fill(DEER_BELLY)

    ear = t.box(48, 22, 1, 2, 1, brown)
    ear.front.fill(hexc("#D9A58A"), 0.02)

    leg = t.box(0, 22, 2, 11, 2, brown, bottom=HOOF)
    for f in leg.sides:
        f.rows(-1, 0, HOOF, 0.02)
        f.rows(-4, -1, shade(brown, 0.85))
    leg.back.rows(0, 4, mix(brown, DEER_BELLY, 0.5))

    tail = t.box(54, 22, 2, 3, 1, brown)
    tail.back.fill(hexc("#F6EEDF"), 0.02)
    tail.bottom.fill(hexc("#F6EEDF"), 0.02)

    for (u, v, w, h, d) in ((0, 40, 1, 4, 1), (6, 40, 2, 1, 1), (14, 40, 1, 2, 1)):
        a = t.box(u, v, w, h, d, ANTLER, noise=0.08)
        a.top.fill(shade(ANTLER, 1.1), 0.02)
    return t


# --------------------------------------------------------------------------------------------------
# Oso pardo (BrownBearModel, 128x64)
# --------------------------------------------------------------------------------------------------
BEAR_BROWN = hexc("#5C3A21")


def brown_bear(sleeping: bool) -> Tex:
    t = Tex(128, 64, 21)
    fur = BEAR_BROWN
    dark = shade(fur, 0.75)
    light = shade(fur, 1.22)
    body = t.box(0, 0, 12, 11, 20, fur, top=shade(fur, 1.1), bottom=dark, noise=0.09)
    for f in (body.right, body.left):
        f.rows(-3, 0, shade(fur, 0.88), 0.08)
    hump = t.box(64, 0, 10, 3, 8, light, top=shade(light, 1.06), noise=0.09)

    head = t.box(64, 12, 9, 8, 7, fur, top=shade(fur, 1.08), noise=0.08)
    eyes(head.front, 3, (2, 6), sleeping, hexc("#0E0906"), dark)
    snout = t.box(98, 12, 5, 4, 3, hexc("#8A6040"), top=hexc("#7A5236"), noise=0.05)
    for x in range(1, 4):
        snout.front.px(x, 0, hexc("#140D09"))
    snout.front.px(2, 1, hexc("#140D09"))
    snout.front.rows(3, 4, hexc("#6B4730"), 0.02)
    ear = t.box(116, 12, 2, 2, 1, dark)
    ear.front.fill(hexc("#3E2716"), 0.02)

    leg = t.box(0, 32, 5, 9, 5, shade(fur, 0.92), bottom=hexc("#2E1C10"), noise=0.08)
    for f in leg.sides:
        f.rows(-2, 0, hexc("#3B2414"), 0.05)
    for x in (0, 2, 4):
        leg.front.px(x, leg.front.h - 1, hexc("#CFC2A8"))  # garras
    t.box(22, 32, 3, 3, 2, dark)
    return t


# --------------------------------------------------------------------------------------------------
# Ratón de campo (FieldMouseModel, 32x32)
# --------------------------------------------------------------------------------------------------
MOUSE = hexc("#8B7765")
MOUSE_BELLY = hexc("#C9B8A5")
PINK = hexc("#D9A0A0")


def field_mouse(sleeping: bool) -> Tex:
    t = Tex(32, 32, 31)
    body = t.box(0, 0, 4, 3, 7, MOUSE, top=shade(MOUSE, 0.92), bottom=MOUSE_BELLY)
    for f in (body.right, body.left):
        f.rows(-1, 0, MOUSE_BELLY, 0.03)
    head = t.box(0, 10, 3, 3, 3, MOUSE)
    eyes(head.front, 1, (0, 2), sleeping, hexc("#120C0A"), shade(MOUSE, 0.7))
    head.front.rows(2, 3, MOUSE_BELLY, 0.02)
    ear = t.box(12, 10, 2, 2, 1, shade(MOUSE, 0.95))
    ear.front.fill(PINK, 0.03)
    t.box(18, 10, 1, 1, 1, hexc("#C77F86"), noise=0.0)
    t.box(0, 16, 1, 1, 6, hexc("#B48E80"), noise=0.05)
    t.box(14, 16, 1, 1, 1, PINK, noise=0.0)
    return t


# --------------------------------------------------------------------------------------------------
# Ítems 16x16 (cuadrículas de caracteres; '.' = transparente)
# --------------------------------------------------------------------------------------------------
def grid_item(rows: list[str], palette: dict[str, str], seed: int, noise: float = 0.05) -> Tex:
    t = Tex(16, 16, seed)
    pal = {k: hexc(v) for k, v in palette.items()}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                t.rect(x, y, 1, 1, pal[ch], noise)
    return t


MEAT = [
    "................",
    "................",
    "........ooo.....",
    "......ooMMMo....",
    ".....oMMMMMMo...",
    "....oMMMHMMMMo..",
    "...oMMMHHMMMMo..",
    "...oMMMMMMMFMo..",
    "..oMMMMMMMMFFo..",
    "..oMMMMMMMMFo...",
    "..oMMHMMMMMFo...",
    "...oMMMMMMFo....",
    "...oFFMMMFFo....",
    "....ooFFFoo.....",
    "......ooo.......",
    "................",
]

PELT = [
    "................",
    "..oo........oo..",
    ".oBBo......oBBo.",
    "..oBBooooooBBo..",
    "...oBBBBBBBBo...",
    "...oBBLLLLBBo...",
    "...oBLLBBLLBo...",
    "...oBLBBBBLBo...",
    "...oBLBBBBLBo...",
    "...oBLLBBLLBo...",
    "...oBBLLLLBBo...",
    "..oBBBBBBBBBBo..",
    ".oBBo.oooo.oBBo.",
    "..oo........oo..",
    "................",
    "................",
]

ANTLER_ITEM = [
    "................",
    "...a.......a....",
    "...a..a....a....",
    "...aa.a....a.a..",
    "....aaa....aa...",
    "..a..a....aa....",
    "..aa.a...aa.....",
    "...aaa..aa......",
    ".....aaaa.......",
    "......aa........",
    ".....aa.........",
    "....aa..........",
    "...bb...........",
    "..bb............",
    "................",
    "................",
]

FEATHER = [
    "................",
    "...........ww...",
    "..........wwww..",
    ".........wwwcw..",
    "........wwwcww..",
    ".......wwwcwww..",
    "......wwwcwww...",
    ".....wwwcwww....",
    "....wwwcwww.....",
    "....wwcwww......",
    "...wwcwww.......",
    "...wcww.........",
    "..qcw...........",
    "..q.............",
    ".q..............",
    "................",
]

EGG = [
    "................",
    "......oooo......",
    ".....oBBBBo.....",
    "....oBBBBBBo....",
    "....oBSBBBBo....",
    "...oBBBBBSBBo...",
    "...oBBBBBBBBo...",
    "...oBSBBBBBBo...",
    "..oBBBBBBSBBBo..",
    "..oBBBBBBBBBBo..",
    "..oBBSBBBBBBBo..",
    "..oBBBBBBBSBBo..",
    "...oBBBBBBBBo...",
    "....oBBBBBBo....",
    ".....oooooo.....",
    "................",
]


def items() -> None:
    raw = {"o": "#5A1A14", "M": "#C8423A", "H": "#E07A6E", "F": "#EFD9C8"}
    cooked = {"o": "#3A2012", "M": "#8A5230", "H": "#A86C40", "F": "#C79A63"}
    raw_bear = {"o": "#431210", "M": "#9A2C28", "H": "#B8524A", "F": "#E2CDBB"}
    cooked_bear = {"o": "#2C170C", "M": "#6E3E22", "H": "#8A5532", "F": "#B08458"}
    grid_item(MEAT, raw, 1).save(ITEM / "raw_venison.png")
    grid_item(MEAT, cooked, 2).save(ITEM / "cooked_venison.png")
    grid_item(MEAT, raw_bear, 3).save(ITEM / "raw_bear_meat.png")
    grid_item(MEAT, cooked_bear, 4).save(ITEM / "cooked_bear_meat.png")
    grid_item(PELT, {"o": "#2E1C10", "B": "#5C3A21", "L": "#7A5232"}, 5, 0.08).save(ITEM / "bear_pelt.png")
    grid_item(ANTLER_ITEM, {"a": "#D9C9A3", "b": "#8A6A45"}, 6).save(ITEM / "antler.png")
    grid_item(FEATHER, {"w": "#E8E2D0", "c": "#B8893F", "q": "#6B4E2E"}, 7, 0.04).save(ITEM / "griffin_feather.png")
    eggs = {
        "deer": ("#A8734A", "#E8D3B5"),
        "brown_bear": ("#5C3A21", "#2E1C10"),
        "field_mouse": ("#8B7765", "#D9A0A0"),
    }
    for i, (name, (base, spots)) in enumerate(eggs.items()):
        pal = {"o": "#" + "".join(f"{v:02x}" for v in shade(hexc(base), 0.55)[:3]), "B": base, "S": spots}
        grid_item(EGG, pal, 20 + i, 0.05).save(ITEM / f"{name}_spawn_egg.png")


# ==================================================================================================
# Fase 2
# ==================================================================================================
BLOCK = ASSETS / "block"
CLEAR: Color = (0, 0, 0, 0)


def spots(face: Face, color: Color, count: int, rng: random.Random) -> None:
    for _ in range(count):
        face.px(rng.randrange(face.w), rng.randrange(face.h), color)


# ---- Jabalí (BoarModel, 64x64) ----
BOAR = hexc("#4A3728")
BOAR_HAIR = hexc("#2E2118")


def boar(piglet: bool, sleeping: bool) -> Tex:
    t = Tex(64, 64, 41 if not piglet else 42)
    fur = mix(BOAR, hexc("#8A6A48"), 0.45) if piglet else BOAR
    body = t.box(0, 0, 8, 8, 14, fur, top=BOAR_HAIR, bottom=shade(fur, 0.8), noise=0.1)
    if piglet:
        # Rayas claras de jabato a lo largo del cuerpo.
        for f in (body.right, body.left):
            for y in (1, 3, 5):
                f.rows(y, y + 1, hexc("#C8A878"), 0.04)
        for x in (1, 3, 4, 6):
            for z in range(14):
                body.top.px(x, z, hexc("#C8A878"))
    t.box(0, 48, 2, 2, 11, BOAR_HAIR, noise=0.12)
    head = t.box(0, 22, 7, 7, 6, fur, top=shade(fur, 0.85), noise=0.1)
    eyes(head.front, 2, (1, 5), sleeping, hexc("#0E0906"), shade(fur, 0.7))
    snout = t.box(28, 22, 4, 3, 3, hexc("#6B4E3C"), noise=0.05)
    snout.front.fill(hexc("#8A6A5A"), 0.03)
    snout.front.px(1, 1, hexc("#2A1A14"))
    snout.front.px(2, 1, hexc("#2A1A14"))
    t.box(44, 22, 1, 2, 1, hexc("#EDE4CF"), noise=0.03)
    t.box(50, 22, 2, 2, 1, shade(fur, 0.8))
    leg = t.box(0, 36, 3, 7, 3, shade(fur, 0.9), bottom=hexc("#1E1612"), noise=0.08)
    for f in leg.sides:
        f.rows(-1, 0, hexc("#1E1612"), 0.02)
    t.box(14, 36, 1, 4, 1, BOAR_HAIR)
    return t


# ---- Búho (OwlModel, 64x32) ----
OWL = hexc("#7A5C3E")
OWL_CHEST = hexc("#C9B08A")
AMBER = hexc("#E5A019")


def owl(sleeping: bool) -> Tex:
    t = Tex(64, 32, 51)
    rng = random.Random(52)
    body = t.box(0, 0, 6, 8, 5, OWL, noise=0.08)
    body.front.fill(OWL_CHEST, 0.05)
    for _ in range(14):
        body.front.px(rng.randrange(6), rng.randrange(8), shade(OWL, 0.9))
    head = t.box(22, 0, 7, 5, 6, OWL, noise=0.08)
    face = head.front
    # Disco facial claro con dos ojos grandes ámbar.
    face.fill(mix(OWL_CHEST, OWL, 0.25), 0.04)
    for (x, y) in ((1, 1), (2, 1), (1, 2), (2, 2), (4, 1), (5, 1), (4, 2), (5, 2)):
        face.px(x, y, shade(OWL, 0.75) if sleeping else AMBER)
    if not sleeping:
        face.px(2, 2, hexc("#111111"))
        face.px(4, 2, hexc("#111111"))
    else:
        for x in (1, 2, 4, 5):
            face.px(x, 2, shade(OWL, 0.6))
    t.box(48, 0, 2, 2, 1, shade(OWL, 0.85))
    t.box(48, 4, 1, 2, 1, hexc("#3A3A3A"), noise=0.0)
    wing = t.box(0, 13, 1, 7, 4, shade(OWL, 0.92), noise=0.1)
    for f in (wing.right, wing.left):
        for y in (2, 4, 6):
            f.rows(y, y + 1, shade(OWL, 0.75), 0.05)
    t.box(12, 13, 4, 1, 3, shade(OWL, 0.85))
    t.box(12, 18, 1, 2, 1, hexc("#C9A040"), noise=0.0)
    return t


# ---- Caimán (CaimanModel, 64x64) ----
CAIMAN = hexc("#4F5B2E")
CAIMAN_BELLY = hexc("#B8B07A")
TOOTH = hexc("#EEE8D5")


def caiman(sleeping: bool) -> Tex:
    t = Tex(64, 64, 61)
    rng = random.Random(62)
    body = t.box(0, 0, 8, 4, 16, CAIMAN, bottom=CAIMAN_BELLY, noise=0.1)
    # Escamas: hileras de "escudos" oscuros en el lomo.
    for z in range(0, 16, 2):
        for x in (1, 3, 4, 6):
            body.top.px(x, z, shade(CAIMAN, 0.7))
    for f in (body.right, body.left):
        f.rows(-1, 0, CAIMAN_BELLY, 0.04)
    head = t.box(0, 20, 6, 3, 4, CAIMAN, bottom=CAIMAN_BELLY, noise=0.08)
    snout = t.box(20, 20, 4, 2, 7, CAIMAN, bottom=CAIMAN_BELLY, noise=0.08)
    for f in (snout.right, snout.left):
        for z in range(0, 7, 2):
            f.px(z, 1, TOOTH)
    snout.front.px(1, 0, hexc("#1A1E10"))
    snout.front.px(2, 0, hexc("#1A1E10"))
    eye = t.box(44, 20, 2, 1, 2, CAIMAN)
    for f in (eye.right, eye.left, eye.front):
        f.px(0, 0, shade(CAIMAN, 0.6) if sleeping else hexc("#D8C040"))
    jaw = t.box(0, 30, 4, 1, 7, CAIMAN_BELLY, top=hexc("#C06060"), noise=0.05)
    for f in (jaw.right, jaw.left):
        for z in range(1, 7, 2):
            f.px(z, 0, TOOTH)
    tail = t.box(0, 40, 5, 3, 10, CAIMAN, bottom=CAIMAN_BELLY, noise=0.1)
    for z in range(0, 10, 2):
        tail.top.px(2, z, shade(CAIMAN, 0.7))
    tip = t.box(32, 40, 3, 2, 8, CAIMAN, bottom=CAIMAN_BELLY, noise=0.1)
    for z in range(0, 8, 2):
        tip.top.px(1, z, shade(CAIMAN, 0.7))
    t.box(44, 24, 3, 3, 3, shade(CAIMAN, 0.9), bottom=CAIMAN_BELLY)
    spots(body.right, shade(CAIMAN, 1.15), 6, rng)
    spots(body.left, shade(CAIMAN, 1.15), 6, rng)
    return t


# ---- Mariposa (ButterflyModel, 32x32) ----
BUTTERFLIES = {
    "monarch": ("#E8761E", "#1A1410", "#F6EEDF"),
    "blue": ("#3D7FE0", "#14203A", "#BFD8FF"),
    "yellow": ("#F2D43A", "#3A2E10", "#FFF6C0"),
    "white": ("#F2EFE6", "#6A6A6A", "#FFFFFF"),
    "purple": ("#9A5BD6", "#24123A", "#E6CCFF"),
}


def butterfly(name: str) -> Tex:
    wing_hex, edge_hex, dot_hex = BUTTERFLIES[name]
    wing, edge, dot = hexc(wing_hex), hexc(edge_hex), hexc(dot_hex)
    t = Tex(32, 32, 70 + list(BUTTERFLIES).index(name))
    t.box(0, 0, 1, 1, 4, hexc("#2A2218"), noise=0.0)
    t.rect(12, 0, 4, 3, hexc("#2A2218"), 0.0)  # antenas
    for (u, v, w, d) in ((0, 6, 5, 3), (0, 10, 4, 3)):
        # Alas de grosor 0: solo arriba (u+d, v) y abajo (u+d+w, v), w × d.
        for face_x in (u + d, u + d + w):
            t.rect(face_x, v, w, d, wing, 0.05)
            for x in range(w):
                t.img.putpixel((face_x + x, v), shade(edge, 1.0))
                t.img.putpixel((face_x + x, v + d - 1), shade(edge, 1.0))
            t.img.putpixel((face_x + w - 1, v + 1), edge)
            t.img.putpixel((face_x + 1, v + 1), dot)
            if w > 4:
                t.img.putpixel((face_x + 3, v + 1), dot)
    return t


# ---- Farolillo (LanternbugModel, 32x32) ----
BUG_BODY = hexc("#2B2A3D")
BUG_GLOW = hexc("#C8FF6B")


def lanternbug(glow: bool) -> Tex:
    t = Tex(32, 32, 81)
    if glow:
        # Capa emisiva: solo el abdomen.
        b = Box(t, 0, 6, 4, 4, 5)
        for f in (b.right, b.left, b.back, b.bottom, b.top):
            f.fill(BUG_GLOW, 0.04)
        for f in (b.right, b.left, b.top):
            f.rows(0, 1, CLEAR, 0)
        return t
    t.box(0, 0, 3, 3, 3, BUG_BODY, noise=0.08)
    head = t.box(12, 0, 2, 2, 2, BUG_BODY, noise=0.05)
    head.front.px(0, 0, hexc("#E8E070"))
    head.front.px(1, 0, hexc("#E8E070"))
    t.rect(20, 0, 2, 3, BUG_BODY, 0.0)
    abd = t.box(0, 6, 4, 4, 5, mix(BUG_GLOW, BUG_BODY, 0.25), noise=0.05)
    for f in (abd.right, abd.left, abd.top):
        f.rows(0, 1, BUG_BODY, 0.05)
    # Alas translúcidas (alfa parcial: el modelo usa render translúcido).
    for x in range(4, 12):
        for y in range(16, 20):
            t.img.putpixel((x, y), (210, 225, 255, 110))
    t.box(20, 4, 3, 2, 2, hexc("#1A1A26"), noise=0.0)
    return t


# ---- Alpaca (AlpacaModel, 64x64) ----
ALPACAS = {
    "white": ("#EDE7DA", "#C9BFAE"),
    "brown": ("#8A5A36", "#6B4428"),
    "black": ("#2C2622", "#1C1816"),
    "gray": ("#8C8884", "#6E6A66"),
    "cream": ("#E3CFA4", "#C4AE82"),
}


def alpaca(name: str) -> Tex:
    wool_hex, skin_hex = ALPACAS[name]
    skin = hexc(skin_hex)
    t = Tex(64, 64, 90 + list(ALPACAS).index(name))
    t.box(0, 0, 8, 8, 14, skin, noise=0.06)
    t.box(44, 0, 4, 13, 4, skin, noise=0.06)
    head = t.box(0, 22, 4, 4, 5, skin, noise=0.05)
    eyes(head.front, 1, (0, 3), False, hexc("#14100C"), skin)
    snout = t.box(18, 22, 3, 3, 2, mix(skin, hexc("#3A2C24"), 0.25), noise=0.04)
    snout.front.px(1, 1, hexc("#2A1E18"))
    ear = t.box(28, 22, 1, 3, 1, skin)
    ear.front.fill(shade(skin, 0.8), 0.02)
    leg = t.box(0, 36, 3, 9, 3, skin, bottom=hexc("#2E2620"))
    for f in leg.sides:
        f.rows(-1, 0, hexc("#2E2620"), 0.02)
    t.box(14, 36, 2, 4, 2, hexc(wool_hex))
    chest = t.box(36, 36, 3, 6, 6, hexc("#8A6038"), noise=0.08)
    for f in chest.sides:
        f.rows(1, 2, hexc("#4A3220"), 0.0)
        f.px(1, 3, hexc("#C8B060"))
    return t


def fleece(color: Color, seed: int) -> Tex:
    """Lana: mismas UV que el cuerpo/cuello/patas/cola/copete, con rizos (2 tonos)."""
    t = Tex(64, 64, seed)
    for (u, v, w, h, d) in ((0, 0, 8, 8, 14), (44, 0, 4, 11, 4), (0, 22, 4, 2, 4), (0, 36, 3, 5, 3), (14, 36, 2, 4, 2)):
        b = t.box(u, v, w, h, d, color, top=shade(color, 1.05), bottom=shade(color, 0.85), noise=0.07)
        rng = random.Random(seed + u + v)
        for f in b.all:
            spots(f, shade(color, 0.9), max(1, f.w * f.h // 6), rng)
    return t


# ---- Topo de cristal (CrystalMoleModel, 64x32) ----
MOLE = hexc("#3B3B45")
MOLE_PINK = hexc("#D98C9A")
CRYSTAL = (180, 140, 242, 190)


def crystal_mole(glow: bool) -> Tex:
    t = Tex(64, 32, 101)
    crystals = ((0, 18, 2, 3, 2), (8, 18, 3, 4, 3), (20, 18, 2, 5, 2))
    if glow:
        for (u, v, w, h, d) in crystals:
            b = Box(t, u, v, w, h, d)
            for f in b.all:
                f.fill(hexc("#B48CF2"), 0.1)
        return t
    body = t.box(0, 0, 7, 7, 10, MOLE, noise=0.1)
    head = t.box(34, 0, 5, 4, 3, MOLE, noise=0.08)
    # Ciego: ojitos casi invisibles.
    head.front.px(1, 1, shade(MOLE, 0.7))
    head.front.px(3, 1, shade(MOLE, 0.7))
    t.box(50, 0, 2, 2, 2, MOLE_PINK, noise=0.04)
    claw = t.box(34, 8, 4, 1, 4, MOLE_PINK, noise=0.05)
    for x in range(0, 4, 1):
        claw.front.px(x, 0, hexc("#F0E0D0"))
    t.box(50, 8, 2, 2, 2, shade(MOLE, 0.9))
    for (u, v, w, h, d) in crystals:
        b = Box(t, u, v, w, h, d)
        for f in b.all:
            for y in range(f.h):
                for x in range(f.w):
                    c = CRYSTAL if (x + y) % 3 else (220, 200, 255, 220)
                    f.px(x, y, c)
    spots(body.top, shade(MOLE, 1.2), 8, random.Random(5))
    return t


# ---- Serpiente de dunas (DuneSerpentModel, 64x32) ----
SAND = hexc("#D4B483")
BAND = hexc("#8A6A3D")


def dune_serpent(sleeping: bool) -> Tex:
    t = Tex(64, 32, 111)
    head = t.box(0, 0, 5, 3, 5, SAND, top=mix(SAND, BAND, 0.3), noise=0.06)
    for f in (head.right, head.left):
        eyes(f, 0, (1,), sleeping, hexc("#1A1208"), BAND)
    head.top.rows(0, 1, BAND, 0.04)
    jaw = t.box(20, 0, 4, 1, 4, mix(SAND, hexc("#FFFFFF"), 0.2))
    jaw.front.px(0, 0, TOOTH)
    jaw.front.px(3, 0, TOOTH)
    for (u, v, w, h, d) in ((0, 10, 4, 3, 5), (18, 10, 3, 2, 5), (34, 10, 2, 1, 5)):
        b = t.box(u, v, w, h, d, SAND, bottom=mix(SAND, hexc("#FFF0D0"), 0.4), noise=0.06)
        # Bandas oscuras a lo largo.
        for f in (b.right, b.left):
            for x in range(1, f.w, 3):
                for y in range(f.h):
                    f.px(x, y, BAND)
        for z in range(1, d, 3):
            for x in range(w):
                b.top.px(x, z, BAND)
    return t


# ---- Equipo: botas de caimán (capa humanoide 64x32; las botas usan las piernas) ----
def caiman_armor() -> Tex:
    t = Tex(64, 32, 121)
    leg = Box(t, 0, 16, 4, 12, 4)
    for f in leg.sides:
        f.rows(6, 12, CAIMAN, 0.1)
        for x in range(f.w):
            f.px(x, 6, shade(CAIMAN, 0.7))
            if x % 2 == 0:
                f.px(x, 9, CAIMAN_BELLY)
    leg.bottom.fill(shade(CAIMAN, 0.7))
    return t


# ---- Bloques 16x16 ----
def blocks() -> None:
    lamp = Tex(16, 16, 131)
    lamp.rect(0, 0, 16, 16, hexc("#8A6CC8"), 0.08)
    rng = random.Random(132)
    for _ in range(26):
        x, y = rng.randrange(1, 15), rng.randrange(1, 15)
        lamp.img.putpixel((x, y), hexc("#E6D8FF"))
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            lamp.img.putpixel((x, y), hexc("#4E3A78"))
    lamp.save(BLOCK / "crystal_lamp.png")

    jar = Tex(16, 16, 133)
    # (0,0)-(4,4): el bicho que brilla; (0,7)-(8,16): vidrio de los lados; (8,0)-(14,8): tapa; (8,8)-(16,16): vidrio arriba/abajo.
    jar.rect(0, 0, 4, 4, BUG_GLOW, 0.05)
    for x in range(0, 8):
        for y in range(7, 16):
            edge = x in (0, 7) or y in (7, 15)
            jar.img.putpixel((x, y), (200, 230, 220, 200) if edge else (190, 225, 215, 70))
    jar.rect(8, 0, 6, 2, hexc("#8A6038"), 0.06)
    jar.rect(8, 2, 6, 6, hexc("#A47448"), 0.06)
    for x in range(8, 16):
        for y in range(8, 16):
            jar.img.putpixel((x, y), (190, 225, 215, 90))
    jar.save(BLOCK / "lanternbug_jar.png")

    egg = Tex(16, 16, 134)
    egg.rect(0, 0, 9, 11, hexc("#E8DFC8"), 0.06)
    spots(Face(egg, 0, 0, 9, 11), hexc("#B8A888"), 8, random.Random(135))
    egg.save(BLOCK / "caiman_egg.png")


# ---- Ítems de la fase 2 ----
ACORN = [
    "................",
    "................",
    "........s.......",
    ".......s........",
    ".....cccccc.....",
    "....cCCCCCCc....",
    "....cccccccc....",
    ".....nNNNNn.....",
    ".....nNNNNn.....",
    ".....nNNHNn.....",
    ".....nNNNNn.....",
    "......nNNn......",
    ".......nn.......",
    "................",
    "................",
    "................",
]
TUSK = [
    "................",
    "..........tt....",
    "...........tt...",
    "............t...",
    "............tt..",
    "............tt..",
    "...........ttt..",
    "..........ttt...",
    ".........ttt....",
    "........ttT.....",
    ".......ttT......",
    "......tTT.......",
    ".....bTT........",
    "....bb..........",
    "................",
    "................",
]
TUSK_SPEAR = [
    "...........tt...",
    ".........tttt...",
    "........ttTtt...",
    ".......tTTtt....",
    ".......ttttt....",
    "........rrrr....",
    ".......rrr......",
    "......ss........",
    ".....ss.........",
    "....ss..........",
    "...ss...........",
    "..ss............",
    ".ss.............",
    "ss..............",
    "s...............",
    "................",
]
SCALE = [
    "................",
    "................",
    "......gggg......",
    "....ggGGGGgg....",
    "...gGGGGGGGGg...",
    "...gGGhGGhGGg...",
    "..gGGGGGGGGGGg..",
    "..gGhGGhGGhGGg..",
    "..gGGGGGGGGGGg..",
    "...gGGhGGhGGg...",
    "...gGGGGGGGGg...",
    "....ggGGGGgg....",
    "......gggg......",
    "................",
    "................",
    "................",
]
BOOTS = [
    "................",
    "................",
    "................",
    "..gggg....gggg..",
    "..gGGg....gGGg..",
    "..gGhg....gGhg..",
    "..gGGg....gGGg..",
    "..gGhg....gGhg..",
    "..gGGg....gGGg..",
    ".ggGGgg..ggGGgg.",
    "gGGGGhg..gGGGGhg",
    "gGhGGGg..gGhGGGg",
    "ggggggg..ggggggg",
    "................",
    "................",
    "................",
]
NET = [
    "........wwwwww..",
    ".......wnwnwnww.",
    "......wnwnwnwnw.",
    "......wwnwnwnww.",
    "......wnwnwnwnw.",
    "......wwnwnwnww.",
    ".......wnwnwnw..",
    "........wwwww...",
    ".......s........",
    "......s.........",
    ".....s..........",
    "....s...........",
    "...s............",
    "..s.............",
    ".s..............",
    "s...............",
]
JAR = [
    "................",
    "......cccc......",
    "......CCCC......",
    ".....gggggg.....",
    "....g......g....",
    "....g......g....",
    "....g..ll..g....",
    "....g.lLLl.g....",
    "....g.lLLl.g....",
    "....g..ll..g....",
    "....g......g....",
    "....g......g....",
    "....gggggggg....",
    "................",
    "................",
    "................",
]
WINGS_IN_JAR = [
    "................",
    "................",
    "................",
    "................",
    "................",
    ".....ww..ww.....",
    ".....wwwwww.....",
    "......wwww......",
    ".....wwwwww.....",
    ".....ww..ww.....",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
SHARD = [
    "................",
    ".........p......",
    "........pPp.....",
    "........pPp.....",
    ".......pPPLp....",
    ".......pPPLp....",
    "......pPPPLp....",
    "......pPPPp.....",
    ".....pPPPLp.....",
    ".....pPPPp......",
    "....pPPPp.......",
    "....pPPp........",
    ".....pp.........",
    "................",
    "................",
    "................",
]
COMPASS = [
    "................",
    "......pppp......",
    "....ppIIIIpp....",
    "...pIIIIIIIIp...",
    "...pIIIrIIIIp...",
    "..pIIIIrrIIIIp..",
    "..pIIIIrrIIIIp..",
    "..pIIIIIwIIIIp..",
    "..pIIIIwwIIIIp..",
    "..pIIIIwIIIIIp..",
    "...pIIIIIIIIp...",
    "...pIIIIIIIIp...",
    "....ppIIIIpp....",
    "......pppp......",
    "................",
    "................",
]
SKIN = [
    "................",
    "................",
    ".........ss.....",
    "........sBBs....",
    ".......sSSSs....",
    "......sBBBs.....",
    ".....sSSSs......",
    "....sBBBs.......",
    "...sSSSs........",
    "..sBBBs.........",
    "..sSSs..........",
    "...ss...........",
    "................",
    "................",
    "................",
    "................",
]
FANG = [
    "................",
    "................",
    "......ffff......",
    ".....fFFFFf.....",
    ".....fFFFFf.....",
    "......fFFf......",
    "......fFFf......",
    "......fFvf......",
    ".......fv.......",
    ".......fv.......",
    ".......vV.......",
    "........V.......",
    "........v.......",
    "................",
    "................",
    "................",
]


def spear_in_hand() -> Tex:
    """32x32, como las lanzas vanilla en la mano: punta arriba a la izquierda y el asta en diagonal."""
    t = Tex(32, 32, 141)
    tusk, tusk_dark, wood, wrap = hexc("#EDE4CF"), hexc("#BFB49A"), hexc("#7A5532"), hexc("#4A3220")
    shape = [
        "###.....",
        "####....",
        ".#####..",
        ".######.",
        "..#####.",
        "..#####.",
        "...####.",
    ]
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch == "#":
                t.img.putpixel((x, y), tusk if (x + y) % 4 else tusk_dark)
    for i in range(6, 32):
        for dx in (0, 1, 2):
            x, y = i + dx - 1, i
            if 0 <= x < 32:
                c = wrap if i in (7, 8, 9) else shade(wood, 0.85 if dx == 2 else 1.0)
                t.img.putpixel((x, y), c)
    return t


def items_phase2() -> None:
    grid_item(ACORN, {"s": "#5A3E22", "c": "#6B4A2A", "C": "#8A6238", "n": "#7A4E26", "N": "#A06C38", "H": "#C8945A"}, 201).save(ITEM / "acorn.png")
    grid_item(TUSK, {"t": "#BFB49A", "T": "#EDE4CF", "b": "#7A6A50"}, 202).save(ITEM / "boar_tusk.png")
    grid_item(TUSK_SPEAR, {"t": "#BFB49A", "T": "#EDE4CF", "r": "#4A3220", "s": "#7A5532"}, 203).save(ITEM / "tusk_spear.png")
    spear_in_hand().save(ITEM / "tusk_spear_in_hand.png")
    grid_item(FEATHER, {"w": "#8A6A4A", "c": "#C9B08A", "q": "#4A3A2A"}, 204, 0.06).save(ITEM / "owl_feather.png")
    scale_pal = {"g": "#2E3618", "G": "#4F5B2E", "h": "#7A8A48"}
    grid_item(SCALE, scale_pal, 205).save(ITEM / "caiman_scale.png")
    grid_item(BOOTS, scale_pal, 206).save(ITEM / "caiman_boots.png")
    grid_item(NET, {"w": "#E8E2D0", "n": "#B8B0A0", "s": "#7A5532"}, 207, 0.03).save(ITEM / "bug_net.png")
    jar_pal = {"c": "#8A6038", "C": "#A47448", "g": "#C8E8E0"}
    grid_item(JAR, {**jar_pal, "l": "#9AD040", "L": "#C8FF6B"}, 208, 0.03).save(ITEM / "lanternbug_jar.png")
    grid_item(JAR, {**jar_pal, "l": "#C8E8E0", "L": "#C8E8E0"}, 209, 0.03).save(ITEM / "caught_butterfly.png")
    # Alas en gris claro: el modelo del ítem las tiñe con el color de la variante (custom_model_data).
    grid_item(WINGS_IN_JAR, {"w": "#F0F0F0"}, 210, 0.05).save(ITEM / "caught_butterfly_wings.png")
    grid_item(SHARD, {"p": "#5A3E9A", "P": "#B48CF2", "L": "#E6D8FF"}, 211).save(ITEM / "crystal_shard.png")
    grid_item(COMPASS, {"p": "#5A3E9A", "I": "#2A2238", "r": "#E04040", "w": "#E6D8FF"}, 212, 0.03).save(ITEM / "ore_compass.png")
    grid_item(SKIN, {"s": "#8A6A3D", "S": "#D4B483", "B": "#A8865A"}, 213).save(ITEM / "serpent_skin.png")
    grid_item(FANG, {"f": "#BFB49A", "F": "#EDE4CF", "v": "#6AA030", "V": "#9AD040"}, 214).save(ITEM / "venom_fang.png")
    eggs = {
        "boar": ("#4A3728", "#2E2118"),
        "owl": ("#7A5C3E", "#E5A019"),
        "caiman": ("#4F5B2E", "#B8B07A"),
        "butterfly": ("#E8761E", "#1A1410"),
        "alpaca": ("#EDE7DA", "#8A5A36"),
        "lanternbug": ("#2B2A3D", "#C8FF6B"),
        "crystal_mole": ("#3B3B45", "#B48CF2"),
        "dune_serpent": ("#D4B483", "#8A6A3D"),
    }
    for i, (name, (base, dots)) in enumerate(eggs.items()):
        pal = {"o": "#" + "".join(f"{v:02x}" for v in shade(hexc(base), 0.55)[:3]), "B": base, "S": dots}
        grid_item(EGG, pal, 230 + i, 0.05).save(ITEM / f"{name}_spawn_egg.png")


# ==================================================================================================
# Fase 3
# ==================================================================================================
GRIFFIN_HEAD = hexc("#E8E2D0")
GRIFFIN_BODY = hexc("#B8893F")
GRIFFIN_WING = hexc("#6B4E2E")
BEAK = hexc("#E0B040")


def griffin(sleeping: bool) -> Tex:
    t = Tex(128, 64, 401)
    rng = random.Random(402)
    body = t.box(0, 0, 12, 10, 20, GRIFFIN_BODY, top=shade(GRIFFIN_BODY, 0.92), bottom=mix(GRIFFIN_BODY, GRIFFIN_HEAD, 0.4), noise=0.08)
    # Plumas del pecho (delante del cuerpo) y transición a pelo de león.
    body.front.fill(GRIFFIN_HEAD, 0.05)
    for f in (body.right, body.left):
        for y in range(f.h):
            for x in range(0, 5):
                if rng.random() < 0.8 - x * 0.15:
                    f.px(x, y, mix(GRIFFIN_HEAD, GRIFFIN_BODY, x * 0.2))
    t.box(92, 30, 10, 1, 8, hexc("#6A3E20"), top=hexc("#7A4A28"), noise=0.05)  # silla
    neck = t.box(64, 0, 7, 9, 6, GRIFFIN_HEAD, noise=0.06)
    for f in neck.sides:
        f.rows(-2, 0, mix(GRIFFIN_HEAD, GRIFFIN_BODY, 0.4), 0.05)
    head = t.box(64, 15, 8, 7, 8, GRIFFIN_HEAD, top=shade(GRIFFIN_HEAD, 1.03), noise=0.05)
    for f in (head.right, head.left):
        eyes(f, 2, (1, 2), sleeping, hexc("#E08A10"), shade(GRIFFIN_HEAD, 0.8))
        if not sleeping:
            f.px(2, 2, hexc("#1A1208"))
        f.rows(3, 4, shade(GRIFFIN_HEAD, 0.85), 0.03)
    beak = t.box(96, 0, 3, 3, 4, BEAK, noise=0.05)
    beak.front.rows(-1, 0, hexc("#8A6020"), 0.0)
    t.box(110, 0, 2, 2, 1, hexc("#8A6020"), noise=0.0)
    talon = t.box(0, 30, 3, 10, 3, hexc("#D8B048"), bottom=hexc("#3A2A1A"), noise=0.05)
    for f in talon.sides:
        f.rows(0, 4, GRIFFIN_HEAD, 0.05)
    toes = t.box(12, 30, 4, 1, 4, hexc("#D8B048"), noise=0.0)
    toes.front.px(0, 0, hexc("#2A1E14"))
    toes.front.px(3, 0, hexc("#2A1E14"))
    paw = t.box(28, 30, 4, 10, 5, GRIFFIN_BODY, bottom=shade(GRIFFIN_BODY, 0.7), noise=0.08)
    for f in paw.sides:
        f.rows(-1, 0, shade(GRIFFIN_BODY, 0.75), 0.03)
    t.box(46, 30, 2, 2, 12, GRIFFIN_BODY, noise=0.08)
    t.box(74, 30, 4, 4, 4, hexc("#5A3A1C"), noise=0.1)
    for (u, v, w, d) in ((0, 48, 10, 8), (36, 48, 10, 7), (70, 48, 8, 6)):
        wing = t.box(u, v, w, 1, d, GRIFFIN_WING, top=GRIFFIN_WING, bottom=shade(GRIFFIN_WING, 1.25), noise=0.08)
        # Plumas: franjas claras a lo largo.
        for f in (wing.top, wing.bottom):
            for x in range(0, f.w, 2):
                for y in range(f.h):
                    if (y + x) % 3 == 0:
                        f.px(x, y, shade(f.tex.img.getpixel((f.x + x, f.y + y)), 1.25))
            f.rows(-1, 0, shade(GRIFFIN_WING, 0.7), 0.03)
    return t


def griffin_wings() -> Tex:
    """Élitros de grifo (capa 'wings', 64x32): el ala vanilla es una caja de 10x20x2 en (22, 0)."""
    t = Tex(64, 32, 411)
    wing = Box(t, 22, 0, 10, 20, 2)
    for f in wing.all:
        f.fill(GRIFFIN_WING, 0.08)
    for f in (wing.front, wing.back):
        for y in range(f.h):
            for x in range(f.w):
                if (x + y // 3) % 3 == 0:
                    f.px(x, y, shade(GRIFFIN_WING, 1.3))
            f.px(0, y, GRIFFIN_HEAD)
        f.rows(0, 3, mix(GRIFFIN_HEAD, GRIFFIN_WING, 0.4), 0.05)
    return t


PELT_FUR = hexc("#5C3A21")


def bear_pelt_armor(leggings: bool) -> Tex:
    """Capa humanoide 64x32: casco (0,0) 8³, cuerpo (16,16) 8x12x4, brazo (40,16) y pierna (0,16) 4x12x4."""
    t = Tex(64, 32, 421 if leggings else 420)
    rng = random.Random(422)
    fur, dark = PELT_FUR, shade(PELT_FUR, 0.75)

    def furry(b: Box) -> None:
        for f in b.all:
            f.fill(fur, 0.12)
            spots(f, dark, f.w * f.h // 5, rng)

    if leggings:
        body = Box(t, 16, 16, 8, 12, 4)
        furry(body)
        leg = Box(t, 0, 16, 4, 12, 4)
        furry(leg)
        for f in leg.sides:
            f.rows(-4, 0, CLEAR, 0)  # Las botas son otra pieza.
        return t
    head = Box(t, 0, 0, 8, 8, 8)
    furry(head)
    # Hocico del oso sobre la frente del gorro y orejas.
    head.front.rows(5, 8, CLEAR, 0)
    for x in (0, 1, 6, 7):
        head.top.px(x, 0, dark)
    body = Box(t, 16, 16, 8, 12, 4)
    furry(body)
    arm = Box(t, 40, 16, 4, 12, 4)
    furry(arm)
    leg = Box(t, 0, 16, 4, 12, 4)
    for f in leg.sides:
        f.rows(8, 12, fur, 0.1)
    leg.bottom.fill(dark)
    return t


def blocks_phase3() -> None:
    egg = Tex(16, 16, 431)
    egg.rect(0, 0, 16, 16, hexc("#E8DCC0"), 0.05)
    spots(Face(egg, 0, 0, 16, 16), hexc("#B8893F"), 30, random.Random(432))
    spots(Face(egg, 0, 0, 16, 16), hexc("#6B4E2E"), 10, random.Random(433))
    egg.save(BLOCK / "griffin_egg.png")

    rug = Tex(16, 16, 434)
    shape = [
        "....######......",
        "...########.....",
        ".##.######.##...",
        "################",
        ".##############.",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        "..############..",
        ".##############.",
        "################",
        ".###.######.###.",
        "......####......",
        ".......##.......",
    ]
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch == "#":
                egg_c = shade(PELT_FUR, 0.85 if (x in (0, 15) or y in (0, 15)) else 1.0)
                rug.rect(x, y, 1, 1, egg_c, 0.1)
    for (x, y) in ((6, 1), (9, 1)):
        rug.img.putpixel((x, y), hexc("#0E0906"))
    rug.img.putpixel((7, 3), hexc("#140D09"))
    rug.img.putpixel((8, 3), hexc("#140D09"))
    rug.save(BLOCK / "bear_rug.png")

    antler = Tex(16, 16, 435)
    antler.rect(0, 0, 4, 4, hexc("#A8734A"), 0.08)  # cabeza (placa)
    for x0 in (4, 8):
        for y in range(6):
            for x in range(x0, x0 + 4):
                if (x - x0) in (1, 2) or y in (0, 3):
                    antler.img.putpixel((x, y), shade(ANTLER, 1.0 if (x + y) % 3 else 0.85))
    antler.save(BLOCK / "antler_trophy.png")


SADDLE = [
    "................",
    "................",
    "....rrrrrrrr....",
    "...rLLLLLLLLr...",
    "..rLLLLLLLLLLr..",
    "..rLLFFFFFFLLr..",
    "..rLLFwwwwFLLr..",
    "..rLLFFFFFFLLr..",
    "..rLLLLLLLLLLr..",
    "...rLLLLLLLLr...",
    "....rrIIIIrr....",
    "......I..I......",
    "......I..I......",
    "......ii.ii.....",
    "................",
    "................",
]
GRIFFIN_EGG_ITEM = [
    "................",
    "......eeee......",
    ".....eEEbEe.....",
    "....eEbEEEEe....",
    "....eEEEEbEe....",
    "...eEEEbEEEEe...",
    "...eEbEEEEbEe...",
    "...eEEEEbEEEe...",
    "...eEbEEEEEEe...",
    "...eEEEEEbEEe...",
    "....eEbEEEEe....",
    "....eEEEEbEe....",
    ".....eEEEEe.....",
    "......eeee......",
    "................",
    "................",
]
ELYTRA_ITEM = [
    "................",
    "..wwww....wwww..",
    ".wWWWWw..wWWWWw.",
    ".wWwWWw..wWWwWw.",
    ".wWWwWw..wWwWWw.",
    "..wWWwWwwWwWWw..",
    "..wWWWwWWwWWWw..",
    "..wWwWWWWWWwWw..",
    "...wWWwWWwWWw...",
    "...wWWWwwWWWw...",
    "...wWwWWWWwWw...",
    "....wWWWWWWw....",
    "....wWwWWwWw....",
    ".....wWWWWw.....",
    "......wwww......",
    "................",
]
ARROW = [
    "................",
    "...........FF...",
    "..........FFsF..",
    ".........FFs.F..",
    "..........s.....",
    ".........s......",
    "........s.......",
    ".......s........",
    "......s.........",
    ".....s..........",
    "....s...........",
    "...s............",
    "..hh............",
    "..hh............",
    "................",
    "................",
]
HELMET = [
    "................",
    "................",
    "...ee......ee...",
    "...eFFFFFFFFe...",
    "...FFfFFFfFFF...",
    "..FFFFFFFFFFFF..",
    "..FFfFFFFFFfFF..",
    "..FFFF....FFFF..",
    "..FFF......FFF..",
    "..FF........FF..",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
CHEST = [
    "................",
    "..FFF......FFF..",
    ".FFFFF....FFFFF.",
    ".FFfFFFFFFFFfFF.",
    ".FFFFFFFFFFFFFF.",
    "..FFFfFFFFfFFF..",
    "...FFFFFFFFFF...",
    "...FFfFFFFFFF...",
    "...FFFFFFfFFF...",
    "...FFFFFFFFFF...",
    "...FFfFFFFFFF...",
    "...FFFFFFFfFF...",
    "...FFFFFFFFFF...",
    "................",
    "................",
    "................",
]
LEGS = [
    "................",
    "...FFFFFFFFFF...",
    "...FFfFFFFfFF...",
    "...FFFFFFFFFF...",
    "...FFFF..FFFF...",
    "...FFfF..FfFF...",
    "...FFFF..FFFF...",
    "...FFFF..FFFF...",
    "...FFfF..FFfF...",
    "...FFFF..FFFF...",
    "...FFFF..FFFF...",
    "...FFFF..FFFF...",
    "................",
    "................",
    "................",
    "................",
]
PELT_BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "...FFF....FFF...",
    "...FfF....FfF...",
    "...FFF....FFF...",
    "...FFF....FFF...",
    "..FFFF....FFFF..",
    ".FFFfF....FfFFF.",
    ".FFFFF....FFFFF.",
    ".ccccc....ccccc.",
    "................",
    "................",
    "................",
    "................",
]
TROPHY = [
    "................",
    "..a..a....a..a..",
    "..aa.a....a.aa..",
    "...aaa....aaa...",
    "....aa....aa....",
    ".....a....a.....",
    ".....aawwaa.....",
    "....wwHHHHww....",
    "....wHHHHHHw....",
    "....wHHkHHkw....",
    "....wHHHHHHw....",
    "....wwHHHHww....",
    ".....wwHHww.....",
    "......wwww......",
    "................",
    "................",
]


def items_phase3() -> None:
    grid_item(SADDLE, {"r": "#3A2010", "L": "#6A3E20", "F": "#B8893F", "w": "#E8E2D0", "I": "#A8A8A8", "i": "#707070"}, 451).save(ITEM / "griffin_saddle.png")
    grid_item(GRIFFIN_EGG_ITEM, {"e": "#8A7A60", "E": "#E8DCC0", "b": "#B8893F"}, 452).save(ITEM / "griffin_egg.png")
    grid_item(ELYTRA_ITEM, {"w": "#3A2A18", "W": "#6B4E2E"}, 453, 0.08).save(ITEM / "griffin_elytra.png")
    grid_item(ARROW, {"F": "#7A5C3E", "s": "#8A6A45", "h": "#5A5A5A"}, 454).save(ITEM / "silent_arrow.png")
    pelt = {"F": "#5C3A21", "f": "#7A5232", "e": "#3E2716", "c": "#2E1C10"}
    grid_item(HELMET, pelt, 455, 0.08).save(ITEM / "bear_pelt_helmet.png")
    grid_item(CHEST, pelt, 456, 0.08).save(ITEM / "bear_pelt_chestplate.png")
    grid_item(LEGS, pelt, 457, 0.08).save(ITEM / "bear_pelt_leggings.png")
    grid_item(PELT_BOOTS, pelt, 458, 0.08).save(ITEM / "bear_pelt_boots.png")
    grid_item(PELT, {"o": "#2E1C10", "B": "#5C3A21", "L": "#7A5232"}, 459, 0.08).save(ITEM / "bear_rug.png")
    grid_item(TROPHY, {"a": "#D9C9A3", "w": "#4A3420", "H": "#A8734A", "k": "#1B1410"}, 460).save(ITEM / "antler_trophy.png")
    pal = {"o": "#5A3A1C", "B": "#B8893F", "S": "#E8E2D0"}
    grid_item(EGG, pal, 461, 0.05).save(ITEM / "cliff_griffin_spawn_egg.png")


def main() -> None:
    print("Texturas de entidades:")
    for sleeping in (False, True):
        suffix = "_sleeping" if sleeping else ""
        for variant in ("female", "male", "fawn"):
            deer(variant, sleeping).save(ENTITY / "deer" / f"deer_{variant}{suffix}.png")
        brown_bear(sleeping).save(ENTITY / "brown_bear" / f"brown_bear{suffix}.png")
        field_mouse(sleeping).save(ENTITY / "field_mouse" / f"field_mouse{suffix}.png")
        boar(False, sleeping).save(ENTITY / "boar" / f"boar{suffix}.png")
        boar(True, sleeping).save(ENTITY / "boar" / f"boar_piglet{suffix}.png")
        owl(sleeping).save(ENTITY / "owl" / f"owl{suffix}.png")
        caiman(sleeping).save(ENTITY / "caiman" / f"caiman{suffix}.png")
        dune_serpent(sleeping).save(ENTITY / "dune_serpent" / f"dune_serpent{suffix}.png")
        crystal_mole(False).save(ENTITY / "crystal_mole" / f"crystal_mole{suffix}.png")
        griffin(sleeping).save(ENTITY / "cliff_griffin" / f"cliff_griffin{suffix}.png")
    crystal_mole(True).save(ENTITY / "crystal_mole" / "crystal_mole_glow.png")
    for name in BUTTERFLIES:
        butterfly(name).save(ENTITY / "butterfly" / f"butterfly_{name}.png")
    lanternbug(False).save(ENTITY / "lanternbug" / "lanternbug.png")
    lanternbug(True).save(ENTITY / "lanternbug" / "lanternbug_glow.png")
    for i, (name, (wool, _skin)) in enumerate(ALPACAS.items()):
        alpaca(name).save(ENTITY / "alpaca" / f"alpaca_{name}.png")
        fleece(hexc(wool), 300 + i).save(ENTITY / "alpaca" / f"fleece_{name}.png")
    fleece(hexc("#E8E8E8"), 310).save(ENTITY / "alpaca" / "fleece_dyeable.png")
    caiman_armor().save(ENTITY / "equipment" / "humanoid" / "caiman.png")
    griffin_wings().save(ENTITY / "equipment" / "wings" / "griffin_wings.png")
    bear_pelt_armor(False).save(ENTITY / "equipment" / "humanoid" / "bear_pelt.png")
    bear_pelt_armor(True).save(ENTITY / "equipment" / "humanoid_leggings" / "bear_pelt.png")
    print("Bloques:")
    blocks()
    blocks_phase3()
    print("Ítems:")
    items()
    items_phase2()
    items_phase3()


if __name__ == "__main__":
    main()
