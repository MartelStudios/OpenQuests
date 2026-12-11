# OpenSeries Cinematic Theme

🎬 **One look for your quests and your dialogues: gold on black.**

OpenSeries Cinematic Theme dresses the [OpenQuests](https://www.curseforge.com/hytale/mods/openquests) journal and tracker and the [OpenDialogues](https://www.curseforge.com/hytale/mods/opendialogues) dialogues in the same cinematic style. Install it with either mod or both: each part wakes only when its mod is there.

[![Discord](https://img.shields.io/badge/Discord-Join%20Server-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/vtgfpA9nPQ) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MartelStudios/OpenQuests)

***

## 🎨 Want a different theme?

Themes install side by side, and each screen can wear its own. Click a theme to open its page.

[![Neon Theme: neon blue over dark mist](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/neon-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-neon-theme)

***

## ✨ What is inside

💬 **The Cinematic dialogue.** The character's portrait, large, over a band darkening the bottom of the screen, and the answers on the right, lit by a gold band on hover.

📜 **The Cinematic journal.** A full-screen column over a strong fade, quests as band rows marked by state gems, a gold bar down the tracked quest, chapters and quest graphs framed in amber, secret quests as a question mark over runes, and reward choices as a page of their own.

🧭 **The Cinematic tracker.** Gold titles and state gems on a soft veil that still reads under a day sky.

⚙️ **The Cinematic settings.** The [OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) screen as a column over the same fade, mods and their pages as band rows, every mod's page dressed at once.

🪶 **Light on your server.** Only servers that want the look load its textures, and the images both looks share are stored once.

***

## 🛠️ Installing

Drop **OpenSeries Cinematic Theme** in `mods/` next to **OpenQuests** 6.0.0 or newer, **OpenDialogues** 4.0.0 or newer, **OpenSettings** 1.0.0 or newer, or any of them. Then pick the look:

| Command | Effect |
| --- | --- |
| <code>/otheme journal --theme=Cinematic</code> | Dresses the quest journal |
| <code>/otheme hud --theme=Cinematic</code> | Dresses the quest tracker |
| <code>/odialogues display default Cinematic</code> | Opens dialogues naming no display in the cinematic look |
| <code>/settings</code>, then Appearance | Dresses the settings screen |

Dialogues that name `Cinematic` use it as soon as the pack is installed. Remove the pack and everything goes back to the Classic journal and tracker and to the default dialogue panel.

***

## 💻 For modders

This pack is the worked example of a theme pack for OpenQuests and OpenDialogues: quest themes as JSON and `.ui` files only, a dialogue display in a few lines of Java, and both behind optional dependencies. See [docs/themes.md](https://github.com/MartelStudios/OpenQuests/blob/main/docs/themes.md) and the [source](https://github.com/MartelStudios/OpenQuests/tree/main/mods/cinematic).
