# Quest UI themes

A server picks the look of the quest journal and of the quest tracker (HUD) separately. A look is a
**theme**: a small asset that dresses one **display**, the Java code that organizes the screen.
Packs add themes with JSON and `.ui` documents only, no Java. OpenQuests ships `Classic`; the
`Cinematic` look comes with the separate OpenSeries Cinematic Theme pack, installed beside OpenQuests.

## Choosing a theme

```
/otheme journal                    shows the journal theme and the available ones
/otheme journal --theme=Cinematic  switches the journal theme
/otheme hud --theme=Cinematic      switches the tracker theme
```

The choice is saved in `themes.json` in the OpenQuests data directory:

```json
{ "Journal": "Classic", "Hud": "Classic" }
```

The tracker redraws at once; the journal changes the next time it opens. A theme that cannot be
drawn (its pack was removed, it names a display that is not registered, or it was written for
another contract) is replaced by `Classic` with one warning in the log, and the saved choice is
kept so reinstalling the pack brings it back.

### One theme for every mod

The settings screen (`/osettings`, page Themes > All mods) shows a card per installed theme, with a check
per mod it dresses and an All check. Checking one writes that mod's own setting at once, for the whole
server; unchecking it goes back to the default, and
Reset does so for every mod. The page of each mod edits the same settings.

A pack gets its card by adding two entries to its OpenSettings theme, `Server/OpenSettings/Themes/<Id>.json`:

```json
{
  "Contract": 1,
  "Image": "Icons/MyPack/Theme.png",
  "Applies": {
    "openquests:theme.journal": "MyTheme",
    "openquests:theme.hud": "MyTheme",
    "opendialogues:display.default": "MyTheme",
    "openmenu:theme": "MyTheme",
    "opensettings:theme": "MyTheme"
  },
  "Documents": {}
}
```

- `Image`: the preview, a path under `Common/`, drawn at 232 by 130.
- `Applies`: the value to give each server setting, by setting id. Any mod works, as long as it shows the
  setting in OpenSettings as a choice. A mod that is not installed, or does not offer the value, gets no check.
- The OpenDialogues setting is its default display: rules set for a dialogue, a tag or a pack still win over it.
- `Documents`: what the theme replaces of the settings screen itself. Declare `opensettings:theme` in
  `Applies` with it, or nothing offers that look. The cards are drawn from the `Cards`, `Card` and `CardCheck` documents.

The cards are a component any mod can put on its own page, dressed by the server's theme like the others:

```java
page.cards(player -> List.of(
    new Card(Message.translation("mymod.kit.knight"), "Icons/MyMod/Knight.png", List.of(
        Check.of(Message.translation("mymod.kit.use"), KIT, "knight"),
        Check.toggle(Message.translation("mymod.kit.cape"), KNIGHT_CAPE)), false)));
```

A check gives one setting one value and shows whether the setting holds it. OpenSettings draws, stores and resets it, for
the player or for the server depending on who may open the page. Checks sharing a setting exclude each other, even on
different cards. The last argument adds the All check.

## Writing a theme

Journal themes go in `Server/OpenQuests/JournalThemes/<Id>.json`, tracker themes in
`Server/OpenQuests/HudThemes/<Id>.json`. A journal and a tracker theme may share an id.

```json
{
  "Display": "Classic",
  "Contract": 1,
  "Documents": {
    "Row": "MyPack/Hud/QuestTrackerRow.ui"
  }
}
```

- `Display` (required): the display the theme dresses. OpenQuests ships `Classic` for both screens.
- `Contract` (required): the version of the display's element names the theme was written for.
  `Classic` is at `1`.
- `Documents`: the documents the theme replaces, by key. A key left out keeps the display's own
  document, so a theme can replace a single line. An unknown key is ignored with a warning.

