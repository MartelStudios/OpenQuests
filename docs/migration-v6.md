# Moving a pack to OpenQuests 6

OpenQuests 6 hands out every quest through one model, the assignment: a `Source` says when, a `Scope` to whom, a `Policy` how often, `Pick` and `Chance` which quests, `Line` whether a quest starts a new line or continues a chain. Dialogues (`AssignQuest`), rewards (`GrantQuest`) and items (`OpenQuestsAssign`) no longer list quests themselves: they name an assignment.

A v5 pack does not load in v6. Every v5 field is refused with a message naming its v6 replacement, for example:

```
Trigger is now Source: see docs/migration-v6.md
AssignQuest.Quest is now Assignment (an OnDemand assignment): see docs/migration-v6.md
GrantQuest.QuestAssetIds is now Assignment (an OnDemand assignment with Line Continue): see docs/migration-v6.md
```

## The short way: run the script

The migration script rewrites a pack in place. It needs Node.js 18 or later and nothing else.

```
node tools/migrate-v6/migrate-v6.mjs <pack folder>
```

- It prints each file it changed, then the count. A file already in v6 is left alone, so running it twice changes nothing.
- It touches only the fields that moved: key order, indentation, line endings, the byte order mark and every other line stay as written.
- It stops with an error naming the file when a quest is written inline in `AssignQuest.Quest` or `GrantQuest.QuestAssetIds`: an assignment lists quest ids only, so give that quest its own file first.
- Keep the pack under version control or make a copy first, then read the diff.

## Assignments

| v5 | v6 |
| --- | --- |
| `Trigger` | `Source` |
| `"Type": "PlayerConnect"` | `"Type": "Connect"` |
| `"Type": "PlayerEnterWorld"` | `"Type": "EnterWorld"` (same `WorldNamePattern`) |
| `"Type": "Schedule"` | unchanged (`At`, `Every`) |
| `LivingWorldQuestsRunStarted`, `LivingWorldQuestsForecastChanged` | unchanged |
| `Repeat` | `Policy` |
| `Repeat` `Once`, or no `Repeat` | no `Policy` (`PerOccasion: Once`, `WhileRunning: Stack`) |
| `Repeat` `AfterEnd` | `{ "PerOccasion": "EachTime", "WhileRunning": "Wait" }` |
| `Repeat` `Replace` | `{ "PerOccasion": "EachTime", "WhileRunning": "Replace" }` |
| `Max: n` on any `Repeat` | `Max: n` in `Policy` |

Before:

```json
{
  "Trigger": { "Type": "PlayerConnect" },
  "Repeat": { "Type": "AfterEnd", "Max": 3 },
  "QuestAssetIds": [ "Daily_Chores" ]
}
```

After:

```json
{
  "Source": { "Type": "Connect" },
  "Policy": { "PerOccasion": "EachTime", "WhileRunning": "Wait", "Max": 3 },
  "QuestAssetIds": [ "Daily_Chores" ]
}
```

What the policy settings mean:

- `PerOccasion`: `Once` (default) hands out once per occasion, for good: once per player for `Connect`, once per world entered for `EnterWorld`, once for good for `OnDemand`, one follow-up per parent quest for `Line: Continue`. `EachTime` hands out at every happening. A lasting occasion (a schedule period, a Living World Events run) hands out at most once per holder either way.
- `WhileRunning`: `Stack` (default) hands out even while an earlier quest of this assignment runs, `Wait` skips, `Replace` fails the running line and hands out again.
- `Max`: hand-outs per holder and quest, `0` (default) for no limit.

New in v6, with no v5 equivalent: `Pick` (`All` by default, or `One` drawn by `Weights`), `Chance` (0 to 1, default 1), `Line` (`New` by default, or `Continue`), the `OnDemand` source and the `Chain` scope. The author skill's `references/assignments.md` describes them.

## Dialogues: `AssignQuest`

v5 handed the quest at every answer and let the quest's constraints decide. The script keeps that with `PerOccasion: EachTime`:

```json
{ "Type": "AssignQuest", "Quest": "Elder_Potion" }
```

```json
{
  "Type": "AssignQuest",
  "Assignment": {
    "Source": { "Type": "OnDemand" },
    "Policy": { "PerOccasion": "EachTime" },
    "QuestAssetIds": [ "Elder_Potion" ]
  }
}
```

