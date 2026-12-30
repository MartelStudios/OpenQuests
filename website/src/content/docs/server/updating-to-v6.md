---
title: Moving to version 6
description: Update a server and its quest packs from OpenQuests 5 to 6.
---

Version 6 changes how quests are handed out. Quest packs written for version 5 must be converted before the first start.

:::note
If you only use packs downloaded from CurseForge, install their latest versions and go straight to [Update the server](#update-the-server).
:::

## Convert your packs

A script does it. It needs [Node.js](https://nodejs.org) 18 or later.

1. Copy your pack somewhere safe.
2. Download the [OpenQuests repository](https://github.com/MartelStudios/OpenQuests) and open a terminal in it.
3. Run the script on your pack:

```text
node tools/migrate-v6/migrate-v6.mjs path/to/MyPack
```

It lists the files it changed and leaves the rest untouched. Running it twice does no harm.

It stops if a quest is written directly inside a dialogue or a `GrantQuest` reward. Move that quest to its own file, and run it again.

## What changes in the files

| Version 5 | Version 6 |
| --- | --- |
| `Trigger` | [`Source`](/openquests/assignments/#when-source) |
| `PlayerConnect`, `PlayerEnterWorld` | `Connect`, `EnterWorld` |
| `Repeat` | [`Policy`](/openquests/assignments/#how-often-policy) |
| `Quest` in `AssignQuest` | [`Assignment`](/openquests-dialogues/actions-and-conditions/#give-a-quest) |
| `QuestAssetIds` in `GrantQuest` | [`Assignment`](/openquests/rewards/#open-another-quest) |
| `Shared` in `GrantQuest` | The `Chain` scope |

## Update the server

1. **Back up** the universe, and the database if you use one.
2. Remove OpenQuests Core from `mods/`: it is now part of OpenQuests.
3. Install OpenQuests 6 and its [required mods](/start-here/installation/).
4. Install **every** quest pack, converted or updated. This matters: a pack missing from the first start may hand its quests out again later.
5. Start the server.

The first start converts the saved data. With files, it first copies them to a folder ending in `-v5-backup`. It does not copy a database.

If a pack is still in version 5, the server stops and names what to convert. Nothing is changed in that case.

Your `config.json` is copied from the old `MartelStudios_OpenQuestsCore` folder by itself.

## For Java mods

Depend on `MartelStudios:OpenQuests` instead of `MartelStudios:OpenQuestsCore`. Several classes were renamed or removed: the [technical guide](https://github.com/MartelStudios/OpenQuests/blob/main/docs/migration-v6.md#java-api) lists them all.
