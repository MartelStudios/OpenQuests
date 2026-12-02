# Characters and dialogues

An NPC who speaks, hands out a quest or takes items needs three mods on the server: OpenDialogues,
OpenQuests and the OpenQuestsDialogues bridge. Field detail: `docs/opendialogues.md` (Writing
dialogues, Routers, Characters) and the schemas `OpenDialogue*.json`; bridge types are in
`common.json` (`OpenQuestsDeliverAsset`, `OpenQuestsDialogueAsset`, `OpenDialoguesAssignQuestAction`,
`OpenDialoguesRequiresQuestCondition`…). See the smith in the example pack for one commission and the [farmer](multi-quest-npc.md) for several.

## What to write

| Asset | Folder under `Server/` | Holds |
| --- | --- | --- |
| Character | `OpenDialogues/Characters/` | name, epithet, uniqueness, `Traits` (the dialogue or router opened on F) |
| Distribution | `OpenDialogues/CharacterDistributions/` | which NPCs carry the character: `Filters` and weighted `Characters` |
| Router | `OpenDialogues/Routers/` | which dialogue F opens, from quest state or history |
| Dialogue | `OpenDialogues/Dialogues/` | `Pages` and `Responses` with `Actions` |
| Text list | `OpenDialogues/TextLists/` | names drawn per NPC, for a crowd of villagers each named differently |
| Quest | `OpenQuests/Quests/` | `Deliver`, `Dialogue`, or any type with a `NearCharacter` constraint |

A quest started from a dialogue answer (`AssignQuest`) needs no assignment.

## Where the NPC stands

A character rides on NPCs the game already spawns; nothing places a new NPC. Ask which one:

| The user says | Distribution |
| --- | --- |
| "in the village" (Kweebec village, Feran camp) | `Group` filter on the villagers' group (`Kweebec_Civilian`, `Feran_Civilian`), for example `{ "Type": "Group", "Groups": ["Kweebec_Civilian"] }`, plus `{ "Type": "World", "Worlds": ["instance-.*"], "Not": true }` to stay out of instances |
| one kind of NPC anywhere | `Role` filter on its role (`Server/NPC/Roles/**/<Role>.json`) |
| a region | add a `Zone` or `Biome` filter |
| "this NPC here", one the admin spawned | no distribution needed: the admin looks at it and runs `/oc assign <Character>` |

- One named NPC ("the blacksmith"): `"Uniqueness": "Alive"` (one per world, not per village;
  drawn again when it dies) and a fixed `Name`. `"Scope": "Universe"` for one across every world.
- Many villagers sharing a role: `"Uniqueness": "None"` and a `Name` trait drawing from a text list.
  A character may hold only that trait: named, silent.
- A crowd with a few key NPCs: one distribution, the unique characters at a low weight and the
  plain villager at the rest. A unique one already held leaves the draw, so the others share its
  weight and every NPC still gets a name.
- Rare among villagers: an entry without `Character` is the chance to draw nobody,
  `[{ "Character": "…", "Weight": 1 }, { "Weight": 9 }]`.
- NPCs that already react to F (merchants, quest givers) never draw, unless the distribution sets
  `"OverrideInteraction": true`.
- NPCs draw when they enter the world: in a world already explored, test with `/oc assign`.

## Before, during, after a quest

F opens the character's router. Write one route per quest state, in this order, and a dialogue for
each:

```json
{
  "Selector": {
    "Type": "Sequence",
    "Routes": [
      { "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_IronForTheSmith", "States": ["InProgress", "Successful"], "Min": 0, "Max": 0 },
        "Then": { "Dialogue": "MyPack_SmithOffer" } },
      { "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_IronForTheSmith", "States": ["InProgress"] },
        "Then": { "Dialogue": "MyPack_SmithWaiting" } }
    ],
    "Default": { "Dialogue": "MyPack_SmithThanks" }
  }
}
```

1. **Before** (`Min` 0, `Max` 0: no such quest running or won): the offer. An answer runs
   `{ "Type": "AssignQuest", "Quest": "<quest id>" }` then `{ "Type": "Close" }`; another just closes.
2. **During** (`InProgress`): an empty-handed reminder with a closing answer.
3. **After** (`Default`): thanks, small talk. Thanks once, then small talk: a third route
   `{ "Type": "Opened", "Dialogue": "<thanks dialogue>", "Min": 0, "Max": 0 }` leading to the
   thanks, and `Default` to the small talk.

