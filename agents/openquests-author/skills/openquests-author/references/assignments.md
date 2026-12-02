# Assignments

An `OpenQuestAssignment`, under `Server/OpenQuests/Assignments/`, hands quests out. Field detail:
`docs/openquests.md`, section "Assignments", and `schemas/OpenQuestAssignment.json`.

Ask three things, in the user's words:

| Question | Part | Values |
| --- | --- | --- |
| When is it handed out? | `Trigger` | `PlayerConnect`, `PlayerEnterWorld` (+ `WorldNamePattern`), `Schedule` (`At`, `Every`) |
| Who shares it? | `Scope` | `Player` (each their own, default), `World`, `Worlds`, `Universe` (one for the server), `Team` (+ `TeamType`) |
| Again after it ends? | `Repeat` | `Once` (default), `AfterEnd`, `Replace`; each takes a `Max` |

A quest with no assignment is still reachable: as a `GrantQuest` reward of another quest, or by
`/oquest create player <assetId>`. When the user said nothing about it, ask, recommending a
`PlayerConnect` assignment with the default `Player` scope and `Once` repeat.

## Repeating quests

"Daily" and "weekly" mean two different things. Ask which one:

| Meaning | Write |
| --- | --- |
| each player can redo it once a day, on their own clock | quest: `"Constraints": [{ "Type": "Cooldown", "Seconds": 86400 }]`; assignment: `PlayerConnect` with `"Repeat": { "Type": "AfterEnd" }`, offered again at a later connection once the last one ended and the cooldown passed |
| a new one every day at a set hour, unfinished ones expire | assignment: `Schedule` with `At` (first time, with its offset) and `"Every": "P1D"`, `"Repeat": { "Type": "Replace" }`; scope `Player` for each their own, `Universe` for one shared |

`AfterEnd` under `PlayerConnect` offers the quest again at the next connection, not the moment it
ends: say so when the user wants "retry as often as they like".

`Once` under a `Schedule` hands each period out once; `Replace` also fails what the last period
left running.

`At` is the first occurrence, a real date on the asked weekday, with a fixed offset: "8pm Paris"
is `+01:00` in winter and drifts by an hour in summer. Tell the user.

A shared scope (`World`, `Worlds`, `Universe`, `Team`) is one quest: every holder's actions count
towards it, and each holder is paid its rewards.

## Example

```json
{
  "$Comment": "Offers the flower quest at every connection, again once the last one ended.",
  "Trigger": { "Type": "PlayerConnect" },
  "Repeat": { "Type": "AfterEnd" },
  "QuestAssetIds": ["MyQuests_SpringBouquet"]
}
```
