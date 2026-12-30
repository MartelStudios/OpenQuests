---
title: Your first theme
description: Change the colours of the quest tracker with two small files.
---

You will give the quest tracker your own colours. No code: a theme is one JSON file and one `.ui` document.

Start from the pack of [Your first quest](/start-here/first-quest/).

## 1. Write the colours

The tracker reads its colours from a document called `Common`. Yours starts from the original and changes three of them:

```text title="Common/UI/Custom/MyPack/Hud/TrackerCommon.ui"
$Classic = "../../OpenQuests/Hud/QuestTrackerCommon.ui";

// What this theme changes
@ColorQuestTitle = #7ee0a1;
@ColorQuestProgress = #eafff1;
@ColorQuestComplete = #6f8a78;

// What it keeps
@ColorQuestChildTitle = @ColorQuestTitle;
@ColorQuestUrgent = $Classic.@ColorQuestUrgent;
@TimerBarUrgent = "../../OpenQuests/Hud/TimerBarFillUrgent.png";
@ChildTitleStyle = $Classic.@ChildTitleStyle;
@PanelBackgroundLeft = $Classic.@PanelBackgroundLeft;
@PanelBackgroundRight = $Classic.@PanelBackgroundRight;
```

| Name | Colours |
| --- | --- |
| `ColorQuestTitle` | The title of a running quest |
| `ColorQuestProgress` | Its counter |
| `ColorQuestComplete` | A finished line |
| `ColorQuestChildTitle` | The steps under a quest |
| `ColorQuestUrgent` | The clock when time is almost out |

:::caution
Keep all nine names, even those you do not change. If one is missing, the game cannot draw the tracker.
:::

## 2. Declare the theme

```json title="Server/OpenQuests/HudThemes/MyPack_Moss.json"
{
  "Display": "Classic",
  "Contract": 1,
  "Documents": {
    "Common": "MyPack/Hud/TrackerCommon.ui"
  }
}
```

The path starts from `Common/UI/Custom/`. The name of the JSON file is the name of the theme.

## 3. Try it

Restart the server, then:

```text
/otheme hud --theme=MyPack_Moss
```

The tracker is redrawn at once. `/otheme hud --theme=Classic` goes back to the original.

If the look does not change, the log says why: the theme was refused and `Classic` is used instead.

## 4. Go further

`Documents` can replace each part of the tracker, one at a time:

| Key | Draws |
| --- | --- |
| `Hud` | The panel |
| `Row` | One quest |
| `Group` | A quest with steps |
| `Separator` | The **OR** line |
| `Common` | The colours above |

To change the shape of a line, copy the original document of [OpenQuests](https://github.com/MartelStudios/OpenQuests/tree/main/quests/src/main/resources/Common/UI/Custom/OpenQuests/Hud) into your pack and edit it. Two rules:

- **Keep the named elements**, such as `#Title`. OpenQuests fills them by name.
- **Fix the paths.** They start from the file itself, so `QuestTrackerCommon.ui` becomes `../../OpenQuests/Hud/QuestTrackerCommon.ui`.

The journal works the same way, in `Server/OpenQuests/JournalThemes/`. The [theme guide](https://github.com/MartelStudios/OpenQuests/blob/main/docs/themes.md) lists every document and its elements, for both.
