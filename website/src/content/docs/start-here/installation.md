---
title: Installation
description: Install OpenQuests on a Hytale server or in a single-player world.
---

OpenQuests needs Hytale 0.8 and three small libraries. They are all on CurseForge.

| Mod | Needed? | What it does |
| --- | --- | --- |
| [OpenQuests](https://www.curseforge.com/hytale/mods/openquests) | Yes | The quest system: journal, tracker, rewards. |
| [OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) | Yes | [Moves players](/opennavigation/getting-started/) between the pages of an interface. |
| [OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) | Yes | The in-game [settings screen](/interface/opensettings/). |
| [OpenNotifications](https://www.curseforge.com/hytale/mods/opennotifications) | Yes | Shows [banners one after the other](/interface/opennotifications/). |
| [OpenMenu](https://www.curseforge.com/hytale/mods/openmenu) | Optional | A [shared menu](/interface/openmenu/) with shortcuts to your mods. |

## On a server

1. Stop the server.
2. Download the four required mods and put the files in the server's `mods/` folder.
3. Start the server. It does not start if a required mod is missing, and the log names it.
4. Join, then press **J** or type `/ojournal`. The quest journal opens.

The journal is empty for now: OpenQuests is a library and ships no quest of its own.

## Get some quests

- **Play ready-made quests:** install [Adventure Quests](/integrations/adventure-quests/) and its dependencies.
- **Write your own:** follow [Your first quest](/start-here/first-quest/).

## Go further

| To | Add |
| --- | --- |
| Let characters talk | [OpenDialogues](/opendialogues/writing-dialogues/) |
| Let them give quests | [OpenQuests Dialogues](/openquests-dialogues/overview/) |
| Change the look | [A theme](/interface/themes/) |
| Save quests in a database | [Saving quests](/server/storage/) |

## Updating

:::caution[Coming from version 5]
OpenQuests 6 replaces both OpenQuests 5 and OpenQuests Core. If you wrote your own quest pack, read [Moving to version 6](/server/updating-to-v6/) before you start the new version.
:::

When you update by hand, check the changelog for new required mods and add them first.
