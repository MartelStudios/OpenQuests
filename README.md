# OpenSeries

Quests, dialogues and interface mods for Hytale servers, by MartelStudios.

**[Documentation](https://docs.martelstudios.net)** · [Discord](https://discord.gg/vtgfpA9nPQ) · [CurseForge](https://www.curseforge.com/hytale/mods/openquests)

![Hovering over quests in the journal highlights the links between them](docs/images/curseforge/coffer-hover-hd.gif)

Give your players a story to follow: a journal, an on-screen tracker, characters who hand out quests
and remember the answers. Quests and dialogues are written in the Asset Editor or in JSON, without
code. Java mods can add their own objectives, rewards and screens.

## Start here

| I want to | Read |
| --- | --- |
| Install OpenQuests on my server | [Installation](https://docs.martelstudios.net/start-here/installation/) |
| Write a quest | [Your first quest](https://docs.martelstudios.net/start-here/first-quest/) |
| Make an NPC talk | [Your first character](https://docs.martelstudios.net/tutorials/first-dialogue/) |
| Change the look | [Your first theme](https://docs.martelstudios.net/tutorials/first-theme/) |
| Build on it in Java | [Java API](https://docs.martelstudios.net/developers/java-api/) |

## Mods

| Folder | Mod | Role |
| --- | --- | --- |
| `quests` | [OpenQuests](https://docs.martelstudios.net/openquests/how-it-works/) | Quests, journal, tracker and rewards |
| `dialogues` | [OpenDialogues](https://docs.martelstudios.net/opendialogues/writing-dialogues/) | Conversations and characters |
| `mods/openquestsdialogues` | [OpenQuests Dialogues](https://docs.martelstudios.net/openquests-dialogues/overview/) | Links quests and dialogues |
| `menu` | [OpenMenu](https://docs.martelstudios.net/interface/openmenu/) | One menu for every mod |
| `settings` | [OpenSettings](https://docs.martelstudios.net/interface/opensettings/) | One settings screen for every mod |
| `navigation` | [OpenNavigation](https://docs.martelstudios.net/opennavigation/getting-started/) | Remembers where players are in your screens |
| `notifications` | [OpenNotifications](https://docs.martelstudios.net/interface/opennotifications/) | Banners that wait for their turn |
| `mods/cinematic`, `mods/neon` | [Themes](https://docs.martelstudios.net/interface/themes/) | Cinematic and Neon |
| `mods/adventurequests` | [Adventure Quests](https://docs.martelstudios.net/integrations/adventure-quests/) | Over 300 ready-made quests |
| `mods/livingworldevents` | [Living World Quests](https://docs.martelstudios.net/integrations/living-world-quests/) | Quests for Living World Events |
| `mods/cozytalesfishing` | [Cozy Fishing Quests](https://docs.martelstudios.net/integrations/cozy-fishing-quests/) | Quests for Cozy Tales: Fishing |
| `mods/mmoskilltree` | [OpenQuests MMOSkillTree](https://docs.martelstudios.net/integrations/mmoskilltree/) | Quests and rewards for MMO Skill Tree |

## Contributing

You need Java 25. Run the build before you open a pull request:

```bash
./gradlew build
```

If `verifyReleaseArtifacts` fails on jars left by an earlier version, run `./gradlew clean build`.

Start a development server with every mod:

```bash
./gradlew runAllMods
```

Each run rebuilds `run/mods/`, so the files mods write there are reset, except the OpenSettings choices.
`-PwithMmoSkillTree`, `-PwithLivingWorldQuests` and `-PwithCozyFishingQuests` add the integrations.

The documentation is in [`website`](website), in Markdown. To preview it, with Node.js 24:

```bash
cd website
npm ci
npm run dev
```

More for contributors: the [technical reference](docs/reference.md), with the
[database tests](docs/reference.md#building), and the [model](docs/model.md).

## Support

Tips are welcome on [Ko-fi](https://ko-fi.com/martelstudios). The mods stay free either way.

## License

MIT, see [LICENSE](LICENSE).
