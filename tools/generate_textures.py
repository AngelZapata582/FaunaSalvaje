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


def main() -> None:
    print("Texturas de entidades:")
    for sleeping in (False, True):
        suffix = "_sleeping" if sleeping else ""
        for variant in ("female", "male", "fawn"):
            deer(variant, sleeping).save(ENTITY / "deer" / f"deer_{variant}{suffix}.png")
        brown_bear(sleeping).save(ENTITY / "brown_bear" / f"brown_bear{suffix}.png")
        field_mouse(sleeping).save(ENTITY / "field_mouse" / f"field_mouse{suffix}.png")
    print("Ítems:")
    items()


if __name__ == "__main__":
    main()
