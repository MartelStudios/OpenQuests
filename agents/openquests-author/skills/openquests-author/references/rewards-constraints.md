# Rewards and constraints

Field detail: `docs/openquests.md`, sections "Built-in rewards" and "Constraints".

## Rewards

Rewards go in `SuccessfulRewards` (also `FailedRewards`, `AbandonedRewards`), a list.

`AutoClaim` goes on the reward listed in `SuccessfulRewards`: on a `Random` or `Choice` itself,
not on the rewards inside it. Check the in-game name of every id you offer (`server.lang`): some
items are decorative look-alikes (several `Potion_*` read "Decorative Potion").

| The user says | Reward |
| --- | --- |
| N items | `{ "Type": "Item", "ItemId": "…", "Quantity": N }` |
| a chance of X or Y | `Random`, `Rewards` with `Weight`s |
| the player picks | `Choice`, `Choices` = how many picks |
| a buff, a potion effect | `Effect`, an id from `Server/Entity/Effects` |
| loot like a chest | `Droplist`, an id from `Server/Drops` |
| money, XP from another mod, a teleport | `Command`, `{player}` replaced by the username: ask for the exact command |
| unlocks the next quest | `GrantQuest`, `QuestAssetIds`, with `"AutoClaim": true` so the next step starts at once |

## Constraints

Constraints go in `Constraints`, a list on the quest.

| The user says | Constraint |
| --- | --- |
| within 5 minutes | `{ "Type": "TimeLimit", "Seconds": 300 }` |
| before a date | `Deadline`, `At` ISO-8601 with its offset |
| once a day, once a week per player | `{ "Type": "Cooldown", "Seconds": 86400 }`, counted from the end of the last one (`"From": "Start"`: from its start) |
| at most N times, one at a time | `MaxQuests`, `Count`, optional `States` |
| only in a world, an area | `InWorld` (regex), `NearPosition` |
| fails on death | `FailOnDeath` ends a running quest when a holder dies |
| needs N players online | `MinPlayersOnline` |
| only after quest X | `RequiresQuest` |
| N actions within S seconds | `Within` (counted actions only, never `Gather`) |

Any constraint takes a `DescriptionKey` to put the asset's own words on its journal line.
