---
title: MMO Skill Tree
description: Quests that follow skills, XP, abilities and bounties, and rewards that feed them.
---

OpenQuests MMOSkillTree connects OpenQuests to the MMO Skill Tree mod. It adds quest types and rewards you can use in any quest.

## Installation

Put it in `mods/` with [OpenQuests](/start-here/installation/), MMO Skill Tree 1.7.2 or later and CommonLib 2.4.1 or later. Mastery points and the Mastery Trainer also need the MMO Skill Tree Mastery Pack.

```json
{
  "Type": "MMOSkillTreeReachLevel",
  "Skill": "MINING",
  "TargetQuantity": 5,
  "SuccessfulRewards": [
    { "Type": "MMOSkillTreeXp", "Skill": "MINING", "Amount": 250, "AutoClaim": true }
  ]
}
```

## Quest types

| Type | Counts | Fields |
| --- | --- | --- |
| `MMOSkillTreeReachLevel` | The level reached in a skill | `Skill` |
| `MMOSkillTreeGainXp` | XP gained | `Skill`, all by default |
| `MMOSkillTreeAbilityCast` | Abilities cast | `Ability`, `Skill`, all by default |
| `MMOSkillTreeCompleteBounty` | Bounties whose reward is collected | `Board`, `Difficulty`, any by default |

A player who already has the level completes `MMOSkillTreeReachLevel` as they receive it.

## Rewards

| Type | Gives | Fields |
| --- | --- | --- |
| `MMOSkillTreeXp` | XP in a skill | `Skill`, `Amount` |
| `MMOSkillTreeLevel` | Whole levels | `Skill`, `Levels` |
| `MMOSkillTreeCurrency` | A currency, such as `Mastery_Point` | `Currency`, `Amount` |
| `MMOSkillTreeReputation` | Standing with a group | `Reputation`, `Amount` |
| `MMOSkillTreeBoostToken` | A token that multiplies XP for a while | `Skill`, `Multiplier`, `DurationMinutes` |
| `MMOSkillTreeLamp` | A lamp of XP to spend on a skill of the player's choice | `Amount`, `Picks`, `Skills` |
| `MMOSkillTreeAbilityMod` | A modifier for an ability | `ModId` |
| `MMOSkillTreeTitle` | A title | `Title` |
| `MMOSkillTreeFlair` | A decoration beside the name | `Flair` |
| `MMOSkillTreeCostume` | A costume, or loot if it cannot be worn | `Costume`, `FallbackLootable` |
| `MMOSkillTreeLootable` | A roll of a loot table of the mod | `Lootable` |
| `MMOSkillTreeDroplist` | Rolls of a drop list of the game | `Droplist`, `Rolls` |
| `MMOSkillTreeEffect` | An effect | `Effect`, `DurationSeconds` |

They work like any [reward](/openquests/rewards/), `AutoClaim` included.

## Try the example

*The prospector's path* is a line of five quests that uses every quest type and reward above:

```text
/oquest create player MMOSkillTree_Prospector1_FirstSteps <player>
```
