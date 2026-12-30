---
title: Dialogue commands
description: Every OpenDialogues command and who can run it.
---

`<value>` is required, `[value]` is optional.

## Conversations

| Command | Group | Effect |
| --- | --- | --- |
| `/oda <number>` | Adventurer | Picks an answer, in the chat display. |
| `/odialogues open <id>` | WorldEditor | Opens a dialogue or what a router picks. |

`/od` and `/dialogues` are shortcuts for `/odialogues`.

## Displays

For admins. See [Displays](/opendialogues/displays/).

| Command | Effect |
| --- | --- |
| `/odialogues display default <display>` | Sets the default display. |
| `/odialogues display set <target> <display> [--position=<n>]` | Adds a rule. |
| `/odialogues display unset <target>` | Removes it. |
| `/odialogues display list` | Lists the rules in order. |
| `/odialogues display which <dialogue>` | Explains the display of a dialogue. |

## History

For admins. This makes the game forget what a player said, for one dialogue or for all of them. It works on offline players.

```text
/odialogues history reset <player> [--dialogue=<id>]
```

## Characters

For admins, on the NPC you are looking at. `/oc` is a shortcut for `/ocharacters`.

| Command | Effect |
| --- | --- |
| `/ocharacters info` | Shows its character and name. |
| `/ocharacters assign <character>` | Gives it a character. |
| `/ocharacters unassign` | Takes it back. |
| `/ocharacters reset` | Forgets every character, in every world. NPCs draw again. |
| `/ocharacters reset world` | Same, for this world only. |
| `/ocharacters reset dead` | Brings back the `Forever` characters that were lost. |
| `/ocharacters draws stop`, `draws start` | Pauses and resumes the draws. |

:::tip
`/ocharacters assign` is the quickest way to test a character: no need to wait for a lucky draw.
:::
