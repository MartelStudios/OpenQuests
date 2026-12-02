# Pack layout

An asset pack is a folder (zipped to share it) placed in the server's `mods/` folder.

```
MyQuests/
  manifest.json
  Server/
    OpenQuests/Quests/MyQuests_SpringBouquet.json
    OpenQuests/Assignments/MyQuests_SpringBouquetDaily.json
    OpenQuests/ChapterGroups/MyQuests_Adventure.json
    OpenQuests/Chapters/MyQuests_Village.json
    NPC/Groups/MyQuests_Villagers.json
    OpenDialogues/Characters/MyQuests_Smith.json
    OpenDialogues/CharacterDistributions/MyQuests_Smith.json
    OpenDialogues/Routers/MyQuests_Smith.json
    OpenDialogues/Dialogues/MyQuests_SmithOffer.json
    Languages/en-US/myquests.lang
    Languages/fr-FR/myquests.lang
```

## manifest.json

```json
{
  "Group": "MyName",
  "Name": "MyQuests",
  "Version": "1.0.0",
  "Description": "Quests for my server.",
  "Authors": [{ "Name": "MyName" }],
  "ServerVersion": "*",
  "Dependencies": { "MartelStudios:OpenQuests": "^5.7.0" },
  "IncludesAssetPack": true
}
```

A pack with characters or dialogues also depends on the other two mods:

```json
  "Dependencies": {
    "MartelStudios:OpenQuests": "^5.7.0",
    "MartelStudios:OpenDialogues": "^3.0.1",
    "MartelStudios:OpenQuestsDialogues": "^2.0.0"
  },
```

Ask the user for the `Group` and author name (theirs or their server's), and use the versions
they run as the dependency floors. An existing pack keeps its own manifest: add a missing
dependency, change nothing else.

## Ids and files

- An asset's id is its file name without `.json`, whatever subfolder holds it, and is unique
  across every pack: prefix it with the pack name (`MyQuests_SpringBouquet`). Each `_` part starts
  with a capital letter, even when the pack folder is lowercase: the server warns
  `has incorrect format! Expected: 'MyQuests_…'` otherwise.
- Subfolders under each asset folder are free: group a quest line or a village in one.

## Journal chapters

A chapter group provides a translated NameKey and an Order. Chapters use Group to reference
that ID, with their own NameKey and Order. In Quests, give each entry a Quest and a Position
with X for column and Y for row. Put parallel tracks in separate rows and successive steps in
later columns. The journal draws graph links from GrantQuest rewards. See the example pack's
Farm chapter and the Chapters section in docs/openquests.md.

## Lang files

- `Server/Languages/<locale>/<file>.lang`, one `key = text` per line, `#` for comments. Locales
  such as `en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-BR`; `en-US` is the fallback, always write it.
- Name the file in lower case, usually the pack name. The file name prefixes every key: `quest.spring-bouquet.title` in `myquests.lang` is referenced
  as `myquests.quest.spring-bouquet.title` in the asset.
- Keys: `quest.<kebab-name>.title`, `.short`, `.description`; `character.<name>.name`,
  `.epithet`; `dialogue.<dialogue>.page1`, `.<answer>`. Same keys in every locale.
- UTF-8, accents written as they are (`é`, `ü`).
- Markup in texts: `\n`, `<i>`, `<b>`, `<color is="#e0b25a">`.

Working files: `references/examples/`.
