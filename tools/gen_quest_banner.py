"""Generate the Cinematic quest outcome banner: fade sheets and both UI documents.

Hytale UI has no opacity, so the banner fades with sprites whose sheets hold the fade frame by frame,
and with text copies pre-tinted at rising alpha that OpenQuests shows one after the other.

Usage: py -3 tools/gen_quest_banner.py
Needs Pillow. Writes into mods/cinematic/src/main/resources/Common/UI/Custom/Cinematic/Quests/.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
CINEMATIC = ROOT / "mods/cinematic/src/main/resources/Common/UI/Custom/Cinematic"
SHARED = CINEMATIC / "Shared"
QUESTS = CINEMATIC / "Quests"
OUT_TEXTURES = QUESTS / "Textures/Banner"
OUT_HUD = QUESTS / "Hud"

# Layout at the 1080 reference scale, from the prototype (index.html, .banner)
WIDTH, HEIGHT = 900, 140
TOP_LINE, BOTTOM_LINE = 14, 100
TOP_RULE, BOTTOM_RULE = 340, 420
TOP_GEM, BOTTOM_GEM = 12, 10
INK = (5, 8, 12)

# 15 frames a second: 5 frames for the 300 ms fade in, 9 for the 600 ms fade out
FPS = 15
FADE_IN_FRAMES = 5
FADE_OUT_FRAMES = 9
PER_ROW = 3

TEXT_LEVELS = (0.25, 0.5, 0.75, 1.0)
KINDS = {
    # kind: (gem texture, title colour)
    "Successful": ("GemComplete@2x.png", "#f4d58a"),
    "Failed": ("GemFailed@2x.png", "#f1a7ac"),
    "Abandoned": ("GemAbandoned@2x.png", "#f3c08a"),
}
STATUS_COLOUR = "#8e9aab"


def smoothstep(value: float) -> float:
    value = min(1.0, max(0.0, value))
    return value * value * (3 - 2 * value)


def plate() -> Image.Image:
    """Dark radial veil and the two pairs of centred rules, without the gems."""
    image = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))

    # Radial falloff reaching zero on every edge, so the sprite has no visible border
    veil = Image.new("L", (WIDTH, HEIGHT), 0)
    cx, cy = (WIDTH - 1) / 2, (HEIGHT - 1) / 2
    veil.putdata([
        round(255 * 0.72 * smoothstep(1 - ((x - cx) / cx) ** 2 - ((y - cy) / cy) ** 2))
        for y in range(HEIGHT) for x in range(WIDTH)
    ])
    image.paste(Image.new("RGBA", (WIDTH, HEIGHT), INK + (255,)), (0, 0), veil)

    rule = Image.open(SHARED / "RuleCentered@2x.png").convert("RGBA")
    for y, length, gem in ((TOP_LINE, TOP_RULE, TOP_GEM), (BOTTOM_LINE, BOTTOM_RULE, BOTTOM_GEM)):
        scaled = rule.resize((length, 2), Image.LANCZOS)
        centre = WIDTH // 2
        image.alpha_composite(scaled, (centre - gem // 2 - length, y - 1))
        image.alpha_composite(scaled, (centre + gem // 2 + (gem % 2), y - 1))
    return image


def gems(texture: str) -> Image.Image:
    """The two gems of one outcome, where the rules leave room for them."""
    image = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    source = Image.open(QUESTS / "Textures" / texture).convert("RGBA")
    for y, size in ((TOP_LINE, TOP_GEM), (BOTTOM_LINE, BOTTOM_GEM)):
        image.alpha_composite(source.resize((size, size), Image.LANCZOS), (WIDTH // 2 - size // 2, y - size // 2))
    return image


def faded(image: Image.Image, alpha: float) -> Image.Image:
    result = image.copy()
    result.putalpha(result.getchannel("A").point(lambda value: round(value * alpha)))
    return result


def sheet(image: Image.Image, alphas: list) -> Image.Image:
    rows = (len(alphas) + PER_ROW - 1) // PER_ROW
    result = Image.new("RGBA", (WIDTH * PER_ROW, HEIGHT * rows), (0, 0, 0, 0))
    for index, alpha in enumerate(alphas):
        result.alpha_composite(faded(image, alpha), ((index % PER_ROW) * WIDTH, (index // PER_ROW) * HEIGHT))
    return result


def fade_in_alphas() -> list:
    return [(frame + 1) / FADE_IN_FRAMES for frame in range(FADE_IN_FRAMES)]


def fade_out_alphas() -> list:
    return [1 - (frame + 1) / FADE_OUT_FRAMES for frame in range(FADE_OUT_FRAMES)]


def tint(colour: str, alpha: float) -> str:
    return colour if alpha >= 1 else f"{colour}({alpha:g})"


def sprite(name: str, texture: str, count: int) -> str:
    return f"""    Sprite #{name} {{
      Anchor: (Top: 0, Width: {WIDTH}, Height: {HEIGHT});
      TexturePath: "{texture}";
      Frame: (Width: {WIDTH}, Height: {HEIGHT}, PerRow: {PER_ROW}, Count: {count});
      FramesPerSecond: {FPS};
      RepeatCount: 1;
      KeepLastFrame: true;
    }}
