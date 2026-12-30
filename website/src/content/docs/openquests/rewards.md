---
title: Rewards
description: Give items, a choice, random loot, effects, commands or a new quest.
---

A quest has one list of rewards per outcome: `SuccessfulRewards`, `FailedRewards` and `AbandonedRewards`.

![Claiming three Greater Health Potions in the Rewards tab of the journal](../../../../../docs/images/curseforge/coffer-reward-hd.gif)

By default, players claim rewards in the **Rewards** tab of the journal. With `"AutoClaim": true` on a reward, it is given as the quest ends.

A reward that cannot be given, because the inventory is full for example, is never lost: it stays in the journal.

| `Type` | Gives |
| --- | --- |
| [`Item`](#items) | A stack of items |
| [`Choice`](#a-choice) | What the player picks from a list |
| [`Random`](#a-random-reward) | One reward drawn from a list |
| [`Droplist`](#game-loot) | Loot from one of the game's drop lists |
| [`Effect`](#an-effect) | An effect such as a stamina boost |
| [`GrantQuest`](#open-another-quest) | More quests |
| [`Command`](#a-command) | Whatever a command can do |

With the MMO Skill Tree mod, quests can also pay in [XP, levels, titles and more](/integrations/mmoskilltree/#rewards). Java mods can [add their own](/developers/extending/#a-reward).

## Items

```json
{ "Type": "Item", "ItemId": "Food_Bread", "Quantity": 3, "AutoClaim": true }
```

All or nothing: the stack is never split if it does not fit.

## A choice

A popup lets the player pick `Choices` rewards, 1 by default. `Count` is how many times the same one can be picked, 1 by default.

```json
{
  "Type": "Choice",
  "Choices": 2,
  "Rewards": [
    { "Reward": { "Type": "Item", "ItemId": "Ingredient_Bar_Gold", "Quantity": 5 } },
    { "Count": 2, "Reward": { "Type": "Item", "ItemId": "Potion_Health_Greater", "Quantity": 2 } }
  ]
}
```

A player who closes the popup too early finds the picks they have left in the journal.

## A random reward

One entry is drawn. A `Weight` of 3 is three times more likely than 1:

```json
{
  "Type": "Random",
  "Rewards": [
    { "Weight": 3, "Reward": { "Type": "Item", "ItemId": "Ingredient_Bar_Gold", "Quantity": 2 } },
    { "Weight": 1, "Reward": { "Type": "Item", "ItemId": "Potion_Health_Greater" } }
  ]
}
```

## Game loot

`Droplist` rolls a drop list of the game, `Rolls` times (1 by default):

```json
{ "Type": "Droplist", "Droplist": "Portals_Goblin_Chest_Tier1", "Rolls": 2 }
```

With `"DropOnGround": true`, the loot falls at the player's feet, or at `Position` in their world.

## An effect

```json
{ "Type": "Effect", "Effect": "Food_Stamina_Boost_Medium", "DurationSeconds": 120 }
```

Without `DurationSeconds`, the effect lasts as long as it usually does. `OverlapBehavior` says what to do if the player already has it: `Extend`, `Overwrite` or `Ignore`.

## A command

```json
{ "Type": "Command", "Command": "give {player} Ingredient_Stick --quantity=5" }
```

`{player}` becomes the player's name. The command runs as the console. With `"AsPlayer": true`, it runs with the player's own permissions.

## Open another quest

`GrantQuest` hands out more quests, which is how you write a story in several parts:

```json
{
  "Type": "GrantQuest",
  "AutoClaim": true,
  "Assignment": {
    "Source": { "Type": "OnDemand" },
    "Line": "Continue",
    "QuestAssetIds": ["MyPack_BuildCamp"]
  }
}
```

`Assignment` is an [on-demand assignment](/openquests/assignments/#on-demand), written here or named by its id. Everything an assignment can do works, such as drawing the next quest at random.

If the quest was shared, choose who gets the follow-up:

- **By default**, each player gets their own copy.
- **With `"Scope": { "Type": "Chain" }`**, the next quest is shared by the same team, world or server.

Put a `GrantQuest` in `FailedRewards` to branch the story when players fail.