The during route is required even for a `Deliver` quest: the delivery takes F over only while the
player carries an item it still misses. Empty-handed, F reaches the router, and without that route
the player is offered the quest again.

For repeatable commissions, put the running reminder first. Use the bridge's `QuestCooldown`
condition to route to a come-back-later line while the delay runs. The cooldown condition passes
outside the delay, so use `"Not": true` for that line. Match its duration and end/start choice to
the quest constraint: the condition uses Since, while the constraint uses From.

`RequiresQuest` `States`: `InProgress`, `Successful`, `Failed`, `Abandoned`. Other conditions
(`Opened`, `Answered`, `Inventory`, `Holding`, `NearNpc`…) are in `docs/opendialogues.md`, Routers.

## Dialogues

```json
{
  "Character": "MyPack_Smith",
  "UseSourceCharacter": true,
  "Pages": [ { "Text": "mypack.dialogue.smith-offer.page1" } ],
  "Responses": [
    { "Text": "mypack.dialogue.smith-offer.accept", "Actions": [
      { "Type": "AssignQuest", "Quest": "MyPack_IronForTheSmith" }, { "Type": "Close" } ] },
    { "Text": "mypack.dialogue.smith.bye", "Actions": [ { "Type": "Close" } ] }
  ]
}
```

- `Character` names the speaker; `UseSourceCharacter` shows the NPC actually talked to, with its
  drawn name. Set both.
- Every response ends the conversation (`Close`, or `Open` another dialogue). Answers that do
  nothing else still need `Close`.
- One to three pages of one or two sentences each; answers are short, in the player's voice.
- Leave `Display` and `Title` out: the server owner picks the display, and the character name
  already heads the dialogue.
- Actions: `Close`, `Open` (`Dialogue` or `Router`), `Command`, `OpenBarterShop`, and from the bridge
  `AssignQuest`, `Deliver`, `SetQuestState` (`Quest`, `State`: end a quest from an answer),
  `UseCharacter`.

## Bridge quests

| The user says | Quest |
| --- | --- |
| bring, give, deliver items to someone | `Deliver`: `Character`, `Items: [{ "Item": { "ItemId": … }, "Quantity": 10 }]`. Items are taken from the inventory; `Gather` would only count them |
| talk to someone, tell them, ask them | `Dialogue`: `Character`, optionally `Dialogue` and `Answer` (a response `Id` or its position from 1), `TargetQuantity` 1 |
| do X near someone | any type plus `{ "Type": "NearCharacter", "Character": …, "Radius": 30 }` in `Constraints` |

A "go talk to X" step: a `Dialogue` quest on X, its `Dialogue` being the one X's router shows at
that point; it succeeds when the player opens it.

`Deliver` takes an optional `Dialogue` replacing the generated handoff screen: an object naming
a dialogue or a router, `{ "Dialogue": "<id>" }` or `{ "Router": "<id>" }`, never a bare string.
Set it on the Deliver step for an authored handoff. Give that dialogue an answer with actions
`{ "Type": "Deliver", "Quest": "<quest id>" }` then `{ "Type": "Close" }` . F reaches this
handoff first while the player carries any item still owed. A partial turn-in takes the available
matching items up to the amount owed. The next empty-handed F reaches the router reminder. The
quest title can use `{giver}` for a named giver.

Total delivery progress is the sum of `Items[].Quantity` . Omit the inherited `TargetQuantity` on
Deliver. `Target: Character` (the default) matches the specified `Character` . `GiverCharacter`
matches the giver's character and `GiverNpc` matches the specific quest giver. Dialogue and
NearCharacter share these target modes.

`OpenBarterShop` references a native shop ID. This skill ships quest and dialogue schemas. For a
one-time exchange, use a Deliver quest with an auto-claimed item reward.

## Lang keys

In the pack's lang file, next to the quest keys:

```
character.smith.name = Brannoc
character.smith.epithet = Smith
dialogue.smith-offer.page1 = My forge has been cold for a week.
dialogue.smith-offer.accept = I'll find you some iron.
```

Character `Name`, `Epithet`, page and response `Text` are keys with the file prefix
(`mypack.character.smith.name`). A text list holds plain names, no keys needed.

## Testing in game

- `/oc assign <Character>` while looking at an NPC, then F on it.
- `/od open <router or dialogue>` opens one without an NPC.
- `/odialogues history reset <player>` and abandoning the quest start the before route again.