"""


def text_levels(colour: str) -> str:
    blocks = []
    for level, alpha in enumerate(TEXT_LEVELS, start=1):
        blocks.append(f"""    Group #Text{level} {{
      Anchor: (Top: 0, Width: {WIDTH}, Height: {HEIGHT});
      Visible: false;

      Label #Status{level} {{
        Anchor: (Top: 24, Left: 120, Right: 120, Height: 18);
        Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, LetterSpacing: 2.5, HorizontalAlignment: Center, VerticalAlignment: Center, TextColor: {tint(STATUS_COLOUR, alpha)});
        Text: "";
      }}

      Label #Title{level} {{
        Anchor: (Top: 44, Left: 90, Right: 90, Height: 44);
        Style: (FontName: "Secondary", FontSize: 34, RenderBold: true, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 20, TextColor: {tint(colour, alpha)}, OutlineColor: {tint("#05080c", alpha * 0.8)});
        Text: "";
      }}

      Label #Subtitle{level} {{
        Anchor: (Top: 110, Left: 120, Right: 120, Height: 18);
        Style: (FontSize: 13, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10, TextColor: {tint("#ece2c8", alpha)});
        Text: "";
      }}
    }}
""")
    return "\n".join(blocks)


def document(phase: str, frames: int, comment: str) -> str:
    kinds = []
    for kind, (_, colour) in KINDS.items():
        kinds.append(f"""  Group #{kind} {{
    Anchor: (Top: 0, Width: {WIDTH}, Height: {HEIGHT});
    Visible: false;

{sprite(kind + "Gems", f"../Textures/Banner/Gems{kind}_{phase}.png", frames)}
{text_levels(colour)}  }}
""")
    return f"""// Generated by tools/gen_quest_banner.py: {comment}
// OpenQuests shows the group of the outcome and steps its #Text1..4 copies, tinted from faint to opaque.
Group #QuestBanner {{
  Anchor: (Top: 110, Width: {WIDTH}, Height: {HEIGHT});

{sprite("Plate", f"../Textures/Banner/Plate_{phase}.png", frames)}
{chr(10).join(kinds)}}}
"""


def main() -> None:
    OUT_TEXTURES.mkdir(parents=True, exist_ok=True)
    layers = {"Plate": plate()}
    for kind, (texture, _) in KINDS.items():
        layers["Gems" + kind] = gems(texture)

    for name, image in layers.items():
        sheet(image, fade_in_alphas()).save(OUT_TEXTURES / f"{name}_FadeIn.png", optimize=True)
        sheet(image, fade_out_alphas()).save(OUT_TEXTURES / f"{name}_FadeOut.png", optimize=True)

    (OUT_HUD / "QuestBanner.ui").write_text(document("FadeIn", FADE_IN_FRAMES, "the quest outcome banner, fading in then held."), encoding="utf-8")
    (OUT_HUD / "QuestBannerOut.ui").write_text(document("FadeOut", FADE_OUT_FRAMES, "the quest outcome banner, fading out."), encoding="utf-8")


if __name__ == "__main__":
    main()
