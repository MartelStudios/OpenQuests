"""Generate the quest outcome banner of each theme pack: fade sheets and both UI documents.

Hytale UI has no opacity, so the banner fades with sprites whose sheets hold the fade frame by frame,
and with text copies pre-tinted at rising alpha that OpenQuests shows one after the other.

Usage: py -3 tools/gen_quest_banner.py
Needs Pillow. Writes into the Quests folder of the Cinematic and Neon packs.
"""
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parent.parent
# Layout at the 1080 reference scale, from the prototypes (index.html, .banner)
WIDTH, HEIGHT = 900, 140
TOP_LINE, BOTTOM_LINE = 14, 100
TOP_RULE, BOTTOM_RULE = 340, 420
TOP_GEM, BOTTOM_GEM = 12, 10

# 15 frames a second: 5 frames for the 300 ms fade in, 9 for the 600 ms fade out
FPS = 15
FADE_IN_FRAMES = 5
FADE_OUT_FRAMES = 9
PER_ROW = 3

# Every pixel here is taken from the interface atlas all the mods of a server share
VEIL_SHRINK = 4
MARGIN = 1

TEXT_LEVELS = (0.25, 0.5, 0.75, 1.0)


@dataclass(frozen=True)
class Theme:
    ui: Path
    ink: str
    # Opacity of the veil behind the texts, and how far it reaches above and below them
    veil: float
    bleed: int
    status: str
    subtitle: str
    outlined: bool
    # kind: (mark texture, tint of a white texture or None, title colour)
    kinds: dict

    @property
    def quests(self) -> Path:
        return self.ui / "Quests"

    @property
    def height(self) -> int:
        return HEIGHT + 2 * self.bleed


@dataclass(frozen=True)
class Layer:
    """One picture of the banner. Only its box is stored, so the sheets hold no empty pixels."""
    name: str
    # Drawn on the whole banner
    image: Image.Image
    box: tuple | None = None
    # How many times smaller the texture is than on screen, for a picture smooth enough to stretch
    shrink: int = 1

    @property
    def area(self) -> tuple:
        return self.box or (0, 0, *self.image.size)

    @property
    def texture(self) -> Image.Image:
        return self.image.crop(self.area).reduce(self.shrink)


THEMES = (
    Theme(
        ui=ROOT / "mods/cinematic/src/main/resources/Common/UI/Custom/Cinematic",
        ink="#05080c", veil=0.72, bleed=0, status="#8e9aab", subtitle="#ece2c8", outlined=True,
        kinds={
            "Successful": ("Quests/Textures/GemComplete@2x.png", None, "#f4d58a"),
            "Failed": ("Quests/Textures/GemFailed@2x.png", None, "#f1a7ac"),
            "Abandoned": ("Quests/Textures/GemAbandoned@2x.png", None, "#f3c08a"),
        },
    ),
    # A taller and denser veil: the lit windows of a street are brighter than any forest
    Theme(
        ui=ROOT / "mods/neon/src/main/resources/Common/UI/Custom/Neon",
        ink="#060b12", veil=0.9, bleed=50, status="#93b4be", subtitle="#eef6f8", outlined=False,
        kinds={
            "Successful": ("Shared/WindowCore@2x.png", "#5fe0a0", "#5cd6ff"),
            "Failed": ("Shared/WindowCore@2x.png", "#ff5a68", "#f1a7ac"),
            "Abandoned": ("Shared/WindowCore@2x.png", "#b98cff", "#d5bbff"),
        },
    ),
)


def smoothstep(value: float) -> float:
    value = min(1.0, max(0.0, value))
    return value * value * (3 - 2 * value)


def veil(theme: Theme) -> Image.Image:
    """Dark radial veil behind the texts."""
    image = Image.new("RGBA", (WIDTH, theme.height), (0, 0, 0, 0))

    # Radial falloff reaching zero on every edge, so the sprite has no visible border
    mask = Image.new("L", (WIDTH, theme.height), 0)
    cx, cy = (WIDTH - 1) / 2, (theme.height - 1) / 2
    mask.putdata([
        round(255 * theme.veil * smoothstep(1 - ((x - cx) / cx) ** 2 - ((y - cy) / cy) ** 2))
        for y in range(theme.height) for x in range(WIDTH)
    ])
    image.paste(Image.new("RGBA", (WIDTH, theme.height), theme.ink), (0, 0), mask)
    return image


