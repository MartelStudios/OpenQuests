---
title: Writing dialogues
description: Create conversations with pages, answers and actions.
---

[OpenDialogues](https://www.curseforge.com/hytale/mods/opendialogues) adds conversations to Hytale: a character speaks, the player answers, and the answer does something.

![Grizzle asks for ore, with three answers to choose from](../../../../../docs/images/dialogue-default.png)

It works on its own. With [OpenQuests Dialogues](/openquests-dialogues/overview/), conversations also give quests and react to them.

## Installation

Put [OpenDialogues](https://www.curseforge.com/hytale/mods/opendialogues), [OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) and [OpenNavigation](https://www.curseforge.com/hytale/mods/opennavigation) in the server's `mods/` folder.

## A first dialogue

A dialogue is a file in `Server/OpenDialogues/Dialogues/` of your pack. Its file name is its id, so start it with the name of your pack.

```json title="Server/OpenDialogues/Dialogues/MyPack_SeerHello.json"
{
  "Character": "MyPack_Seer",
  "Pages": [
    { "Text": "mypack.dialogue.seer.hello" },
    { "Text": "mypack.dialogue.seer.warning" }
  ],
  "Responses": [
    {
      "Id": "AskMore",
      "Text": "mypack.dialogue.seer.ask-more",
      "Actions": [
        { "Type": "Open", "Target": { "Dialogue": "MyPack_SeerStory" } }
      ]
    },
    {
      "Text": "mypack.dialogue.seer.goodbye",
      "Color": "#e8a0a0",
      "Actions": [{ "Type": "Close" }]
    }
  ]
}
```

Texts are translation keys, written in `.lang` files [the same way as for quests](/openquests/texts/#language-files).

Try it in game, with the `hytale:WorldEditor` permission group:

```text
/odialogues open MyPack_SeerHello
```

To put it in the mouth of an NPC, follow [Your first character](/tutorials/first-dialogue/).

## Fields of a dialogue

| Field | Effect |
| --- | --- |
| `Character` | Who speaks: the id of a [character](/opendialogues/characters/), or one written on the spot. Without one, no name shows, which suits the player's own thoughts. |
| `UseSourceCharacter` | When `true`, the NPC the player is talking to speaks, and `Character` is only the fallback. One dialogue can then serve many villagers. |
| `Title` | A title above the pages. |
| `Pages` | The texts, read one after the other. |
| `Responses` | The answers. |
| `Display` | [What draws the dialogue](/opendialogues/displays/). |
| `Tags` | Labels that server owners can use to choose a display. |
| `Color` | The colour of the text, in the chat only. |

## Fields of an answer

| Field | Effect |
| --- | --- |
| `Text` | What the player says. |
| `Actions` | What happens, in order. |
| `When` | A [condition](/opendialogues/routers/#conditions). The answer shows only if it holds. |
| `Id` | A name for the answer, so that conditions and quests can refer to it. |
| `Color` | Tints the button. Choose a light tone. |
| `Icon` | A picture under `Icons/`, before the text. |

:::tip
Give an `Id` to every answer that matters. Without one, an answer is known by its position, and moving it changes what the game remembers.
:::

## Actions

| `Type` | Effect |
| --- | --- |
| `Close` | Ends the conversation. |
| `Open` | Moves on to `Target`: another `Dialogue`, or a [`Router`](/opendialogues/routers/) that picks one. |
| `Command` | Runs `Command` as the player. |
| `ApplyEffect` | Puts the game effect `Effect` on the player. |
| `OpenBarterShop` | Opens the barter shop `Shop`, such as `Kweebec_Merchant`. |

`Command` and `ApplyEffect` leave the conversation open. Add a `Close` or an `Open` after them.

OpenQuests Dialogues adds [actions for quests](/openquests-dialogues/actions-and-conditions/#actions): give one, take a delivery, end one.

## Next steps

- [Say something different each time](/opendialogues/routers/) with routers and conditions.
- [Give the dialogue to an NPC](/opendialogues/characters/).
