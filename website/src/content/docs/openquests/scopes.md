---
title: Shared quests
description: Share one quest between a team, a dungeon or the whole server.
---

A quest can belong to one player or be shared. When it is shared, everyone adds to the same counter and everyone is paid.

You choose with the [`Scope` of the assignment](/openquests/assignments/#for-whom-scope). The quest itself does not change.

| Scope | Good for |
| --- | --- |
| `Player` | A personal story |
| `Team` | A party of friends, a faction |
| `World` | A dungeon, an arena |
| `Worlds` | An event played in several arenas at once |
| `Universe` | A goal for the whole community |

## The whole server

Everyone works on the same quest: kill a million skeletons, welcome a hundred players.

```json
{
  "Source": { "Type": "Connect" },
  "Scope": { "Type": "Universe" },
  "QuestAssetIds": ["MyPack_MillionSkeletons"]
}
```

## A world

Players get the quest as they enter the world, and lose it as they leave if it is still running. If it ended while they were there, it stays in their journal.

When a world closes for good, such as a finished dungeon, the quests it was still running fail. A server restart or a crash closes nothing: the quests go on.

## A group of worlds

`Worlds` shares one quest between every world its pattern matches. A player who enters a second arena joins the quest the first one started. The quest outlives each of its worlds, and ends when it is completed, runs out of time or is replaced.

## Teams

`Team` shares a quest between the members of a team, online or not. A team belongs to a **team type**, a file in `Server/OpenQuests/TeamTypes/`:

```json
{ "NameKey": "mypack.team_type.faction", "PersonalTeam": false }
```

| `PersonalTeam` | Behaviour | Example |
| --- | --- | --- |
| `true` | Every player always has a team, alone in it until they join another. | A party |
| `false` | A player has a team only once an admin puts them in one. | A faction |

OpenQuests ships the `party` type, so every pack can share the same parties:

```json
{
  "Source": { "Type": "Connect" },
  "Scope": { "Type": "Team", "TeamType": "party" },
  "QuestAssetIds": ["MyPack_PartyAdventure"]
}
```

Players invite each other with [`/oquest team`](/openquests/commands/#teams).

### Joining and leaving

- **Joining** a team gives access to its running quests. Quests that ended before pay nothing.
- **Leaving** a party gives the player a team of their own, with a copy of the running quests: they go on from where they were.
- **The owner leaving** makes the first member left the new owner.
- **An empty team** is deleted with its running quests. That is why joining another team when you are alone in yours asks for `--confirm`.

Teams are made for parties and small factions, up to about 50 members.

:::caution
If [several servers](/server/several-servers/) share one database, run the same version of OpenQuests on all of them. An older one loses team data.
:::

## Follow-ups stay shared

To keep a dungeon story shared from its first quest to its last, give the [`GrantQuest`](/openquests/rewards/#open-another-quest) of each quest an assignment with the `Chain` scope.