def rules(theme: Theme) -> Image.Image:
    """The two pairs of centred rules, without the marks."""
    image = Image.new("RGBA", (WIDTH, theme.height), (0, 0, 0, 0))
    rule = Image.open(theme.ui / "Shared/RuleCentered@2x.png").convert("RGBA")
    for y, length, gem in ((TOP_LINE, TOP_RULE, TOP_GEM), (BOTTOM_LINE, BOTTOM_RULE, BOTTOM_GEM)):
        scaled = rule.resize((length, 2), Image.LANCZOS)
        centre = WIDTH // 2
        image.alpha_composite(scaled, (centre - gem // 2 - length, theme.bleed + y - 1))
        image.alpha_composite(scaled, (centre + gem // 2 + (gem % 2), theme.bleed + y - 1))
    return image


def marks(theme: Theme, texture: str, tint_colour: str | None) -> Image.Image:
    """The two marks of one outcome, where the rules leave room for them."""
    image = Image.new("RGBA", (WIDTH, theme.height), (0, 0, 0, 0))
    source = Image.open(theme.ui / texture).convert("RGBA")
    if tint_colour:
        source = ImageChops.multiply(source, Image.new("RGBA", source.size, tint_colour))
    for y, size in ((TOP_LINE, TOP_GEM), (BOTTOM_LINE, BOTTOM_GEM)):
        image.alpha_composite(source.resize((size, size), Image.LANCZOS), (WIDTH // 2 - size // 2, theme.bleed + y - size // 2))
    return image


def plate_layers(theme: Theme) -> list[Layer]:
    drawn = rules(theme)
    return [
        Layer("Veil", veil(theme), shrink=VEIL_SHRINK),
        *(Layer(name, drawn, around(theme, line, 2 * length + gem, 2))
          for name, line, length, gem in (("RuleTop", TOP_LINE, TOP_RULE, TOP_GEM), ("RuleBottom", BOTTOM_LINE, BOTTOM_RULE, BOTTOM_GEM))),
    ]


def marks_layer(theme: Theme, kind: str) -> Layer:
    texture, tint_colour, _ = theme.kinds[kind]
    middle = (TOP_LINE + BOTTOM_LINE) // 2
    return Layer("Gems" + kind, marks(theme, texture, tint_colour), around(theme, middle, TOP_GEM, BOTTOM_LINE - TOP_LINE + TOP_GEM))


def around(theme: Theme, line: int, width: int, height: int) -> tuple:
    """The box of that size centred on a line, with a clear margin so neighbouring frames never bleed in."""
    left, top = (WIDTH - width) // 2 - MARGIN, theme.bleed + line - height // 2 - MARGIN
    return left, top, left + width + 2 * MARGIN, top + height + 2 * MARGIN


def faded(image: Image.Image, alpha: float) -> Image.Image:
    result = image.copy()
    result.putalpha(result.getchannel("A").point(lambda value: round(value * alpha)))
    return result


def sheet(image: Image.Image, alphas: list) -> Image.Image:
    width, height = image.size
    rows = (len(alphas) + PER_ROW - 1) // PER_ROW
    result = Image.new("RGBA", (width * PER_ROW, height * rows), (0, 0, 0, 0))
    for index, alpha in enumerate(alphas):
        result.alpha_composite(faded(image, alpha), ((index % PER_ROW) * width, (index // PER_ROW) * height))
    return result


def fade_in_alphas() -> list:
    return [(frame + 1) / FADE_IN_FRAMES for frame in range(FADE_IN_FRAMES)]


def fade_out_alphas() -> list:
    return [1 - (frame + 1) / FADE_OUT_FRAMES for frame in range(FADE_OUT_FRAMES)]


def tint(colour: str, alpha: float) -> str:
    return colour if alpha >= 1 else f"{colour}({alpha:g})"


def sprite(layer: Layer, phase: str, count: int) -> str:
    left, top, right, bottom = layer.area
    width, height = layer.texture.size
    return f"""    Sprite #{layer.name} {{
      Anchor: (Top: {top}, Left: {left}, Width: {right - left}, Height: {bottom - top});
      TexturePath: "../Textures/Banner/{layer.name}_{phase}.png";
      Frame: (Width: {width}, Height: {height}, PerRow: {PER_ROW}, Count: {count});
      FramesPerSecond: {FPS};
      RepeatCount: 1;
      KeepLastFrame: true;
    }}
"""


def text_levels(theme: Theme, colour: str) -> str:
    blocks = []
    for level, alpha in enumerate(TEXT_LEVELS, start=1):
        outline = f", OutlineColor: {tint(theme.ink, alpha * 0.8)}" if theme.outlined else ""
        blocks.append(f"""    Group #Text{level} {{
      Anchor: (Top: 0, Width: {WIDTH}, Height: {theme.height});
      Visible: false;

      Label #Status{level} {{
        Anchor: (Top: {theme.bleed + 24}, Left: 120, Right: 120, Height: 18);
        Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, LetterSpacing: 2.5, HorizontalAlignment: Center, VerticalAlignment: Center, TextColor: {tint(theme.status, alpha)});
        Text: "";
      }}

      Label #Title{level} {{
        Anchor: (Top: {theme.bleed + 44}, Left: 90, Right: 90, Height: 44);
        Style: (FontName: "Secondary", FontSize: 34, RenderBold: true, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 20, TextColor: {tint(colour, alpha)}{outline});
        Text: "";
      }}

      Label #Subtitle{level} {{
        Anchor: (Top: {theme.bleed + 110}, Left: 120, Right: 120, Height: 18);
        Style: (FontSize: 13, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10, TextColor: {tint(theme.subtitle, alpha)});
        Text: "";
      }}
    }}
""")
    return "\n".join(blocks)


def document(theme: Theme, plate: list[Layer], gems: dict[str, Layer], phase: str, frames: int, comment: str) -> str:
    kinds = []
    for kind, (_, _, colour) in theme.kinds.items():
        kinds.append(f"""  Group #{kind} {{
    Anchor: (Top: 0, Width: {WIDTH}, Height: {theme.height});
    Visible: false;

{sprite(gems[kind], phase, frames)}
{text_levels(theme, colour)}  }}
""")
    return f"""// Generated by tools/gen_quest_banner.py: {comment}
// OpenQuests shows the group of the outcome and steps its #Text1..4 copies, tinted from faint to opaque.
Group #QuestBanner {{
  Anchor: (Top: {110 - theme.bleed}, Width: {WIDTH}, Height: {theme.height});

{"".join(sprite(layer, phase, frames) for layer in plate)}
{chr(10).join(kinds)}}}
"""


def generate(theme: Theme) -> None:
    textures = theme.quests / "Textures/Banner"
    textures.mkdir(parents=True, exist_ok=True)
    plate = plate_layers(theme)
    gems = {kind: marks_layer(theme, kind) for kind in theme.kinds}
    for layer in (*plate, *gems.values()):
        sheet(layer.texture, fade_in_alphas()).save(textures / f"{layer.name}_FadeIn.png", optimize=True)
        sheet(layer.texture, fade_out_alphas()).save(textures / f"{layer.name}_FadeOut.png", optimize=True)

    hud = theme.quests / "Hud"
    (hud / "QuestBanner.ui").write_text(document(theme, plate, gems, "FadeIn", FADE_IN_FRAMES, "the quest outcome banner, fading in then held."), encoding="utf-8")
    (hud / "QuestBannerOut.ui").write_text(document(theme, plate, gems, "FadeOut", FADE_OUT_FRAMES, "the quest outcome banner, fading out."), encoding="utf-8")


def main() -> None:
    for theme in THEMES:
        generate(theme)


if __name__ == "__main__":
    main()
