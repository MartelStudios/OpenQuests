# Quests

A quest asset says what is asked, never who gets it or when. Field detail: `docs/openquests.md`,
sections "Built-in quest types", "Ending a quest", "Categories", "Chapters", and the quest's schema
definition (below).

## Picking the type

| The user says | Type |
| --- | --- |
| collect, gather, bring, have N of | `Gather`: counts what the inventory holds, items already owned count |
| pick up, loot | `PickupItem`: counts what arrives in the inventory from now on |
| harvest, pick flowers, berries, mushrooms | `InteractivelyPickup`: the harvest interaction on plants |
| craft, make, forge | `Craft` |
| mine, chop, break | `BreakBlock` (`"AntiAbuse": true` stops place-and-break farming) |
| build, place | `PlaceBlock` |
| eat, drink | `Consume` |
| kill a creature | `KillNpc` with `NpcGroupId`: a group id, or inline `{ "IncludeRoles": ["Trork_*"] }` |
| kill players | `KillPlayer` |
| talk to, use an NPC | a named character: `Dialogue` ([characters and dialogues](characters-dialogues.md)); any NPC of a role: `UseEntity` |
| bring, deliver items to someone | `Deliver` ([characters and dialogues](characters-dialogues.md)) |
| use, open a block (chest, lever) | `UseBlock` |
| go to a place | `ReachLocation` (`Position`, `Radius`); several spots: `ReachPath` |
| enter a world, dungeon, instance | `EnterWorld` (regex on the world name) |
| walk, run, sprint a distance, jump | `Walk`, `Run`, `Sprint`, `Jump` |
| spend time in game | `Wait`, with `TargetQuantity` in seconds and optional constraints on where time counts |
| cast spells | `CastSpell` |
| several things at once | `Composite`, `QuestAssetIds` (ids or inline quests), `"Operator": "And"` or `"Or"` |
| one step after another | a chain: each step's `SuccessfulRewards` holds a `GrantQuest` of the next |

Always ask when the wish fits several rows:

- "Collect N X": "Should items the player already has count (Gather), only what they pick up from
  now on (PickupItem), or only what they harvest by hand from plants (InteractivelyPickup)?"
- Several steps: "All at once in any order (Composite), or one after another (chain)?"
- A place: ask for coordinates (the player reads them on the debug overlay) and a radius.
- "N in S seconds": "Should the count restart when the time runs out, so the player keeps trying
  (`Within`), or should the quest fail (`TimeLimit`)?"

Types from bridges (`Deliver`, `Dialogue`, `MMOSkillTree…`) need their bridge plugin on the
server: ask before using one.

## Item targets

Each counted item type names its target object its own way: `ItemToGather` for `Gather`,
`ItemToPickup` for `InteractivelyPickup`, `ItemToCraft` for `Craft`… Read the name in the type's
schema definition, never copy it from another type. The object takes one of four keys: `ItemId` (one item), `ResourceTypeId` (a family the game defines, such as
`Flowers` or `Meats`), `BlockTag`, or `Category` (a bench recipe category). Prefer a
`ResourceTypeId` when the user names a family ("15 flowers", "any meat"). Find the family on a
sample item rather than by its name: read one matching item, such as
`Server/Item/Items/Wood/Oak/Wood_Oak_Trunk.json`, and take a value of its `ResourceTypes` (logs are
`Wood_Trunk`) or its `Tags` (for `BlockTag`).

## Fields to set on every quest

- `Type`, the target and `TargetQuantity` (counted types).
- `TitleKey`, `ShortDescriptionKey`, `DescriptionKey` (texts below).
- `"AutoClaim": true` on each reward (not on the quest) unless the user wants it claimed from the
  journal.
- `AutoTrack: true` for a quest the player should see on the HUD at once.
- `"$Comment"`: one line on what the quest is for and how it is handed out.

## Texts

- `TitleKey`: a short title with a touch of flavour ("Spring Bouquet").
- `ShortDescriptionKey`: the action, the count and the place ("Pick 15 flowers"). Shown on the HUD.
- `DescriptionKey`: lore, one to three sentences, never restating the action.
- None of them mentions anti-abuse, counters, key bindings, scope or player count ("together",
  "the whole server"), nor a time limit: the journal draws constraints on their own lines.

## Reading a schema definition

`schemas/common.json` weighs megabytes: never read it whole. Print a definition, one line per
field, from the skill directory (Node only, no install):

```bash
node scripts/schema.mjs OpenQuestAsset       # every quest Type and its definition
node scripts/schema.mjs Gather               # the fields of a Type (every definition sharing it)
node scripts/schema.mjs OpenDialoguesTarget  # a definition named in a field's type
```

## Composite crafting

Use And to require different outputs and Or to accept one of several recipes. This quest asks
for a crude hoe and either a crude pickaxe or a crude hatchet. Each Craft step counts its named
output, so check that the target game and dependency versions provide its recipe.

    {
      "Type": "Composite",
      "Operator": "And",
      "QuestAssetIds": [
        {
          "Type": "Craft",
          "ItemToCraft": { "ItemId": "Tool_Hoe_Crude" },
          "TargetQuantity": 1
        },
        {
          "Type": "Composite",
          "Operator": "Or",
          "QuestAssetIds": [
            {
              "Type": "Craft",
              "ItemToCraft": { "ItemId": "Tool_Pickaxe_Crude" },
              "TargetQuantity": 1
            },
            {
              "Type": "Craft",
              "ItemToCraft": { "ItemId": "Tool_Hatchet_Crude" },
              "TargetQuantity": 1
            }
          ]
        }
      ]
    }

Add the journal text keys to the outer quest. Use separate named child assets if you need to
reuse the steps elsewhere.
