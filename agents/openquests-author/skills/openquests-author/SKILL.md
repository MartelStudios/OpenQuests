---
name: openquests-author
description: Use when someone wants a Hytale quest or a talking NPC made with the OpenQuests or OpenDialogues mods, described in plain words ("a daily quest to collect 15 flowers", "a blacksmith who asks for 10 iron bars", "the guard talks differently once the quest is done"), or wants to write, translate or fix quest, assignment, character, dialogue, router or .lang assets in an asset pack, including an asset that fails to load on the server.
---

# OpenQuests author

Turn a quest described in plain words into assets in the user's asset pack: a quest, the assignment
or the NPC that hands it out, what that NPC says, and the texts in each language. Then prove the
pack loads.

Ground truth, read the section you need rather than guessing a field:

- `docs/openquests.md`: the OpenQuests README (types, rewards, constraints, assignments, texts).
- `docs/opendialogues.md`: the OpenDialogues README (dialogues, routers, characters, the bridge).
- `schemas/<Asset>.json`: one JSON schema per asset, every field
  described. `OpenQuestAsset.json` for quests, `OpenQuestAssignment.json`, `OpenDialogue*.json`,
  `common.json` for shared definitions such as `NPCGroup` and the bridge types. Read them with
  `node scripts/schema.mjs <Type or definition>`, never whole: see
  [reading a schema](references/quests.md#reading-a-schema-definition).
- `references/examples/`: a daily quest with its assignment, and a smith with his character,
  distribution, router, dialogues and delivery quest, plus a two-tier farmer.

A field, type or enum value that appears in none of these does not exist. Never invent one.

## Flow

1. **Find the pack.** A pack is a folder (or zip) with a `manifest.json` and a `Server/` folder.
   Ask where it is, or offer to create one ([pack layout](references/pack-layout.md)). Read its
   manifest and the assets already there: reuse its id prefix, its lang files and its style.
2. **Interview.** Ask what the user has not said, a few questions per message, each with the
   choices and your recommended answer. What they said is decided: "when they connect" is a
   `PlayerConnect` trigger, whatever you would have picked. Order:
   - the action and its target: [quest types](references/quests.md), ask when the type is ambiguous;
   - quantity, place, time limit, repeat (daily, weekly): [constraints](references/rewards-constraints.md);
   - rewards: [rewards](references/rewards-constraints.md);
   - who gets it and when: [assignments](references/assignments.md), or an NPC who offers it;
   - an NPC in the request ("a blacksmith", "the guard", "talk to", "bring to"): who speaks, which
     NPCs carry them and where, what they say before, during and after the quest:
     [characters and dialogues](references/characters-dialogues.md), or the
     [multi-quest NPC pattern](references/multi-quest-npc.md);
   - languages, and whether they write the texts or you draft them.
3. **Resolve game ids.** Every item, block, NPC role, effect, drop list or sound is an id from the
   game. See [game ID lookup](references/validation.md#game-ids). Show the user the ids you picked with their
   in-game names when the choice was yours ("Flowers" family = 40 items: tulips, daisies…).
4. **Write the assets** ([pack layout](references/pack-layout.md)): the quest, the assignment or
   the character with its distribution, router and dialogues, a lang file per language. Put a
   one-line `"$Comment"` in each asset saying what it is for: the server ignores that key, and the
   next author reads it.
5. **Validate** ([validation](references/validation.md)) with the server-free preflight first, then confirm
   the pack loads on a test server.
6. **Report**: the files written, how a player meets the quest, how to test it in game
   (`/oquest create player <assetId>`, or for an NPC `/oc assign <Character>` while looking at one
   and F), and what you assumed.

## When you cannot solve it

A server error you cannot fix from the docs and schemas, a feature OpenQuests lacks, or a doc or
schema that contradicts what the server does: stop guessing. Tell the user, and offer a
pre-filled GitHub issue holding everything a maintainer needs to reproduce it without asking
back: see [reporting a problem](references/report.md).

When no quest type counts the action the user wants (a catch from another mod, a custom event),
say so before writing anything. Offer the closest type with its limit, or a `[mod feature]` issue.
A user who writes their own mod can add a quest type in Java: point them to the "Extending"
section of `docs/openquests.md`. Writing that code is outside this skill.

## Common mistakes

| Mistake | Right |
| --- | --- |
| An id that "sounds right" (`Gold_Ingot`) | The file name in Assets.zip (`Ingredient_Bar_Gold`) |
| `IN_PROGRESS`, `OR` | Enums in CamelCase, as the schema lists them: `"InProgress"`, `"Or"` |
| Scope or trigger fields on the quest | Who and when live in an `OpenQuestAssignment` |
| `ShortDescriptionKey` telling the story | Short = action, count and place; `DescriptionKey` = lore only |
| Lang key without its file prefix | `quest.x.title` in `myquests.lang` is `myquests.quest.x.title` in the asset |
| "Daily" as a `Schedule` alone | Daily per player uses `"Constraints": [{ "Type": "Cooldown", "Seconds": 86400 }]` on the quest and a trigger that offers it again; see [assignments](references/assignments.md) |
| A router with only before and after routes | Add the `InProgress` route: empty-handed, F skips the delivery and reaches the router, which offers the quest again |
| An assignment for a quest an NPC offers | The dialogue answer `AssignQuest` hands it out; no assignment |
| `Gather` for "bring it to the smith" | `Deliver`: it takes the items; `Gather` only counts them |
| A response with no `Close` | Each answer ends with `Close` or `Open` |
| `AutoClaim` on the quest | On each reward: `{ "Type": "Item", …, "AutoClaim": true }` |
| `ItemToGather` on a type that is not `Gather` | The target key the type's schema definition names (`ItemToPickup`…) |
| `&lt;b&gt;` or `<` in a .lang file | Raw markup: `<b>…</b>`, `\n` |
| Description repeating the count or the reward | Lore only; the HUD and the journal already show both |
| `Unused key(s)` warning shrugged off as `VALID` | The key is ignored by the server: fix it |
| Calling it done after writing | Done when validation passes |
