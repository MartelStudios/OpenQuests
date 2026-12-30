---
title: Commands
description: Every OpenQuests command and the permission group that can run it.
---

`<value>` is required, `[value]` is optional.

| Group | Who |
| --- | --- |
| `hytale:Adventurer` | Players |
| `hytale:WorldEditor` | Admins and quest writers |

## Journal

| Command | Group | Effect |
| --- | --- | --- |
| `/ojournal` | Adventurer | Opens the journal. `/journal`, `/quests` and the **J** key do the same. |

## Quests

| Command | Group | Effect |
| --- | --- | --- |
| `/oquest create player <quest> <player>` | WorldEditor | Gives a quest to a player. |
| `/oquest create world <quest> <world>` | WorldEditor | Gives it to a world. |
| `/oquest create universe <quest>` | WorldEditor | Gives it to the whole server. |
| `/oquest complete <quest>` | WorldEditor | Completes your own quest. |
| `/oquest fail <quest>` | WorldEditor | Fails your own quest. |
| `/oquest abandon <quest>` | Adventurer | Gives your own quest up. |

The last three take the id of a quest file, and then apply to every copy you hold, or the id of one running copy. `/quest` and `/q` are shortcuts for `/oquest`.

:::tip
`/oquest complete` is the quickest way to test the rewards and follow-ups of a quest you are writing.
:::

## Teams

`<type>` is a [team type](/openquests/scopes/#teams), such as `party`.

| Command | Effect |
| --- | --- |
| `/oquest team invite <type> <player>` | Invites a player. For the owner of the team. |
| `/oquest team accept <type> [--inviter=<player>] [--confirm]` | Accepts an invitation. Name the inviter if several wait. |
| `/oquest team leave <type>` | Leaves the team. |
| `/oquest team members <type>` | Lists its members. |
| `/oquest team rename <type> <name>` | Renames it. For the owner. |

These are for `hytale:Adventurer`. Invitations last 24 hours, or `TeamInvitationHours` in [`config.json`](/server/storage/#the-configuration-file).

Admins, in `hytale:WorldEditor`, act on any team:

| Command | Effect |
| --- | --- |
| `/oquest team admin create <type> <player> [--name=<name>] [--confirm]` | Creates a team owned by the player. |
| `/oquest team admin join <player> <type> <team> [--confirm]` | Puts a player in a team. |
| `/oquest team admin leave <player> <type>` | Takes them out. |
| `/oquest team admin members <type> <team>` | Lists its members. |

`<team>` is the id of the team or the name of one of its members. `--confirm` is asked when the move would delete a team the player is alone in.

## Tracker

| Command | Group | Effect |
| --- | --- | --- |
| `/ohud show`, `/ohud hide` | Adventurer | Shows or hides your tracker. |
| `/ohud move [--side=Left\|Right] [--offset=N] [--top=N]` | Adventurer | Moves it. |
| `/ohud reset` | Adventurer | Goes back to the defaults of the server. |
| `/ohud default ...` | WorldEditor | Same words, for everyone's defaults. |

## Themes

| Command | Group | Effect |
| --- | --- | --- |
| `/otheme journal [--theme=<theme>]` | WorldEditor | Shows or changes the [theme](/interface/themes/) of the journal. |
| `/otheme hud [--theme=<theme>]` | WorldEditor | Same, for the tracker. |

## Other mods

See the commands of [OpenDialogues](/opendialogues/commands/), `/omenu` from [OpenMenu](/interface/openmenu/) and `/settings` from [OpenSettings](/interface/opensettings/).

## Permissions

Each command has its own permission, made from its path. `/oquest complete` answers to:

```text
martelstudios.openquests.command.oquest.complete
```
