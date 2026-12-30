---
title: Displays
description: Choose how conversations look, in a window, in the chat or with a theme.
---

A **display** draws the conversation. The same dialogue works in all of them.

| Display | Comes with | Looks like |
| --- | --- | --- |
| `Default` | OpenDialogues | A window at the bottom of the screen |
| `Chat` | OpenDialogues | Numbered answers in the chat |
| `Cinematic` | [OpenSeries Cinematic Theme](/interface/themes/) | Gold on black, over the landscape |
| `Neon` | [OpenSeries Neon Theme](/interface/themes/) | Electric blue |

### Default

![The default display, with a portrait and coloured answers](../../../../../docs/images/dialogue-default.png)

### Chat

![Three numbered answers in the chat](../../../../../docs/images/dialogue-chat-answers.png)

Players answer with `/oda` and the number of the answer.

### Cinematic

![The Cinematic display](../../../../../docs/images/dialogue-cinematic.png)

### Neon

![The Neon display](../../../../../docs/images/dialogue-neon.png)

## Choose the display of your server

Admins set it in `/settings`, under **Dialogues**, or with a command:

```text
/odialogues display default Cinematic
```

## Choose it for some dialogues

A rule applies a display to part of the dialogues:

```text
/odialogues display set pack:MyName:MyPack Neon
/odialogues display set dialogue:MyPack_SeerHello Chat
/odialogues display unset dialogue:MyPack_SeerHello
```

| Target | Applies to |
| --- | --- |
| `dialogue:<id>` | One dialogue |
| `tag:<tag>` | Dialogues with a tag |
| `pack:<pack>` | A whole pack |
| `*` | Everything |

The first match wins, in this order: a rule on the dialogue, rules on its tags or pack, the `*` rule, the `Display` written in the dialogue, then the default.

`/odialogues display which <dialogue>` tells which display a dialogue uses, and why.
