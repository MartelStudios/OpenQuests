---
title: Your first quest
description: Create a pack with one quest, give it to every player, and test it in game.
---

You will create a small pack with one quest: gather five sticks, get some bread. It takes four text files and no code.

This guide writes the files by hand so that you can see what each one does. Hytale's Asset Editor edits the same files with forms, and explains every field.

## 1. Create the pack

In the `mods/` folder of your server, create this structure:

```text
mods/
└── MyPack/
    ├── manifest.json
    └── Server/
        ├── Languages/
        │   └── en-US/
        │       └── mypack.lang
        └── OpenQuests/
            ├── Quests/
            │   └── MyPack_FirstSticks.json
            └── Assignments/
                └── MyPack_Welcome.json
```

`manifest.json` tells the server what the pack is and that it needs OpenQuests:

```json title="manifest.json"
{
  "Group": "MyName",
  "Name": "MyPack",
  "Version": "1.0.0",
  "Description": "My first quests",
  "ServerVersion": "^0.8.0",
  "Dependencies": {
    "MartelStudios:OpenQuests": "^6.0.0"
  },
  "IncludesAssetPack": true
}
```

## 2. Write the quest

```json title="Server/OpenQuests/Quests/MyPack_FirstSticks.json"
{
  "Type": "Gather",
  "TitleKey": "mypack.quest.first-sticks.title",
  "ShortDescriptionKey": "mypack.quest.first-sticks.short",
  "DescriptionKey": "mypack.quest.first-sticks.description",
  "ItemToGather": { "ItemId": "Ingredient_Stick" },
  "TargetQuantity": 5,
  "AutoTrack": true,
  "SuccessfulRewards": [
    { "Type": "Item", "ItemId": "Food_Bread", "Quantity": 3 }
  ]
}
```

- `Type` is the kind of objective. `Gather` asks the player to hold a number of items. See all the [quest types](/openquests/quest-types/).
- The three `...Key` fields point to the texts you write in the next step.
- `AutoTrack` puts the quest on the player's screen as soon as they get it.
- `SuccessfulRewards` is what the player can claim at the end.

The file name is the quest's **id**, here `MyPack_FirstSticks`. Start every id with the name of your pack, so that it never clashes with another one.

## 3. Write the texts

```ini title="Server/Languages/en-US/mypack.lang"
quest.first-sticks.title=A handful of sticks
quest.first-sticks.short=Gather 5 sticks
quest.first-sticks.description=Every shelter starts with a few branches.
```

The file name becomes the start of each key: `quest.first-sticks.title` in `mypack.lang` is `mypack.quest.first-sticks.title` in the quest.

## 4. Give it to players

A quest never says who gets it. An **assignment** does:

```json title="Server/OpenQuests/Assignments/MyPack_Welcome.json"
{
  "Source": { "Type": "Connect" },
  "QuestAssetIds": ["MyPack_FirstSticks"]
}
```

Each player now receives the quest once, the first time they connect. [Assignments](/openquests/assignments/) can also hand quests out in a dungeon, every week, or to a whole team.

## 5. Try it

1. Restart the server and join.
2. The quest shows in the tracker. Press **J** to see it in the journal.
3. Gather five sticks. A banner announces the end of the quest.
4. Open the **Rewards** tab of the journal and click **Claim**.

To play it again while you test, hand yourself a new copy. You need the `hytale:WorldEditor` permission group:

```text
/oquest create player MyPack_FirstSticks <your name>
```

## If it does not work

| What you see | What to check |
| --- | --- |
| The server stops while loading, or the whole pack is missing | The log names the file and the field that is wrong. |
| The quest shows a raw key instead of a title | The key in the quest must start with the name of the `.lang` file. |
| Nobody receives the quest | The id in `QuestAssetIds` must match the file name exactly, capitals included. |

## Next steps

- Group several objectives in a [composite quest](/openquests/composite-quests/).
- Add a time limit or make it a daily quest with [constraints](/openquests/constraints/).
- Let a character give the quest: [Your first character](/tutorials/first-dialogue/).
- Give the tracker your colours: [Your first theme](/tutorials/first-theme/).
- Copy more [example quests](/start-here/examples/).
