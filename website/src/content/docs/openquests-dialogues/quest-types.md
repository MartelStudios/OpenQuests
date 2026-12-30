---
title: Dialogue quest types
description: Ask players to talk to a character, bring them items or stay near them.
---

These add to the [quest types of OpenQuests](/openquests/quest-types/), and work as steps of a [composite](/openquests/composite-quests/) too.

## Talk to someone

`Dialogue` counts conversations, or a given answer:

```json
{
  "Type": "Dialogue",
  "Character": "MyPack_Seer",
  "Dialogue": "MyPack_SeerHello",
  "Answer": "AskMore",
  "TargetQuantity": 1
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Character` | Anyone | Who to talk to. |
| `Dialogue` | Any | Which dialogue counts. |
| `Answer` | None | The `Id` of an answer to pick, or its position. Without it, opening the dialogue is enough. |
| `UseHistory` | `false` | Also counts what was said before the quest. |
| `Target` | `Character` | See [Who to aim at](#who-to-aim-at). |

## Bring something

`Deliver` asks for items. While it runs, pressing **F** on the character opens the delivery:

```json
{
  "Type": "Deliver",
  "Character": "MyPack_Seer",
  "Items": [
    { "Item": { "ItemId": "Ingredient_Stick" }, "Quantity": 5 },
    { "Item": { "ResourceTypeId": "Flowers" }, "Quantity": 2 }
  ]
}
```

| Field | Default | Effect |
| --- | --- | --- |
| `Items` | Required | What to bring. `Item` is [any item](/openquests/quest-types/#naming-an-item-or-a-block), `Quantity` is 1 by default. |
| `Character` | None | Who receives it. Required unless `Target` says otherwise. |
| `Dialogue` | Generated | Your own dialogue or router for the delivery. |
| `Take` | `true` | When `false`, the player only shows the items and keeps them. |
| `Partial` | `true` | When `false`, everything is handed over at once. |

To write the delivery yourself, use the [`Deliver` action](/openquests-dialogues/actions-and-conditions/#actions) in an answer.

## Stay near a character

`NearCharacter` is a [constraint](/openquests/constraints/): any quest then counts only near a character, wherever they are.

```json
{
  "Type": "Jump",
  "TargetQuantity": 10,
  "Constraints": [
    { "Type": "NearCharacter", "Character": "MyPack_Seer", "Radius": 20 }
  ]
}
```

## Who to aim at

All three take `Target`:

| `Target` | Aims at |
| --- | --- |
| `Character` (default) | Any NPC with the character named in `Character` |
| `GiverCharacter` | Any NPC with the same character as the one who gave the quest |
| `GiverNpc` | The very NPC who gave the quest |

`GiverNpc` makes each villager live their own story with the player.

:::caution
A quest aimed at `GiverNpc` fails if that NPC dies or loses its character. One aimed at a character that is unique for the whole server fails if that character is lost for good.
:::

## On the map

The character shows on the map while the quest runs, and on the compass while it is tracked. The mark turns golden once the player can hand the quest in.
