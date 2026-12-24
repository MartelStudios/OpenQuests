# AdventureQuests_GoblinScientist

## Identity

- **Id:** `AdventureQuests_GoblinScientist` (AdventureQuests pack).
- **Uniqueness:** `Forever`, **Scope:** `Universe`.
- **Map:** `Always`: the lab foreman is who a newcomer looks for, so the map shows her as soon as an NPC carries her.
- **Carrier:** `Goblin_Scientist` ("Goblin Makinomagistra" / "Gobelin machinarque"), friendly and
  invulnerable, who directs the vanilla lab repairs.
- **Distribution:** `AdventureQuests_GoblinScientist`, filters `Role` and `World`
  `instance-(forgotten-temple-goblins|Forgotten_Temple-.*)`, weight 1, no empty weight.
- **Name:** drawn from `AdventureQuests_GoblinNames` (plain names, the same in every language), since a nameplate holds a name, not a
  title. A new draw can change it when she comes back as a visitor. "Makinomagistra" / "Machinarque"
  stays only the character's fixed name, shown when no name was drawn; quest texts call her by her epithet.
  **Epithet:** "Lab foreman" / "Contremaîtresse du labo", on the character. Her dialogues name her with
  `UseSourceCharacter`, so the drawn name shows.

## Personality and voice

A hurried, bossy engineer who scolds her workers and calls the player "tall one". Proud of the
Gateway, her masterpiece.

- "No power, no work, no nothing! Who let a tall one in here?"
- "The Gateway. My masterpiece. It pierces the Veil of Void, when it is not broken."
- "You there, not you, the other one! Stop hitting the pipe!"

## Wants

A working lab, and the Gateway open.

## Backstory and relations

Vanilla: once the gate flag is up and no device in her range is broken, she opens the Gateway,
walks through it and vanishes. She spawns again only as a visitor at 20 % of later spawns. Her
character is then released as `Removed`, not lost, and redrawn on her when she visits. Her arc ends
with her departure: every talk step is an `Or` with `LabAllRepaired`, so a finished lab settles
what she can no longer hear, and the chain goes on without her.

## Quests and rewards

`LabGenerator` grants `AdventureQuests_MeetScientist`, an `Or` of the `Accept` answer of
`ScientistGateway` and `AdventureQuests_LabAllRepaired` (`And` of all seven lab flags, with
`Visibility: WhenSuccessful` and `AnnounceOutcome: false`, so it shows only once it won; its flags stay `Never`).
Each repair below is a composite: `Lab<Device>Repair` (`ReachValue` on a `GameFlag` source), then an `Or` of
`Lab<Device>Talk` (`Dialogue` on `ScientistReport<Device>`, opened by her router once the repair is
done) and `LabAllRepaired`. In chapter `AdventureQuests_ForgottenTemple`.

| Quest | Flag | Reward | Grants |
|---|---|---|---|
| `AdventureQuests_LabGateway` | `goblin_lab_gate` | 1 dubious assembly | `LabTeleporter` |
| `AdventureQuests_LabTeleporter` | `goblin_lab_teleporter` | 100 scraps | `LabBoiler`, `LabEngine`, `LabCompressor` |
| `AdventureQuests_LabBoiler` | `goblin_lab_recipe_a` | 1 dubious assembly | `LabConsole` |
| `AdventureQuests_LabEngine` | `goblin_lab_recipe_b` | 2 dubious assemblies | `LabConsole` |
| `AdventureQuests_LabCompressor` | `goblin_lab_recipe_c` | 2 dubious assemblies | `LabConsole` |
| `AdventureQuests_LabConsole` | `goblin_breach_duration` | 5 void crystals, what a Deepworks fragment takes | `LabThrough`, back to the young Kweebec |

The three machines run in parallel. `LabConsole` is a plain `ReachValue` on a game flag, without a report: `MaxQuests`
1 keeps the three grants to one quest, and `RequiresQuest` on each machine holds its progress back
until all three are done. Each machine's report answers "What now?" with what
`ScientistRepairsLeft` picks from how many are done.

Descriptions point at the GoblinBreach chapter: silk from the nests (boiler), the Voidtaken Grizzly's
hide (engine), Voidhearts (compressor, console).

## Assets

- `OpenDialogues/Characters/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_GoblinScientist.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_GoblinScientist.json`
- `OpenDialogues/Routers/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_GoblinScientist.json`
- `OpenDialogues/Routers/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_ScientistRepairsLeft.json`
- `OpenDialogues/Dialogues/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_Scientist{NoPower,Gateway,Scold}.json`,
  `AdventureQuests_ScientistReport{Gateway,Teleporter,Boiler,Engine,Compressor}.json`,
  `AdventureQuests_ScientistLeft{Two,One,None}.json`
- `OpenQuests/Quests/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_MeetScientist{,Talk}.json`, `AdventureQuests_LabAllRepaired.json`
- `OpenQuests/Quests/AdventureQuests/ForgottenTemple/Lab/AdventureQuests_Lab{Gateway,Teleporter,Boiler,Engine,Compressor}{,Repair,Talk}.json`,
  `AdventureQuests_LabConsole.json`
- Lang keys in `Languages/*/adventurequests/forgottentemple.lang`, section `# Lab`

## Decision log

- 2026-11-03: carried by the vanilla scientist, quests around the lab repairs through a new
  `ReachValue` objective on a game flag, since a repair fires no event (user).
- 2026-11-03: the lab quests sit in the ForgottenTemple chapter (the lab is in the temple, and the
  GoblinBreach chapter is a positioned graph built from `GrantQuest` links).
- 2026-11-04: name tag "Machinarque", kept over an invented name (user).
- 2026-11-04: repairs chained through reports to her, so the journal leads to her dialogues; gateway, teleporter, then three machines in parallel converging on the console (user).
- 2026-11-04: a finished lab settles the reports she can no longer hear, since flags are universe wide and repairs come in any order (user).
- 2026-11-04: no special case for a repair another player made (user).
- 2026-11-05: her lines and quests name items and places as the game's own lang files do: "le portail", "Néant", "montage douteux" (user).
- 2026-11-05: `LabAllRepaired` silent as well as hidden: each of its flag steps otherwise announces the lab repaired at every single repair.
- 2026-11-05: nameplates hold names, not titles, as long as Hytale cannot translate them: she draws a random name like the other characters (user).
- 2026-11-05: compressor quest titled "Sous pression" / "Under pressure", her gateway report opens with "Il vit, mon portail vit !" (user).
- 2026-11-05: quest texts name her by her translated function, "la contremaîtresse du labo" / "the lab foreman", since her nameplate is now a random name (user).
- 2026-11-05: `LabAllRepaired` listed once it succeeded, so a player arriving in a repaired lab reads why the quest ended instead of a `0/1` (user).
- 2026-11-07: nameplates now show in each player's language (`TranslatedNameplate`); she keeps a drawn name, a plate still shows one text, never name and title together (user).
- 2026-11-29: `CompassRange` 30, so the "quest to give" mark and the character's own icon show on the compass within 30 blocks (user).
- 2026-12-15: rewards raised so the quest pays more than it takes and gives a lot worth using; items named by the dialogues kept (user asked for the review, amounts are the agent's call).