`Assignment` takes the id of an assignment file or an assignment written in place, as above. Drop the `Policy` to hand the quest once for good per player. The NPC answering is written on the quest as its giver. Written in place, it may leave `Source` out: it is then `OnDemand`.

## Rewards: `GrantQuest`

A v5 follow-up continued the chain of the quest paying it, so it maps to `Line: Continue`. `Shared: true` maps to the `Chain` scope, which hands the follow-up once, shared the way the chain is; without it each player paid gets their own.

```json
{ "Type": "GrantQuest", "Shared": true, "AutoClaim": true, "QuestAssetIds": [ "Intro_CraftTools" ] }
```

```json
{
  "Type": "GrantQuest",
  "AutoClaim": true,
  "Assignment": {
    "Source": { "Type": "OnDemand" },
    "Scope": { "Type": "Chain" },
    "Line": "Continue",
    "QuestAssetIds": [ "Intro_CraftTools" ]
  }
}
```

`AutoClaim` and the other reward fields stay as they were. A `Line: Continue` assignment cannot set `WhileRunning`: the assignment that opened the chain does.

## Items: `OpenQuestsAssign`

New in v6: an item interaction that hands quests through an `OnDemand` assignment. A use that hands a quest out, or misses its `Chance`, succeeds and runs the interaction's `Next`, where a `ModifyInventory` with `AdjustHeldItemQuantity: -1` consumes the item; a use with nothing to hand out fails, skips `Next` and tells the player. For a `Line: Continue` assignment, the item's metadata holds the parent quest's id under `OpenQuestsParentQuest`.

## The first v6 start

- Migrate every pack before the first v6 start. The start rewrites the saved assignment records once (disk and database), and it refuses to run while any assignment is still v5: a v5 assignment's saved records cannot be mapped, and the quest would be handed out again. The server stops with the ids of the assignments to migrate.
- On disk, the v5 store is copied to `<store folder>-v5-backup` before anything is rewritten, then a `storage-version` marker is written. A database moves from schema version 6 to 7 in one transaction, after a warning to back it up: OpenQuests does not copy a database itself.
- The log shows `Rewrote the v5 occasion keys in N files` (disk) once. Later starts skip the rewrite.
- Install every mod that ships quests (Living World Quests, Cozy Fishing Quests, MMO Skill Tree, your packs) before the first v6 start. The rewrite only knows the assignments loaded at that start: the records of a mod missing then keep their v5 keys, and once the mod is back its connection and world entry quests would be handed out again.
- OpenQuests 7 will drop this rewrite: a v5 save must go through v6 first.

## Known limits

- An assignment written in place gets the id of its place in the asset, such as `*Quest_SuccessfulRewards_1_Assignment`. Moving it in a list, or adding a reward before it, gives it a new id and its records start over: give an assignment that matters, or one used in several places, its own file.
- An assignment that is not `OnDemand` named by `GrantQuest`, `AssignQuest` or `OpenQuestsAssign` is refused when used (logged, nothing handed out), not when the pack loads: dialogues do not wait for assignments to load.
- A draw (`Pick: One` or a `Chance` below 1) remembers the last occasion only: a draw missed in world A can be made again in A after a draw in world B.
- v5 `AfterEnd` and `Replace` on a lasting occasion (a period, a run) now also skip while the line holds a quest opened on that occasion.
- Connect arrivals carry no world, so the Living World Events run catch-up offers every live run the player takes part in.

## Java API

For plugins built on OpenQuests:

