---
title: Themes
description: Change the look of the journal, the tracker, dialogues, menu and settings.
---

OpenSeries mods share the same themes. Each screen picks its own, so you can mix them.

| Theme | Comes from |
| --- | --- |
| `Classic` | Included |
| `Cinematic` | [OpenSeries Cinematic Theme](https://www.curseforge.com/hytale/mods/openseries-cinematic-theme) |
| `Neon` | [OpenSeries Neon Theme](https://www.curseforge.com/hytale/mods/openseries-neon-theme) |

### Cinematic

![The quest tracker with the Cinematic theme, gold on a dark panel](../../../../../docs/images/theme-cinematic.png)

### Neon

![The quest tracker with the Neon theme, electric blue](../../../../../docs/images/theme-neon.png)

## Install a theme

1. Put the theme in `mods/` and restart the server.
2. Choose where to use it, in `/settings` or with a command:

| Screen | Command | In `/settings` |
| --- | --- | --- |
| Journal | `/otheme journal --theme=Neon` | **Quests > Themes** |
| Tracker | `/otheme hud --theme=Neon` | **Quests > Themes** |
| Dialogues | `/odialogues display default Neon` | **Dialogues** |
| Menu | | **Menu > Themes** |
| Settings | | **Settings screen > Themes** |

The choice is for the whole server. If you remove a theme, the screens that used it go back to `Classic` until you install it again.

## Make your own

[Your first theme](/tutorials/first-theme/) goes through it step by step.

A journal or tracker theme is a small JSON file and some `.ui` documents, without any code. It can replace a single line of the screen and keep the rest:

```json title="Server/OpenQuests/HudThemes/MyPack.json"
{
  "Display": "Classic",
  "Contract": 1,
  "Documents": {
    "Row": "MyPack/Hud/QuestTrackerRow.ui"
  }
}
```

The [theme guide](https://github.com/MartelStudios/OpenSeries/blob/main/docs/themes.md) lists every document and the elements each one must keep. The [Cinematic theme](https://github.com/MartelStudios/OpenSeries/tree/main/mods/cinematic) is a complete example.
