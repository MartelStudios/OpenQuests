# AdventureQuests_Penguin

## Identity

- **Id:** `AdventureQuests_Penguin` (AdventureQuests pack), named "Pim", epithet "Stray penguin" / "Pingouin égaré".
- **Uniqueness:** `Alive`, **Scope:** `World`: one at a time in each world, drawn again once his penguin is gone.
- **Map:** `WhenMet` (default), so the running quest leads to him.
- **Carrier:** `Penguin`, the wild animal of the frozen north (zone 3); worlds `instance-.*` excluded. The distribution overrides the role's own, empty interaction, without which no penguin ever draws him.
- **Support:** `AdventureQuests_PenguinPlush` is the plushie that speaks with his voice.

## Personality and voice

Chatty, curious and always hungry. The other penguins find him exhausting.

- "Psst. You, with the warm feet. Yes, I talk. The others find it exhausting."
- "Ideas first need fish."

## Wants

To see the festival of the south without melting. A plushie travels in his place.

## Backstory and relations

The merchant's grandfather met a talking penguin and nobody believed him. The plushie proves him right at the supper.

## Quests and rewards

A side story, given with the merchant's tale. Three quests in a row: `AdventureQuests_WinterPenguin` (meet him), `AdventureQuests_WinterPenguinFish` (deliver 5 `Food_Fish_Raw`),
`AdventureQuests_WinterPenguinPlush` (craft a `Deco_Penguin_Plush`, then deliver it, in that order). Last reward: `AdventureQuests_PenguinPlush`, whose "Lend me your breath" answer gives 5 minutes of breathing underwater
(`AdventureQuests_PenguinBreath`), every 10 minutes.

## Assets

- `OpenDialogues/Characters/AdventureQuests/Winter/AdventureQuests_Penguin{,Plush}.json`
- `OpenDialogues/CharacterDistributions/AdventureQuests/Winter/AdventureQuests_Penguin.json`
- `OpenDialogues/Routers/AdventureQuests/Winter/AdventureQuests_Penguin.json`: the line of the running quest (the quests only run from December 1 to January 5), thanks after the last, a squawk otherwise.
- `OpenDialogues/Dialogues/AdventureQuests/Winter/AdventureQuests_WinterPenguin*.json`, `AdventureQuests_PenguinPlush.json`
- `OpenQuests/Quests/AdventureQuests/Winter/AdventureQuests_WinterPenguin*.json`
- `Item/Items/AdventureQuests/AdventureQuests_PenguinPlush.json`, `Entity/Effects/AdventureQuests/AdventureQuests_PenguinBreath.json`
- Lang keys `penguin` and `plush` in `Languages/*/adventurequests/winter.lang`.

## Decision log

- 2026-12-19: `Alive` per world, so one talking penguin at a time; he lives all year but only offers the quest in season (user).
- 2026-12-19: the plushie gives 5 minutes of breath every 10 minutes through its dialogue, like Grizzle's way up (user).
- 2026-12-19: one quest at a time, each handed out by Pim in conversation; the idea is only told once he has eaten (user).
- 2026-12-19: his quests are a legend the merchant tells, beside the road to the snowman and the supper (user).
