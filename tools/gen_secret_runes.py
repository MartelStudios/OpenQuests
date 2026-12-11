"""Generate the sheets of changing runes the journal draws in place of a secret quest's texts.

No game font holds runes, so they are pictures: a Sprite plays each sheet, and the client does the rest.
Runes are strokes on a 2 x 4 grid, so no font is needed here either.

Usage: py -3 tools/gen_secret_runes.py
Needs Pillow. Writes into the Classic journal and the Cinematic and Neon packs.
"""
import random
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TARGETS = {
    "quests/src/main/resources/Common/UI/Custom/OpenQuests/Pages/Secret": "#8d9db5",
    "mods/cinematic/src/main/resources/Common/UI/Custom/Cinematic/Quests/Textures/Secret": "#8e9aab",
    "mods/neon/src/main/resources/Common/UI/Custom/Neon/Quests/Textures/Secret": "#93b4be",
}

# In interface pixels; the sheets are drawn at twice that, as @2x textures
CELL_WIDTH, HEIGHT, RUNES = 11, 18, 24
FRAMES, PER_ROW = 32, 4
# How many of the 32 frames a rune changes on: about every two seconds at 4 frames a second
CHANGES = 4
SCALE = 2
# Drawn larger then shrunk, for smooth strokes
OVERSAMPLE = 4

# Where each strip leaves a blank, so it reads as words
BLANKS = [{5, 14, 19}, {8, 12, 20}, {3, 10, 17}]

# Each rune as lines between points of a grid, x from 0 to 2 and y from 0 to 4
RUNES_STROKES = [
    [(0, 0, 0, 4), (0, 1, 2, 0), (0, 2, 2, 1)],
    [(0, 0, 0, 4), (0, 0, 2, 2), (2, 2, 2, 4)],
    [(0, 0, 0, 4), (0, 1, 2, 2), (2, 2, 0, 3)],
    [(0, 0, 0, 4), (0, 0, 2, 1), (0, 1, 2, 2)],
    [(0, 0, 0, 4), (0, 0, 2, 1), (2, 1, 0, 2), (0, 2, 2, 4)],
    [(2, 0, 0, 2), (0, 2, 2, 4)],
    [(0, 0, 2, 4), (2, 0, 0, 4)],
    [(0, 0, 0, 4), (0, 0, 2, 1), (2, 1, 0, 2)],
    [(0, 0, 0, 4), (2, 0, 2, 4), (0, 1, 2, 3)],
    [(1, 0, 1, 4), (0, 1, 2, 3)],
    [(1, 0, 1, 4)],
    [(1, 0, 1, 4), (1, 0, 2, 1), (1, 4, 0, 3)],
    [(1, 0, 1, 4), (1, 2, 0, 0), (1, 2, 2, 0)],
    [(2, 0, 0, 1), (0, 1, 2, 3), (2, 3, 0, 4)],
    [(1, 0, 1, 4), (1, 0, 0, 1), (1, 0, 2, 1)],
    [(1, 0, 0, 2), (1, 0, 2, 2), (0, 2, 1, 3), (2, 2, 1, 3), (1, 3, 0, 4), (1, 3, 2, 4)],
]


def track(rng: random.Random) -> list[int]:
    """The rune one cell shows on every frame, the last one leading back to the first."""
    changes = sorted(rng.sample(range(FRAMES), CHANGES))
    runes = rng.sample(range(len(RUNES_STROKES)), CHANGES)
    return [runes[sum(at <= frame for at in changes) % CHANGES] for frame in range(FRAMES)]


def sheet(seed: int, color: str) -> Image.Image:
    rng = random.Random(seed)
    tracks = [None if cell in BLANKS[seed] else track(rng) for cell in range(RUNES)]
    unit = SCALE * OVERSAMPLE
    width, rows = CELL_WIDTH * RUNES, FRAMES // PER_ROW
    ink = Image.new("L", (width * PER_ROW * unit, HEIGHT * rows * unit), 0)
    draw = ImageDraw.Draw(ink)

    for frame in range(FRAMES):
        left, top = frame % PER_ROW * width, frame // PER_ROW * HEIGHT
        for cell, shown in enumerate(tracks):
            if shown is None:
                continue
            for x1, y1, x2, y2 in RUNES_STROKES[shown[frame]]:
                points = [((left + cell * CELL_WIDTH + 2 + x * 3.5) * unit, (top + 3 + y * 3) * unit) for x, y in ((x1, y1), (x2, y2))]
                draw.line(points, fill=255, width=round(1.3 * unit))

    ink = ink.resize((ink.width // OVERSAMPLE, ink.height // OVERSAMPLE), Image.LANCZOS)
    image = Image.new("RGBA", ink.size, color)
    image.putalpha(ink)
    return image


if __name__ == "__main__":
    for folder, color in TARGETS.items():
        target = ROOT / folder
        target.mkdir(parents=True, exist_ok=True)
        for seed in range(len(BLANKS)):
            sheet(seed, color).save(target / f"Runes{seed + 1}@2x.png", optimize=True)