| Removed | Use instead |
| --- | --- |
| `assignments.trigger.AssignmentTrigger` and its hooks `onConnect`, `onEnterWorld`, `onTick`, `hasPlace` | `assignments.source.AssignmentSource` (`instant()`, `placed()`, `happensIn(world)`), arrivals through `QuestAssignmentService.onArrival(type, handler)`, pushed occasions through `occur(type, occasionOf)` |
| `PlayerConnectTrigger`, `PlayerEnterWorldTrigger`, `ScheduleTrigger` | `OpenQuestsConnectSource`, `OpenQuestsEnterWorldSource`, `OpenQuestsScheduleSource` |
| `LivingWorldQuestsRunStartedTrigger`, `LivingWorldQuestsForecastChangedTrigger` | `LivingWorldQuestsRunStartedSource`, `LivingWorldQuestsForecastChangedSource` |
| `assignments.repeat` (`AssignmentRepeat`, `OnceRepeat`, `AfterEndRepeat`, `ReplaceRepeat`) | `assignments.policy.OpenQuestsAssignmentPolicy` (a plain object, not polymorphic) |
| deprecated `Occasion` methods (`getPeriod`, `isTimed`, `timeKey`, `placeKey`) | `Occasion.of(identity)`, `pushed(key)`, `concerning`, `in`, `givenBy`, `continuing` |
| `GrantQuestReward.isShared`, `createFrom` | the assignment's scope (`isCollective()` is true for `Chain`) |
| `OpenDialoguesAssignQuestAction.getQuest` | `getAssignment()` |
| `OpenQuestsCorePlugin`, and the `MartelStudios:OpenQuestsCore` dependency in `manifest.json` | `OpenQuestsPlugin`, and `MartelStudios:OpenQuests` |
| `QuantityQuestProgression.Count` | `HeldQuantityQuestProgression.Count` on a held quantity quest |
| `QuestHudRows.ROW_DOCUMENT` | `QuestHudContext.document(HudDocuments.ROW)` |
| `QuestHudRows.COLOR_TITLE`, `COLOR_PROGRESS`, `COLOR_COMPLETE` | `ColorQuestTitle`, `ColorQuestProgress`, `ColorQuestComplete` of the theme's common document, `QuestHudContext.document(HudDocuments.COMMON)` |
| `QuestPageRows.ROW_DOCUMENT`, `LINE_DOCUMENT`, `QUEST_LINE_DOCUMENT`, `ITEM_LINE_DOCUMENT`, `IMAGE_LINE_DOCUMENT`, `CONDITION_LINE_DOCUMENT` | `QuestPageContext.document(...)` with `ROW`, `LINE_ROW`, `QUEST_LINE`, `ITEM_LINE`, `IMAGE_LINE` or `CONDITION_LINE` of `JournalDocuments` |

`OpenQuestsGrantQuestReward.getQuestAssetIds()` stays and now reads the quests of its loaded assignment (empty while it is not loaded). To hand quests out from code, call `QuestAssignmentService.assignOnDemand(assignment, occasion)`; `previewOnDemand` tells what the next call would do without doing it.

### Renamed classes

The Asset Editor names each codec by its bare class name, so a class of another mod with the same name hid ours. Every class the asset schema names now carries the `OpenQuests` prefix. Pack files do not change: type ids such as `Gather` or `Item` stay.