Put the `.ui` files under `Common/UI/Custom/`, in a folder named after your pack, for example `Common/UI/Custom/MyPack/`.
Imports and texture paths inside a `.ui` file are relative to that file: a copy of a Classic document must fix both,
for example `$Rows = "../../OpenQuests/Hud/QuestTrackerCommon.ui";` and `"../../OpenQuests/Hud/TimerBarFill.png"` from `MyPack/Hud/` to keep using the Classic files.

### The contract

The display fills elements by name. A replacement document must keep the named elements of the
Classic document it replaces (it may add others, and lay them out freely). The tables list them.

A quest type that gives its own document through `QuestPageRenderer.documentFor` still draws that
document under any theme. Such a document only owes the base elements of a row: `#Header`, `#Icon`,
`#Title`, `#Status`, `#Toggle`, `#Summary`, `#Lore` and the sections it fills. The per-state styles,
`#ToggleBox`, `#TitleLine` and `#TrackedBar` are the theme's own dressing, written only on the
theme's `Row`. In the tracker the step style is the theme's own too. Every tracker line owes the four
icons `#IconDefault`, `#IconComplete`, `#IconFailed` and `#IconAbandoned`; a look with no mark of
its own for abandoned quests gives `#IconAbandoned` the same image as `#IconFailed`.

#### Journal (`Classic`, contract 1)

| Key | Classic document | Named elements |
|---|---|---|
| `Page` | `OpenQuests/Pages/QuestPage.ui` | #Body, #Breadcrumb, #ChapterList, #Content, #Counts, #EditToggle, #Empty, #FilterEntries, #FilterLabel, #FilterMenu, #Graph, #GraphRow, #GraphScroll, #HeaderRow, #ListTools, #Main, #PageTitle, #QuestFilter, #QuestList, #SearchBox, #Tabs, #ViewIcon, #ViewToggle |
| `Tab` | `OpenQuests/Pages/QuestPageTab.ui` | #Tab, #Tabs |
| `TabOwed` | `OpenQuests/Pages/QuestPageTabOwed.ui` | #Count, #Label, #Tab |
| `Crumb` | `OpenQuests/Pages/QuestPageCrumb.ui` | #Crumb, #Here, #Link, #Separator |
| `CrumbMore` | `OpenQuests/Pages/QuestPageCrumbMore.ui` | #CrumbMore, #Here, #Separator |
| `Category` | `OpenQuests/Pages/QuestPageCategory.ui` | #Category, #Name |
| `ChapterGroup` | `OpenQuests/Pages/QuestPageChapterGroup.ui` | #ChapterList, #Fold, #Group, #Icon, #Name |
| `Chapter` | `OpenQuests/Pages/QuestPageChapter.ui` | #Chapter, #ChapterList, #Icon, #Name |
| `Row` | `OpenQuests/Pages/QuestPageRow.ui` | #Abandon, #Actions, #Claim, #Conditions, #ConditionsHeader, #ConditionsSection, #Description, #Details, #Header, #Icon, #Lore, #Objectives, #ObjectivesHeader, #Progress, #QuestList, #QuestPageRow, #Rewards, #RewardsHeader, #Status, #Summary, #Title, #TitleLine, #Toggle, #ToggleBox, #Track, #TrackedBar |
| `LineRow` | `OpenQuests/Pages/QuestPageLineRow.ui` | #Icon, #IconSlot, #Label, #LineRow, #Value |
| `QuestLine` | `OpenQuests/Pages/QuestPageQuestLine.ui` | #Icon, #IconSlot, #Link, #QuestLine, #Value |
| `ItemLine` | `OpenQuests/Pages/QuestPageItemLine.ui` | #Icon, #ItemLine, #Label, #Value |
| `ImageLine` | `OpenQuests/Pages/QuestPageImageLine.ui` | #Icon, #ImageLine, #Label, #Value |
| `ConditionLine` | `OpenQuests/Pages/QuestPageConditionLine.ui` | #Icon, #IconSlot, #Label, #LineRow, #Value |
| `RequirementLine` | `OpenQuests/Pages/QuestPageRequirementLine.ui` | #After, #Before, #Icon, #IconSlot, #Link, #RequirementLine |
| `FilterEntry` | `OpenQuests/Pages/QuestPageFilterEntry.ui` | #FilterEntry, #Gem, #Label |
| `Common` | `OpenQuests/Pages/QuestPageCommon.ui` |  |
| `Separator` | `OpenQuests/Pages/QuestPageSeparator.ui` | #Label, #Separator |
| `GraphNode` | `OpenQuests/Pages/QuestPageGraphNode.ui` | #Graph, #Halo, #Icon, #Mark, #Name, #Node, #Tint |
| `GraphNodeSecret` | `OpenQuests/Pages/QuestPageGraphNodeSecret.ui` | #Halo, #Mark, #Name, #Node, #Tint |
| `SecretLines` | `OpenQuests/Pages/QuestPageSecretLines.ui` | #SecretLines |
| `GraphLine` | `OpenQuests/Pages/QuestPageGraphLine.ui` | #Line |
| `GraphArrow` | `OpenQuests/Pages/QuestPageGraphArrow.ui` | #Arrow |
| `GraphCell` | `OpenQuests/Pages/QuestPageGraphCell.ui` | #Cell, #Coordinates |
| `ChoicePage` | `OpenQuests/Pages/ChoiceRewardPage.ui` | #ChoicesLeft, #Content, #HeaderRow, #Options, #PageTitle |
| `ChoiceOption` | `OpenQuests/Pages/ChoiceRewardOption.ui` | #ChoiceRewardOption, #Choose, #Count, #Options, #Preview |
| `MapButton` | `OpenQuests/Pages/MapButton.ui` | #JournalButton |

