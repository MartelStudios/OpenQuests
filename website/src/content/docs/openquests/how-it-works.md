---
title: How it works
description: The pieces of OpenQuests and the life of a quest, from hand-out to reward.
---

OpenQuests splits a quest into small files, each answering one question:

| Question | Written in | Folder under `Server/OpenQuests/` |
| --- | --- | --- |
| What must the player do, and for what reward? | A **quest** | `Quests/` |
| Who gets it, when, and how often? | An [**assignment**](/openquests/assignments/) | `Assignments/` |
| Where does it sit in the journal? | A [**chapter**](/openquests/chapters/) | `Chapters/`, `ChapterGroups/` |
| What label does it wear? | A [**category**](/openquests/chapters/#categories) | `Categories/` |
| Which kinds of teams exist? | A [**team type**](/openquests/scopes/#teams) | `TeamTypes/` |

The same quest can be personal in one place and shared by a dungeon in another, because the quest itself never says who plays it.

## The life of a quest

1. **It is handed out.** By an assignment, a [dialogue](/openquests-dialogues/actions-and-conditions/#give-a-quest), an item, the reward of another quest, or a command. The quest's [constraints](/openquests/constraints/) can refuse it.
2. **It progresses.** The player's actions count towards the objective. Progress is saved, so it survives a restart.
3. **It ends** in one of three states: `Successful`, `Failed` or `Abandoned`. A banner says so and a sound plays, [in turn with other announcements](/interface/opennotifications/).
4. **It pays.** Each state has its own list of [rewards](/openquests/rewards/). A reward that could not be given, because the inventory was full or the player offline, stays owed.
5. **It is remembered.** The journal keeps it in the player's history.

You can edit a quest file at any time: players keep their progress, which is saved apart. If you delete a quest file, or change its `Type`, the running copies are set aside. They come back if the file does.

## Fields every quest has

| Field | Default | Effect |
| --- | --- | --- |
| `Type` | Required | The kind of objective. See [quest types](/openquests/quest-types/). |
| `TitleKey`, `ShortDescriptionKey`, `DescriptionKey` | None | The [texts](/openquests/texts/) of the quest. |
| `Icon` | A book | A picture for the chapter graph. |
| `Categories` | None | [Labels](/openquests/chapters/#categories) shown after the title. |
| `AutoTrack` | `false` | Puts the quest in the [tracker](/openquests/tracker/) as it is handed out. |
| `CanBeAbandoned` | `true` | Lets players give the quest up. |
| `SuccessfulRewards`, `FailedRewards`, `AbandonedRewards` | None | The [rewards](/openquests/rewards/) of each outcome. |
| `Constraints` | None | [Rules](/openquests/constraints/) such as a time limit. |
| `Visibility`, `Secret` | `Always`, none | [When players see the quest](/openquests/visibility/). |

### Banner and sounds

| Field | Default | Effect |
| --- | --- | --- |
| `AnnounceOutcome` | `true` | Shows a banner and plays a sound when the quest ends. |
| `SuccessfulSound`, `FailedSound`, `AbandonedSound` | Server default | A sound event of the game or of your pack. `""` plays nothing. |

### Advanced: saving

| Field | Default | Effect when `false` |
| --- | --- | --- |
| `StopOnComplete` | `true` | The quest keeps running once complete, and its state can still change. It pays and is recorded only when it stops. |
| `PersistProgression` | `true` | Progress is never saved. A restart forgets it. |
| `PersistHistory` | `true` | The quest leaves no trace in the history. Rewards that could not be given on the spot are lost. |

## Mistakes are caught early

The server checks quest files as it loads. An unknown quest id, an impossible constraint or a loop between quests stops it, with the reason in the log, instead of failing the day a player meets it.

Values such as `Successful`, `InProgress` or `WhenCompleted` are written in CamelCase.
