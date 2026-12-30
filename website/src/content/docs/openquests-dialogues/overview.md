---
title: OpenQuests Dialogues
description: Connect quests and conversations, with a complete example.
---

[OpenQuests Dialogues](https://www.curseforge.com/hytale/mods/openquests-dialogues) is the bridge between OpenQuests and OpenDialogues. With it:

- characters **give quests** and notice how they went;
- quests ask players to **talk to someone** or **bring them something**;
- a floating `!` marks an NPC with a quest to give, and a `?` one waiting for the player.

![Grizzle's answers in the chat, while the tracker waits for the player to feed him](../../../../../docs/images/dialogue-chat.png)

## Installation

Put it in `mods/` with [OpenQuests](/start-here/installation/) and [OpenDialogues](/opendialogues/writing-dialogues/#installation).

## What it adds

| To | Adds |
| --- | --- |
| [Quest types](/openquests-dialogues/quest-types/) | `Dialogue`, `Deliver` |
| [Constraints](/openquests-dialogues/quest-types/#stay-near-a-character) | `NearCharacter` |
| [Answer actions](/openquests-dialogues/actions-and-conditions/#actions) | `AssignQuest`, `Deliver`, `SetQuestState` |
| [Dialogue conditions](/openquests-dialogues/actions-and-conditions/#conditions) | `RequiresQuest`, `QuestCooldown`, `Delivery` |

## A complete example

A seer asks for sticks, waits for them, then thanks the player. She is the character from [Characters](/opendialogues/characters/).

**The quest** asks for five sticks, brought to whoever gave it:

```json title="Server/OpenQuests/Quests/MyPack_SeerSticks.json"
{
  "Type": "Deliver",
  "TitleKey": "mypack.quest.seer-sticks.title",
  "Target": "GiverNpc",
  "Items": [
    { "Item": { "ItemId": "Ingredient_Stick" }, "Quantity": 5 }
  ],
  "AutoTrack": true
}
```

**The offer** gives the quest when the player accepts:

```json title="Server/OpenDialogues/Dialogues/MyPack_SeerOffer.json"
{
  "Character": "MyPack_Seer",
  "UseSourceCharacter": true,
  "Pages": [{ "Text": "mypack.dialogue.seer.offer" }],
  "Responses": [
    {
      "Id": "Accept",
      "Text": "mypack.dialogue.seer.accept",
      "Actions": [
        {
          "Type": "AssignQuest",
          "Assignment": {
            "Source": { "Type": "OnDemand" },
            "QuestAssetIds": ["MyPack_SeerSticks"]
          }
        },
        { "Type": "Close" }
      ]
    },
    {
      "Text": "mypack.dialogue.seer.later",
      "Actions": [{ "Type": "Close" }]
    }
  ]
}
```

**The router** offers the quest until it is done, then thanks the player:

```json title="Server/OpenDialogues/Routers/MyPack_Seer.json"
{
  "Selector": {
    "Type": "Sequence",
    "Routes": [
      {
        "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_SeerSticks", "States": ["Successful"] },
        "Then": { "Dialogue": "MyPack_SeerThanks" }
      }
    ],
    "Default": { "Dialogue": "MyPack_SeerOffer" }
  }
}
```

While the quest runs, pressing **F** on the seer opens the delivery by itself, so the router needs no route for it.

## The giver

A quest received in a conversation remembers the NPC who gave it. That NPC's name replaces `{giver}` in the [texts](/openquests/texts/#words-that-change), and follow-up quests keep it.

## Learn from a real pack

*The strange plush*, a chapter of [Adventure Quests](/integrations/adventure-quests/), uses all of this. Grizzle, in the pictures of these pages, comes from there.
