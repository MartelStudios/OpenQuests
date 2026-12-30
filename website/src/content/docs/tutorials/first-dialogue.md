---
title: Your first character
description: Give an NPC a name and something to say, then let it hand out a quest.
---

You will turn a Kweebec into Moss, a villager who greets players, then gives them a quest. No code, only files.

You need [OpenDialogues](/opendialogues/writing-dialogues/#installation), [OpenQuests Dialogues](/openquests-dialogues/overview/) and the pack from [Your first quest](/start-here/first-quest/).

## 1. Write what Moss says

```json title="Server/OpenDialogues/Dialogues/MyPack_MossHello.json"
{
  "Character": "MyPack_Moss",
  "UseSourceCharacter": true,
  "Pages": [{ "Text": "mypack.dialogue.moss.hello" }],
  "Responses": [
    {
      "Id": "Accept",
      "Text": "mypack.dialogue.moss.accept",
      "Actions": [
        {
          "Type": "AssignQuest",
          "Assignment": {
            "Source": { "Type": "OnDemand" },
            "QuestAssetIds": ["MyPack_FirstSticks"]
          }
        },
        { "Type": "Close" }
      ]
    },
    {
      "Text": "mypack.dialogue.moss.later",
      "Actions": [{ "Type": "Close" }]
    }
  ]
}
```

Add the texts to the language file of your pack:

```ini title="Server/Languages/en-US/mypack.lang"
character.moss.name=Moss
dialogue.moss.hello=The nights are getting cold. Could you find me some sticks?
dialogue.moss.accept=Of course.
dialogue.moss.later=Maybe later.
```

## 2. Create the character

```json title="Server/OpenDialogues/Characters/MyPack_Moss.json"
{
  "Name": "mypack.character.moss.name",
  "Traits": [
    { "Type": "Dialogue", "Dialogue": { "Dialogue": "MyPack_MossHello" } }
  ]
}
```

## 3. Try it

Moss now gives the quest, so delete `MyPack_Welcome.json`, the assignment that handed it to everyone. Restart the server, join, then:

1. Spawn a Kweebec with `/npc spawn Kweebec_Sapling`.
2. Look at it and type `/ocharacters assign MyPack_Moss`. You need to be an admin.
3. Press **F** to talk to it, and accept.

The quest appears. If you already received it, [remove it first](/openquests/commands/#quests) with `/oquest abandon MyPack_FirstSticks`.

## 4. Say something else afterwards

Moss repeats the same words forever. A [router](/opendialogues/routers/) fixes that:

```json title="Server/OpenDialogues/Routers/MyPack_Moss.json"
{
  "Selector": {
    "Type": "Sequence",
    "Routes": [
      {
        "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_FirstSticks", "States": ["Successful"] },
        "Then": { "Dialogue": "MyPack_MossThanks" }
      },
      {
        "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_FirstSticks", "States": ["InProgress"] },
        "Then": { "Dialogue": "MyPack_MossWaiting" }
      }
    ],
    "Default": { "Dialogue": "MyPack_MossHello" }
  }
}
```

Write `MyPack_MossThanks` and `MyPack_MossWaiting` like the first dialogue, then make the character use the router:

```json title="Server/OpenDialogues/Characters/MyPack_Moss.json"
{
  "Name": "mypack.character.moss.name",
  "Traits": [
    { "Type": "Dialogue", "Dialogue": { "Router": "MyPack_Moss" } }
  ]
}
```

## 5. Let the world choose Moss

So far you chose the NPC by hand. A [distribution](/opendialogues/characters/#2-the-distribution) picks it for you, here one Kweebec sapling in ten:

```json title="Server/OpenDialogues/CharacterDistributions/MyPack_Moss.json"
{
  "Filters": [{ "Type": "Role", "Roles": ["Kweebec_Sapling"] }],
  "Characters": [
    { "Character": "MyPack_Moss", "Weight": 1 },
    { "Weight": 9 }
  ]
}
```

To keep a single Moss at a time, add `"Uniqueness": "Alive"` to the character.

## Next steps

- Ask players to [bring something to Moss](/openquests-dialogues/quest-types/#bring-something).
- Give Moss [a portrait and a place on the map](/opendialogues/characters/).
- Choose [how conversations look](/opendialogues/displays/).
