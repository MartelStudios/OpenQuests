# Agent notes

Project rules for coding agents working in this repo. Generic Hytale platform lessons live in the Agents repo's `hytale` skill.

## Shape

- Two CurseForge projects, all plural: OpenQuests (`quests`) and OpenQuests Examples. OpenQuests Core (1678101) was merged into OpenQuests in v6; its project is kept as a pointer, to become OpenSeries if a shared library ever has three real users. A dependency targets a project and pulls its main file, so a pack like Undercover can depend on the plugin without the shipped quest line. Version floors go in the pack's generated `manifest.json`, hardcoded.
- Integration packs for other mods are Gradle subprojects `mods/<mod>`, each its own plugin and CurseForge project, `compileOnly` against `:quests`, using public API only. Release wiring waits until the pack has a type. The MMOSkillTree pack is planned to leave the repo after its first release, since building it on every unrelated OpenQuests release feels wrong.
- OpenDialogues lives in `dialogues/` (own `dialogues_version`, tag `dialogues-v<x>`). Bridges to OpenQuests are `mods/` plugins holding bridge code only.
- OpenSeries is the umbrella brand of OpenQuests, OpenDialogues and any future mod compatible with them. A pack serving several of them is named `OpenSeries <Thing>` (OpenSeries Cinematic Theme). The OpenQuests Core project may still take the name.

## Design rules

- No scope or distribution field on `OpenQuestAsset`: who gets a quest, when and where is a separate asset (`OpenQuestAssignment`) or a service beside it. Quests know nothing of their scope.
- Exercise features through real example quest lines a player would enjoy, never a dev-only test pack; pure logic stays in unit tests.
- The OpenQuests and OpenDialogues jars ship no content: examples go only in the OpenQuestsExamples zip.
- Codec type ids of the core are bare (`Open`, `Chat`); extensions and bridges prefix theirs. Classes the asset editor schema names carry the mod name (`OpenQuestsDialogueAsset`).
- Never add Endgame & QoL to git or to the build: examine its jar from a download only. Keep third-party mod analyses and inventories (decompiled code, drop tables, internal classes) outside this public repo. Keep references to a third-party mod within its own integration pack.
- Design specs and plans go under `docs/superpowers/` (git-ignored), never committed.

## Quest texts

- Titles and descriptions state the objective with a touch of flavour, nothing else: no anti-abuse rule, no counting mechanic, no key binding, no scope or player count.
- `ShortDescriptionKey` names the action, count and place ("Kill 10 goblins in the Goblin Breach"); `DescriptionKey` stays lore and never restates the action. New example quests get both.
- Name items exactly as the game's translation does (`items.<ItemId>.name` in `Server/Languages/<lang>/server.lang` of the Assets zip, typographic apostrophes included), so players find them in inventory and benches. The game ships no Italian file: keep our Italian names consistent. Check an item has a recipe before a quest asks to craft it.

## Versioning

- Any breaking change (saved progressions, asset JSON, lang keys) means the next major version. Say so before proposing one, and batch them.
- Changing an existing asset's `Type` breaks in-progress saves: nothing drops a saved quest whose asset changed class.

## Merging

- `main` requires the `build` check and a branch up to date with it; auto merge is off and merged branches are deleted.
- Rebase, build, push and stacks follow the Agents repo's `git-workflow` skill. Then `gh pr create --base main`, and once `build` passes, `gh pr merge N --merge --subject "Merge pull request #N from MartelStudios/<branch>" --body ""`.

## Test runs

- Never delete or rename a quest asset while the user's server runs: hot reload crashes every world holding that quest.
- When the main checkout runs the user's server, work in a separate worktree.
- An OpenDialogues character's NPC uuid is in `universe/resources/OpenDialoguesUniqueCharacters.json`; locate it with `/entity dump --entity=<uuid>`.
- A copied universe can hold a character claim `Consumed: true`: OpenQuests Dialogues then fails every quest aimed at that character on creation. `/ocharacters reset dead` frees it.

## Runtime pitfalls

- `QuestLoadedEvent` fires inside `registerQuest`, before `assignQuest` adds the player and before the quest reaches the player store (queued). A listener failing a quest there finds no holder; a quest failed with nobody is never saved yet its id lands in the store. Check new quests on `QuestAddedToPlayerStoreEvent` instead (OpenQuestsDialogues `LostCharacterQuests`).
- The Node Editor cannot be extended beyond world generation, so OpenDialogues dropped it for native Asset Editor declarations.

## Cinematic dialogue display

- Modelled on Endgame & QoL's dialogue look: full-width bottom group on a vertical black gradient, a white band texture with HorizontalBorder 180 tinted dark gold as hover background, `FontName: "Secondary"` uppercase names with LetterSpacing. OpenSeries Cinematic Theme pack (`mods/cinematic`) `Cinematic/Dialogues/CinematicPage.ui`; textures both Cinematic looks draw live once in `Cinematic/Shared/`.

## CurseForge page

- `docs/curseforge/openquests.md` sells the mod: concise, no upgrade or migration sections, no field-by-field or API detail (that is the README). Add at most a line or a table row per feature. In a table, write `<quest>` raw inside `<code>`, and never a bare `|` in a cell. The user pastes it by hand.
- The CurseForge file changelog comes from `docs/changelogs/<changelog>/<version>.md` (folder names in the `changelog` keys of `release.yml`), merged before the release runs. The workflow adds the GitHub release link below it, and publishes the link alone when the file is missing.

## Character sheets

- Each NPC character (`OpenDialogueCharacterAsset`, examples or real content) has one sheet `docs/characters/<CharacterId>.md`, in English: identity (id, uniqueness, scope, carrier NPC, distribution), personality and voice with sample lines, wants, backstory and relations, quests given and rewards, the assets implementing it, and a decision log.
- Before changing a character's assets, dialogues or quests, read its sheet, create it if missing, and append the decisions in the same commit as the change.
- Packs share carrier roles. A pack with a few unique characters (`Alive` or `Forever`) draws first with a higher `Priority` and a blank entry: it places them in the first village a player finds, then only draws blanks and falls through to the repeating characters of Adventure Quests. Living World Quests uses `Priority` 20 on Kweebec saplings, patrols and shopkeepers, above `AdventureQuests_KweebecFarmer` at 10. At equal priority ties go by asset id, `AdventureQuests_` first.
