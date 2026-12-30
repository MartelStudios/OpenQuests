---
title: Texts and translations
description: Write the title and story of a quest, and translate them.
---

A quest has three texts, all optional:

| Field | Says | Shown in |
| --- | --- | --- |
| `TitleKey` | The name of the quest | Everywhere |
| `ShortDescriptionKey` | What to do, in one line: "Gather 5 sticks" | The tracker, and the journal under the title |
| `DescriptionKey` | The story | The journal, in italics, once the quest is unfolded |

Without a title, a quest writes its own from its objective, such as "Gather 2 Sticks", in the player's language.

## Language files

Texts live in `Server/Languages/<language>/`, in `.lang` files:

```ini title="Server/Languages/en-US/mypack.lang"
quest.first-sticks.title=A handful of sticks
quest.first-sticks.short=Gather 5 sticks
```

```ini title="Server/Languages/fr-FR/mypack.lang"
quest.first-sticks.title=Une poignée de bâtons
quest.first-sticks.short=Ramasser 5 bâtons
```

The file name starts every key. `quest.first-sticks.title` in `mypack.lang` is written `mypack.quest.first-sticks.title` in the quest.

Each player reads the quest in the language of their game.

## Formatting

Descriptions accept the same markup as the game's item descriptions:

| Write | To get |
| --- | --- |
| `\n` | A new line |
| `<b>text</b>` | Bold |
| `<i>text</i>` | Italics |
| `<color is="#e0b25a">text</color>` | A colour |

## Words that change

`{giver}` is replaced by the name of [whoever gave the quest](/openquests-dialogues/overview/#the-giver), or "someone".

You can add your own with a tag named `Text.<name>`. Here `{crop}` in the texts becomes the translation of `mypack.crops.onion`:

```json
{
  "Type": "Gather",
  "TitleKey": "mypack.quest.harvest.title",
  "ItemToGather": { "ItemId": "Plant_Crop_Onion_Item" },
  "TargetQuantity": 10,
  "Tags": { "Text.crop": ["mypack.crops.onion"] }
}
```

The steps of a composite use the tags of the quest that holds them.

## Languages included

OpenQuests, OpenDialogues, OpenQuests Dialogues and Adventure Quests ship in English, French and Italian, translated by **Peppe73**. Adventure Quests adds Simplified Chinese, Brazilian Portuguese, Spanish and German.