| v5 | v6 |
| --- | --- |
| `BreakBlockQuestAsset` | `OpenQuestsBreakBlockAsset` |
| `CastSpellQuestAsset` | `OpenQuestsCastSpellAsset` |
| `CompositeQuestAsset` | `OpenQuestsCompositeAsset` |
| `ConsumeItemQuestAsset` | `OpenQuestsConsumeItemAsset` |
| `CraftQuestAsset` | `OpenQuestsCraftAsset` |
| `DropItemQuestAsset` | `OpenQuestsDropItemAsset` |
| `EnterWorldQuestAsset` | `OpenQuestsEnterWorldAsset` |
| `GatherQuestAsset` | `OpenQuestsGatherAsset` |
| `InteractivelyPickupQuestAsset` | `OpenQuestsInteractivelyPickupAsset` |
| `JumpQuestAsset` | `OpenQuestsJumpAsset` |
| `KillNpcQuestAsset` | `OpenQuestsKillNpcAsset` |
| `KillPlayerQuestAsset` | `OpenQuestsKillPlayerAsset` |
| `LootNpcQuestAsset` | `OpenQuestsLootNpcAsset` |
| `LoseStatQuestAsset` | `OpenQuestsLoseStatAsset` |
| `NoOpQuestAsset` | `OpenQuestsNoOpAsset` |
| `PickupItemQuestAsset` | `OpenQuestsPickupItemAsset` |
| `PlaceBlockQuestAsset` | `OpenQuestsPlaceBlockAsset` |
| `QuestStateQuestAsset` | `OpenQuestsQuestStateAsset` |
| `ReachLocationQuestAsset` | `OpenQuestsReachLocationAsset` |
| `ReachPathQuestAsset` | `OpenQuestsReachPathAsset` |
| `ReachValueQuestAsset` | `OpenQuestsReachValueAsset` |
| `RunQuestAsset` | `OpenQuestsRunAsset` |
| `SprintQuestAsset` | `OpenQuestsSprintAsset` |
| `TriggerVolumeQuestAsset` | `OpenQuestsTriggerVolumeAsset` |
| `UseBlockQuestAsset` | `OpenQuestsUseBlockAsset` |
| `UseEntityQuestAsset` | `OpenQuestsUseEntityAsset` |
| `WaitQuestAsset` | `OpenQuestsWaitAsset` |
| `WalkQuestAsset` | `OpenQuestsWalkAsset` |
| `ConnectSource` | `OpenQuestsConnectSource` |
| `EnterWorldSource` | `OpenQuestsEnterWorldSource` |
| `OnDemandSource` | `OpenQuestsOnDemandSource` |
| `ScheduleSource` | `OpenQuestsScheduleSource` |
| `BenchTierSource` | `OpenQuestsBenchTierSource` |
| `GameFlagSource` | `OpenQuestsGameFlagSource` |
| `MemoriesSource` | `OpenQuestsMemoriesSource` |
| `AllPick` | `OpenQuestsAllPick` |
| `OnePick` | `OpenQuestsOnePick` |
| `AssignmentPolicy` | `OpenQuestsAssignmentPolicy` |
| `ChainAssignmentScope` | `OpenQuestsChainAssignmentScope` |
| `PlayerAssignmentScope` | `OpenQuestsPlayerAssignmentScope` |
| `TeamAssignmentScope` | `OpenQuestsTeamAssignmentScope` |
| `UniverseAssignmentScope` | `OpenQuestsUniverseAssignmentScope` |
| `WorldAssignmentScope` | `OpenQuestsWorldAssignmentScope` |
| `WorldsAssignmentScope` | `OpenQuestsWorldsAssignmentScope` |
| `ChapterQuest` | `OpenQuestsChapterQuest` |
| `ChoiceReward` | `OpenQuestsChoiceReward` |
| `CommandReward` | `OpenQuestsCommandReward` |
| `DroplistReward` | `OpenQuestsDroplistReward` |
| `EffectReward` | `OpenQuestsEffectReward` |
| `GrantQuestReward` | `OpenQuestsGrantQuestReward` |
| `ItemReward` | `OpenQuestsItemReward` |
| `RandomReward` | `OpenQuestsRandomReward` |
| `CooldownConstraint` | `OpenQuestsCooldownConstraint` |
| `DeadlineConstraint` | `OpenQuestsDeadlineConstraint` |
| `EntityConditionConstraint` | `OpenQuestsEntityConditionConstraint` |
| `FailOnDeathConstraint` | `OpenQuestsFailOnDeathConstraint` |
| `InWorldConstraint` | `OpenQuestsInWorldConstraint` |
| `MaxQuestsConstraint` | `OpenQuestsMaxQuestsConstraint` |
| `MinPlayersOnlineConstraint` | `OpenQuestsMinPlayersOnlineConstraint` |
| `NearCharacterConstraint` | `OpenQuestsNearCharacterConstraint` |
| `NearPositionConstraint` | `OpenQuestsNearPositionConstraint` |
| `RequiresQuestConstraint` | `OpenQuestsRequiresQuestConstraint` |
| `TimeLimitConstraint` | `OpenQuestsTimeLimitConstraint` |
| `WithinConstraint` | `OpenQuestsWithinConstraint` |
| `LootNpcDrop` | `OpenQuestsLootNpcDrop` |
| `DeliverItem` | `OpenQuestsDeliverItem` |
| `QuestItemFilter` | `OpenQuestsItemFilter` |
| `QuestSpellFilter` | `OpenQuestsSpellFilter` |
| `ChoiceReward.Entry` | `OpenQuestsChoiceReward.OpenQuestsChoiceEntry` |
| `RandomReward.Entry` | `OpenQuestsRandomReward.OpenQuestsRandomEntry` |
