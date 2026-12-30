---
title: Chapters and categories
description: Organise the journal with chapters, quest graphs and coloured labels.
---

- A **chapter** is a place in the journal where quests are drawn as a graph.
- A **chapter group** gathers chapters.
- A **category** is a coloured label on a quest.

![Hovering over quests in a chapter graph highlights the links between them](../../../../../docs/images/curseforge/coffer-hover-hd.gif)

## Create a chapter

First the group, in `Server/OpenQuests/ChapterGroups/`:

```json title="MyPack_Adventure.json"
{
  "NameKey": "mypack.chapter-group.adventure",
  "Order": 0,
  "Icon": "Icons/ItemCategories/Items-Weapons.png"
}
```

Then the chapter, in `Server/OpenQuests/Chapters/`:

```json title="MyPack_GoblinLair.json"
{
  "NameKey": "mypack.chapter.goblin-lair",
  "Group": "MyPack_Adventure",
  "Order": 2,
  "Quests": [
    { "Quest": "MyPack_GoblinLairRats", "Position": { "X": 0, "Y": 1 } },
    { "Quest": "MyPack_GoblinLairSpiders", "Position": { "X": 1, "Y": 0 }, "Icon": "Icons/ModelsGenerated/Spider_Cave.png" }
  ]
}
```

- `Order` sorts groups, and chapters inside a group.
- `Position` is a cell of the graph: `X` is the column, `Y` the row, from the top left. Without one, the quest is placed after the quest that leads to it.
- `Icon` is any picture under `Common/Icons/`, in any pack. It replaces the quest's own icon in this chapter.

A quest can sit in several chapters, or in none.

## Links between quests

You do not draw the links. They come from the [`GrantQuest`](/openquests/rewards/#open-another-quest) rewards: if one quest hands out another, the graph links them.

## Arrange the graph in game

Players with the `martelstudios.openquests.journal.edit` permission, given to `hytale:WorldEditor`, see an **Edit** button above the graph. Click a quest, then a cell, to move it there. The chapter file is saved at once.

:::note
A chapter inside a zipped pack cannot be saved. The change then lasts until the server restarts. Work on an unzipped pack.
:::

## What players see

A quest a player never received shows as locked. A chapter appears as soon as one of its quests does, and a group as soon as one of its chapters does. Use [visibility](/openquests/visibility/) to keep surprises.

## Categories

A category is a file in `Server/OpenQuests/Categories/`:

```json title="MyPack_Temple.json"
{
  "NameKey": "mypack.category.temple",
  "BackgroundColor": "#5b3f8c",
  "TextColor": "#f1eafb"
}
```

Colours accept `#RGB`, `#RRGGBB` or `rgb(R, G, B)`. Name the category on each quest:

```json
{
  "Type": "NoOp",
  "TitleKey": "mypack.quest.temple.title",
  "Categories": ["MyPack_Temple"]
}
```