`MapButton` is the button opening the journal from the world map. Hytale gives it 300 x 44 pixels; nothing outside
them can be clicked. An admin turns the button off on the Map page of `/settings`, and it steps aside for Hytale's own
buttons there (leaving a portal) and for other mods'. Draw it with plain colours or the game's own
textures: a pack's textures show as red crosses there (seen on 0.8.0-pre.8).

The list filter is a `Button #QuestFilter` holding `#FilterLabel`. It opens `#FilterMenu`, which the journal fills
with one `FilterEntry` per filter in `#FilterEntries`. The client has no anchoring to another element, so the
`Page` document places `#FilterMenu` itself, right under `#QuestFilter`: a theme that moves the header moves the menu too.

`GraphNodeSecret` is the tile of a quest still a secret, drawn with its own question mark. `SecretLines` stands in for
each section such a quest hides; `tools/gen_secret_runes.py` draws its animated runes.

A row shows its fold both ways: `#Toggle` gets `+` or `-`, `#ToggleBox` gets `ToggleOpen` or `ToggleClosed`. A theme
hides the one it does not draw.

The journal only shows and hides a row's `#ObjectivesHeader`, `#ConditionsSection` and `#RewardsHeader`:
the words of the section headers are the document's own, so a header may be a group holding a label and a rule.

The Classic `Page` and `ChoicePage` take their `#CloseButton` from the client's decorated window. A replacement
that draws no such window declares a `Button #CloseButton` itself: the page closes on it.

