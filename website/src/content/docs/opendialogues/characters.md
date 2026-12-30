---
title: Characters
description: Turn the NPCs of the world into characters with a name, a portrait and something to say.
---

A **character** gives an NPC an identity: a name, a portrait, and a dialogue when the player presses **F**. OpenDialogues does not spawn NPCs. It gives characters to those the world already has.

You need two files: the character, and a **distribution** that says which NPCs can become it.

## 1. The character

```json title="Server/OpenDialogues/Characters/MyPack_Seer.json"
{
  "Epithet": "mypack.character.seer.epithet",
  "Uniqueness": "Alive",
  "Traits": [
    { "Type": "Dialogue", "Dialogue": { "Router": "MyPack_Seer" } },
    { "Type": "Name", "Names": "MyPack_SeerNames" }
  ]
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Name` | None | A fixed name, as a translation key. |
| `Epithet` | None | What follows the name, such as "Miner's plush". |
| `Portrait` | None | A picture shown in dialogues, under `Icons/`. |
| `Uniqueness` | `None` | `None`: any number of NPCs. `Alive`: one at a time, free again when it dies. `Forever`: only one, ever. |
| `Scope` | `World` | Counts uniqueness per `World`, or across the whole server with `Universe`. |
| `Traits` | None | What the character does. |

| Trait | Effect |
| --- | --- |
| `Dialogue` | Opens a dialogue or a [router](/opendialogues/routers/) when the player presses **F**. |
| `Name` | Draws a name for each NPC from the list `Names`. |
| `Epithet` | Draws an epithet from the list `Epithets`. |

### Lists of names

```json title="Server/OpenDialogues/TextLists/MyPack_SeerNames.json"
{ "Texts": ["Yselle", "Tavin", "mypack.name.old-one"] }
```

Entries are translation keys. One without a translation shows as it is, so you can write names plainly.

### On the map

| Field | Default | Effect |
| --- | --- | --- |
| `MapVisibility` | `WhenMet` | `WhenMet`: once the player talked to them or a quest leads to them. `Always`, or `Never`. |
| `MapIcon` | `Coordinate.png` | A picture under `UI/WorldMap/MapMarkers/`. |
| `CompassRange` | `0` | Shows them on the compass within that many blocks. |

## 2. The distribution

```json title="Server/OpenDialogues/CharacterDistributions/MyPack_Seer.json"
{
  "Filters": [
    { "Type": "Role", "Roles": ["Feran_Windwalker"] },
    { "Type": "World", "Worlds": ["instance-.*"], "Not": true }
  ],
  "Characters": [
    { "Character": "MyPack_Seer", "Weight": 1 },
    { "Weight": 13 }
  ]
}
```

Here, one Feran Windwalker out of fourteen becomes a seer, except in dungeons. The entry without a character is the chance to stay an ordinary NPC.

| Field | Default | Effect |
| --- | --- | --- |
| `Filters` | None | Every one must hold for the NPC. |
| `Characters` | None | The draw, by `Weight`. |
| `Priority` | `0` | The highest goes first when several distributions fit. |
| `OverrideInteraction` | `false` | When `true`, also takes NPCs that already react to **F**, such as merchants. |

| Filter | Holds when the NPC |
| --- | --- |
| `Role` | Has one of `Roles`. |
| `Group` | Belongs to one of the NPC groups `Groups`. |
| `World` | Is in a world whose name matches `Worlds`, as regular expressions. |
| `Zone`, `Biome` | Stands in one of `Zones` or `Biomes`. |
| `NearCharacter` | Is within `Radius` of an NPC with one of `Characters`. With `Not`, it keeps two of them apart. |
| `Unobstructed` | Has nothing in front of its face, such as tall grass. Good for NPCs that never move. |

Every filter accepts `"Not": true`.

NPCs draw their character once, as they enter the world, and keep it. After you change a distribution, [reset the characters](/opendialogues/commands/#characters) to test it.

:::caution
A character that is `Forever` and `Universe` is lost for good if its NPC dies or its world closes. Keep it in a world that stays.
:::

## Characters and quests

With OpenQuests Dialogues, quests can ask the player to [talk to a character or bring them items](/openquests-dialogues/quest-types/).