The `Common` document also holds named values the journal reads: `StripeBackground`,
`TrackedRowBackground`, `QuestIconDefault`, `QuestIconComplete`, `QuestIconFailed`,
`QuestIconAbandoned`, `QuestIconLocked`, `QuestIconLost`, `QuestIconNext`, `ViewListIcon`,
`ViewGraphIcon`, `ToggleOpen`, `ToggleClosed` (drawn behind a row's `#ToggleBox`), `ChapterOpenStyle`, `ChapterOpenLabelStyle`, `GraphTintNone`, `GraphTintNext`,
`GraphTintPrevious`, `GraphTintSelected`, `GraphArrowRight`, `GraphArrowLeft`, `GraphArrowDown`,
`GraphArrowUp`, the links of the graph `GraphLineIdle`, `GraphLineSuccessful`, `GraphLineFailed`,
`GraphLineAbandoned`, `GraphLineNext`, `GraphLinePrevious` (drawn at the joins), each with a `Horizontal` and a `Vertical` variant for the straight pieces, and per quest state (`InProgress`,
`Successful`, `Failed`, `Abandoned`, `Locked`, `Lost`) the style of a row's header `RowHeader<State>`,
its status word `RowStatus<State>`, the background of that word `RowStatusBackground<State>` and its title `RowTitle<State>`, plus `RowTitleTracked` for the
tracked quest and `TrackedTitleBackground` behind its title line. For the filter menu it holds the gem of each entry, `FilterIconAll`, `FilterIconActive`,
`FilterIconDone`, `FilterIconSuccessful`, `FilterIconFailed`, `FilterIconAbandoned`, `FilterIconLocked`, and the
label style of the chosen entry, `FilterEntrySelectedStyle`.

`Common` is all or nothing. A theme that leaves it out keeps Classic's, but a theme replacing it must define every
name above: the client cannot fall back on Classic for a single name, and the journal fails to draw. The full list
is `JournalDocuments.commonNames()` (and `HudDocuments.COMMON_NAMES` for the tracker); `ThemeCommonTest` checks
the themes shipped here against it, and a pack can run the same check.

#### Tracker (`Classic`, contract 1)

| Key | Classic document | Named elements |
|---|---|---|
| `Hud` | `OpenQuests/Hud/QuestTrackerHud.ui` | #QuestList, #QuestTrackerPanel, #QuestTrackerParent, #QuestTrackerViewport |
| `Row` | `OpenQuests/Hud/QuestTrackerRow.ui` | #Description, #Header, #IconAbandoned, #IconComplete, #IconDefault, #IconFailed, #Progress, #QuestRow, #Timer, #TimerBar, #TimerText, #TimerTrack, #Title |
| `Group` | `OpenQuests/Hud/QuestTrackerGroup.ui` | #Description, #Header, #IconAbandoned, #IconComplete, #IconDefault, #IconFailed, #Progress, #QuestGroup, #SubList, #Timer, #TimerBar, #TimerText, #TimerTrack, #Title |
| `Separator` | `OpenQuests/Hud/QuestTrackerSeparator.ui` | #Label, #Separator |
| `Common` | `OpenQuests/Hud/QuestTrackerCommon.ui` |  |

The tracker's `Common` holds the colours a line takes: `ColorQuestTitle`, `ColorQuestProgress`,
`ColorQuestComplete`, and for a timed quest in its last tenth the
clock's colour `ColorQuestUrgent` and the bar's texture `TimerBarUrgent`, and for the steps under a group `ColorQuestChildTitle` and the label style
`ChildTitleStyle`. It also holds the panel's background for each side the tracker may hang from,
`PanelBackgroundLeft` and `PanelBackgroundRight`, which the tracker sets on `#QuestTrackerPanel`.

### Quest banner

A tracker theme may also give the banner a quest ends on. Without one, the server shows the native
title, as Classic does. Add a `Banner` entry beside `Documents`:

```json
"Banner": {
  "In": "MyPack/Hud/QuestBanner.ui",
  "Out": "MyPack/Hud/QuestBannerOut.ui",
  "TextLevels": 4,
  "FadeInMillis": 300,
  "HoldMillis": 3000,
  "FadeOutMillis": 600
}
```

- `In` (required): the document drawn while the banner fades in and holds.
- `Out` (required): the document drawn while it fades out, then the banner is removed.
- `TextLevels` (required, at least 1): how many copies of the text each outcome holds.
- `FadeInMillis`, `HoldMillis`, `FadeOutMillis`: the phases, 300, 3000 and 600 when left out.

Hytale UI has no opacity, so a banner fades in two ways. Its pictures are `Sprite` elements whose
sheet holds the fade frame by frame (`RepeatCount: 1`, `KeepLastFrame: true`): the client plays
them alone. Its text exists in `TextLevels` copies tinted from faint to opaque, and OpenQuests shows
one copy after the other, up over `FadeInMillis` in `In`, then down over `FadeOutMillis` in `Out`.
The sprites keep their own pace: make a sheet last as long as its phase (frames divided by
`FramesPerSecond`), or the pictures and the text fade apart. A `Banner` entry that cannot be drawn
leaves the native title, with one warning in the log naming what is wrong.

Both documents hold `#QuestBanner` and one group per outcome, `#Successful`, `#Failed` and
`#Abandoned`, hidden by default. OpenQuests shows the group of the outcome and, inside it, fills and
steps the text copies. Each group therefore holds, for every level `n` from 1 to `TextLevels`:

| Element | Role |
|---|---|
| `#Text{n}` | one copy of the text, hidden by default |
| `#Status{n}` | the outcome, such as "Quest completed" |
| `#Title{n}` | the quest's name |
| `#Subtitle{n}` | an extra line, hidden while there is none |

Everything else is free: pictures, layout, a colour per outcome. The Cinematic and Neon packs generate their
banners with `tools/gen_quest_banner.py` in the OpenSeries repository.

### Known limits

- A journal page already open keeps its theme until it closes.
- The look of a display is the theme's; what it does is the display's: a reward choice picks on one
  click under every theme, a two-step choice would be a display of its own.

## Worked example: the OpenSeries Cinematic Theme pack

`mods/cinematic` is a third-party theme pack as a server owner gets it: one jar, mod id
`OpenSeriesCinematicTheme`, holding the `Cinematic` journal and tracker themes of OpenQuests and the
`Cinematic` dialogue display of OpenDialogues. A server that does not want the look does not install
it, and its clients never download those textures.

- **No hard dependency.** OpenQuests and OpenDialogues are `OptionalDependencies` of its
  `manifest.json`, so either mod alone is enough and the optional one sets up first.
- **Quest themes are assets only.** `Server/OpenQuests/JournalThemes/Cinematic.json` and
  `HudThemes/Cinematic.json` point at documents under `Common/UI/Custom/Cinematic/Quests/`. The
  server loads a `Server/` folder only for an asset store some mod registered, so without OpenQuests
  these files are never read and log nothing. `Server/OpenSettings/Themes/Cinematic.json` does the
  same for the OpenSettings screen, with documents under `Common/UI/Custom/Cinematic/Settings/`,
  and `Server/OpenMenu/Themes/Cinematic.json` for the menu, under `Common/UI/Custom/Cinematic/Menu/`.
- **The dialogue display is Java.** `CinematicThemePlugin` asks `PluginManager.get().getPlugin(...)`
  whether OpenDialogues is loaded and enabled, and only then calls `CinematicDialogues.register()`,
  which registers a `PageDisplay` drawing `CinematicDialoguePage`, a `DialogueCustomPage` over the
  pack's own `.ui` files. The plugin class never names an OpenDialogues type, so a server without it
  never loads one.
- **Shared textures.** Images both looks draw (gems, backdrop, halo, rules) exist once, in
  `Common/UI/Custom/Cinematic/Shared/`.
  The animated runes of a secret quest are OpenQuests' own sheets, named by a relative path: every
  texture a pack ships takes room in the atlas the client shares between all mods.
- **Checks.** `ThemeCommonTest` runs the `Common` contract check above on the pack's themes, and
  `ThemeDocumentsTest` checks every document and texture path the pack names.
  `SettingsThemeContractTest` checks the settings theme against `SettingsDocuments`.

A dialogue naming `Cinematic` on a server without the pack opens in the default display, with a
warning in the log. A saved `/otheme` choice of `Cinematic` falls back to `Classic` the same way.

## For mod authors

Renderers ask the context for themed documents instead of fixed paths:
`context.document(JournalDocuments.ITEM_LINE)` in the journal, `context.document(HudDocuments.ROW)`
in the tracker. The `QuestPageRows` and `QuestHudRows` helpers already do. A new display implements
`JournalDisplay` or `HudDisplay` and registers through `OpenQuestsPlugin.get().getThemes()`.
