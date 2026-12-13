# OpenQuests

⚔️ **A complete quest system for your Hytale server. Build quest lines in the Asset Editor, and your players get goals, a journal, a tracker and rewards to chase.**

No code required. Works in multiplayer and singleplayer, on new or existing worlds.

[![Discord](<https://img.shields.io/badge/Discord-Join Server-5865F2?style=for-the-badge&logo=discord&logoColor=white>)](https://discord.gg/vtgfpA9nPQ) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MartelStudios/OpenQuests)

***

## 📦 Content packs

Want to see it in action? Install a pack next to OpenQuests: ready-made quest lines, in English and French, handed to your players as soon as the server starts. Click a pack to open its page.

[![Adventure Quests: 200+ quests for vanilla Hytale](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/adventurequests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/adventure-quests) [![Living World Quests: quests for Living World Events](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/livingworldquests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/living-world-events-quests) [![Cozy Fishing Quests: quests for Cozy Tales: Fishing](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/cozyfishingquests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/cozy-fishing-quests)

## 🎨 Want a different theme?

Give the quest journal, the tracker and the settings screen another look. Click a theme to open its page.

[![Cinematic Theme: gold on black](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/cinematic-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-cinematic-theme) [![Neon Theme: neon blue over dark mist](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/neon-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-neon-theme)

***

## ✨ What you get

📝 **Everything in the Asset Editor.** Autocompletion, validation, and inline definitions so a whole chain fits in a single file.

🧩 **Quests made of quests.** A step is a quest like any other, with its own rewards. Nest them as deep as your story needs.

🔀 **Branching paths.** `OR` lets the player choose their way through a chapter, `AND` asks for everything.

📖 **A quest journal with chapters.** `/ojournal` sorts your quests into chapters drawn as a map of how they lead into one another, and opens again right where you left it.

📊 **A tracker HUD.** Titles, counters, nesting and timers. Players can hide or move it, and the server picks where it starts.

🎁 **Rewards to look forward to.** Items, the next quests, commands, a prize drawn at random, or a popup where the player picks their own.

🗺️ **Quests on the map.** Every running quest shows where to go on the world map, and the tracked one on the compass.

⏳ **Rules on any quest.** Time limits, worlds, cooldowns, caps: add them to any quest and combine them freely.

🌍 **Server-wide events.** "Kill 1,000,000 skeletons, together" is a single quest shared by the whole server.

🏷️ **Texts that name who asked.** A quest remembers who handed it out: `{giver}` in its title shows that name, and a `Text.<name>` tag fills any other `{name}`, so one quest reads right for every farmer and every crop.

🔔 **An ending you can hear.** A finished quest takes over the middle of the screen and plays the sound you choose.

🈯 **English, French and Italian included.** Every line of text is translatable.

***

## 📖 Chapters and the quest journal

![The journal's Chapters tab: the Adventure group unfolds, then The Forgotten Temple and The Goblin Breach open one after the other, each drawn as a graph of quest icons](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/journal-chapters.gif?raw=true)

Group your quests into **chapters**, and chapters into groups, each with its icon. A chapter is drawn as a map: every quest is a tile, and the arrows show which one opens the next.

![Hovering The restless dead shows its tooltip and lights its two branches, then hovering Knights of the crypt shows its own](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/journal-graph-tooltip.gif?raw=true)

*   **Hover a quest** to read where it stands and what it asks, with the path leading to it lit up.
*   **A map as big as you need:** scroll it both ways, or switch to a plain list of the chapter in one click.
*   **Three tabs:** _Chapters_, _Quests_ with a state filter and a search box, and _Rewards_, which turns gold when something waits to be collected.
*   **Rows that open** on the story, every objective with its counter, and the rewards on offer.
*   **Tracking from the journal:** put a quest, or a single step of a long chain, on the HUD in one click.

![From the quest list, a reward link opens Bomb throwers, then Boom powder, Bangsticks and The Voidtaken Grizzly, the trail folding its oldest steps; a click on the trail goes back one step](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/journal-quest-links.gif?raw=true)

*   **Chains you can walk through:** a reward or an objective naming another quest is a link, and the trail at the top takes you back.
*   **Secret quests:** show a quest as a "?" with unreadable runes until the player earns it, so nobody spoils your story.
*   **It remembers:** close the journal, open it again, and you are back on the same tab, chapter and quest.

![In edit mode, the Rune of fire tile is picked up and dropped one cell further right, then the edit is closed](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/journal-graph-edit.gif?raw=true)

**Lay chapters out in game.** Players allowed to edit get an _Edit_ button: pick a tile, drop it on another cell, and the chapter's file is written for you.

***

## 🎯 Quest types

| Type                                                     | Completes on                                                       |
| -------------------------------------------------------- | ------------------------------------------------------------------ |
| <code>Gather</code>                                      | Holding a quantity of an item                                      |
| <code>InteractivelyPickup</code>                         | Picking a quantity up by hand                                      |
| <code>Craft</code>                                       | Crafting a quantity of an item, whatever the recipe                |
| <code>Consume</code>                                     | Eating or drinking a quantity of an item                           |
| <code>CastSpell</code>                                   | Casting spells, any or named by rune or keyword                    |
| <code>DropItem</code>                                    | Throwing a quantity of an item out of the inventory                |
| <code>PickupItem</code>                                  | Picking a quantity of an item up, off the ground or by hand        |
| <code>BreakBlock</code>                                  | Breaking a number of blocks                                        |
| <code>PlaceBlock</code>                                  | Placing a number of blocks                                         |
| <code>UseBlock</code>                                    | Interacting with a block a number of times                         |
| <code>UseEntity</code>                                   | Interacting with NPCs of a group                                   |
| <code>KillNpc</code>                                     | Killing NPCs of a group                                            |
| <code>HitNpc</code>                                      | Landing hits on NPCs, by weapon, landed or blocked                 |
| <code>KillPlayer</code>                                  | Killing players, optionally a designated one                       |
| <code>LootNpc</code>                                     | Receiving an item that NPCs drop only for the quest                |
| <code>ReachLocation</code>                               | Entering a radius around a position, shown on the map and compass  |
| <code>ReachPath</code>                                   | Reaching a series of spots, in order or not: a parkour, a course   |
| <code>EnterWorld</code>                                  | Entering a world whose name matches a pattern                      |
| <code>OpenPage</code>                                    | Opening an interface, such as the quest journal                    |
| <code>ReachValue</code>                                  | A game flag or a count of memories reaching a value                |
| <code>TriggerVolume</code>                               | Entering trigger volumes, even in generated worlds                 |
| <code>Walk</code>, <code>Run</code>, <code>Sprint</code> | Covering a distance, or a time, at that pace                       |
| <code>Row</code>, <code>Sail</code>                      | Travelling by boat: at the oars only, or in either seat            |
| <code>Jump</code>                                        | Jumping a number of times                                          |
| <code>Wait</code>                                        | Spending a time in game, standing still included                   |
| <code>LoseStat</code>                                    | Spending points of a stat: health, stamina, mana, oxygen           |
| <code>Composite</code>                                   | Its children, combined with <code>AND</code> or <code>OR</code>    |
| <code>QuestState</code>                                  | Another quest reaching a state: a prerequisite                     |
| <code>NoOp</code>                                        | Nothing on its own: a command, a reward or your own plugin ends it |

Items and blocks are named by id, by tag, by family, such as any flower or any raw meat, or by crafting bench category. `"AntiAbuse": true` stops the same item thrown and picked up, or the same block placed and broken, from counting twice.

## 🎁 Rewards

| Type                    | Effect                                                      |
| ----------------------- | ----------------------------------------------------------- |
| <code>Item</code>       | Gives items                                                 |
| <code>GrantQuest</code> | Hands the next quests over: this is how a chain continues   |
| <code>Command</code>    | Runs a server command, as the console or as the player      |
| <code>Random</code>     | Draws one of its rewards, each with its own weight          |
| <code>Choice</code>     | Opens a popup where the player picks what they get          |
| <code>Effect</code>     | Puts an effect on the player, a food buff or a potion       |
| <code>Droplist</code>   | Rolls one of the game's drop lists, such as a dungeon chest |

![In the Rewards tab, Claim on The veilbound coffer opens a Choose your reward popup, and picking Greater Health Potion closes it](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/journal-reward-choice.gif?raw=true)

Rewards can be paid on success, on failure or on abandon, handed over at once or collected from the journal. If a reward cannot be delivered (full inventory, player offline), it waits. Nothing is lost.

## ⏳ Constraints

| Type                          | Effect                                                         |
| ----------------------------- | -------------------------------------------------------------- |
| <code>TimeLimit</code>        | Ends the quest after a number of seconds, failed or successful |
| <code>Deadline</code>         | Ends every quest from the asset at a set date                  |
| <code>Period</code>           | Only open between two days, once or every week, month or year  |
| <code>Within</code>           | Makes a count a combo: reach it in time or start again         |
| <code>InWorld</code>          | Only counts in some worlds; leaving can fail the quest         |
| <code>NearPosition</code>     | Only counts within a radius of a position                      |
| <code>EntityCondition</code>  | Only counts while sprinting, out of combat, under an effect…   |
| <code>RequiresQuest</code>    | Only counts once, or while, other quests stand as asked        |
| <code>MinPlayersOnline</code> | Only counts while enough players are online                    |
| <code>FailOnDeath</code>      | Dying fails the quest                                          |
| <code>Cooldown</code>         | At most once per period, a day for a daily quest               |
| <code>MaxQuests</code>        | A set number of times, or one at a time                        |

The journal shows them with the time left, and a timed quest gets a countdown bar on the tracker.

## 🌐 Who a quest belongs to

The same quest asset can be played five ways:

*   **👤 Player.** Everyone runs their own copy, at their own pace.
*   **🚪 World.** Shared by everyone inside a world, perfect for a dungeon: slay the boss, survive ten waves, light every brazier. Whoever is there at the end gets the reward.
*   **🗺️ Worlds.** One quest across every copy of a dungeon: a daily hunt counting every run of the day.
*   **🌍 Universe.** One counter the whole community pushes. This is where a quest becomes a server event.
*   **🤝 Team.** One quest per party or faction, shared by every member, online or not: invite friends and play a story together.

## 🎨 Make it yours

*   **Icons** on every quest, chapter and group, taken from any item or model of the game or your own pack.
*   **Two texts per quest:** a short line saying what to do, shown on the HUD, and a description that tells the story.
*   **Categories** colour-code quests in the journal: _Dungeon_, _Server event_, _Side quest_…
*   **Secret quests** appear only once earned, with `"Visibility": "WhenCompleted"`.
*   **Seasonal quests** show only during their period and vanish after it, with a `Period` visibility.
*   **Sounds** per outcome, from the game or your own asset pack.
*   **Auto-tracking** puts a quest on the HUD the moment it is handed out.
*   **Default titles** when you write none: a `Gather` quest reads _Gather 2 Sticks_ by itself.

***

## 🛠️ For server owners

### Installing

*   ⚔️ **OpenQuests**: this project, the quest types, rewards, journal and HUD
*   ⚙️ **[OpenSettings](https://www.curseforge.com/hytale/mods/opensettings)** (required): the `/settings` screen where players place their quest tracker and admins pick the themes
*   📦 **A content pack** (optional): the ready-made quest lines, listed above

Installing by hand? Drop OpenQuests in `mods/`. Nothing else to configure, and a missing reference or a loop between quests stops the server at boot with a clear reason, not in front of a player hours later.

### Writing a quest

Open it in the Asset Editor and change what you like, every field checked as you type:

![The Asset Editor on The veilbound coffer: Auto Track gets ticked and Target Quantity goes from 12 to 20](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/asset-editor-quest.gif?raw=true)

Underneath, a quest is a JSON asset, steps included:

```
{
  "Type": "Composite",
  "TitleKey": "quest.basics.title",
  "QuestAssetIds": [
    "GatherSticks",
    { "Type": "Craft", "ItemToCraft": { "ItemId": "Weapon_Sword_Crude" }, "TargetQuantity": 1 }
  ],
  "SuccessfulRewards": [
    { "Type": "Item", "ItemId": "Ingredient_Life_Essence", "Quantity": 25, "AutoClaim": true },
    { "Type": "GrantQuest", "Assignment": { "Source": { "Type": "OnDemand" }, "Line": "Continue", "QuestAssetIds": ["DefeatTheGuardian"] } }
  ]
}
```

An assignment, beside it, says who gets it and when: on connection, on entering a world, on a schedule, or when a dialogue, a reward or an item asks. Once or again and again, every quest listed or one drawn at random, always or by chance.

Rather describe it in plain words? The **openquests-author** skill writes the quest, its assignment, its NPC and its translations for Claude and other AI agents, then checks your pack loads. [See how to get it](https://github.com/MartelStudios/OpenQuests#writing-quests-with-an-ai-agent).

### Commands

| Command                                                                                                              | Effect                                                                       | Granted to                      |
| -------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------- | ------------------------------- |
| <code>/ojournal</code>                                                                                               | Opens the quest journal, also <code>/journal</code> and <code>/quests</code> | <code>hytale:Adventurer</code>  |
| <code>/oquest abandon &lt;quest&gt;</code>                                                                           | Abandons your matching quests                                                | <code>hytale:Adventurer</code>  |
| <code>/oquest complete &lt;quest&gt;</code>                                                                          | Completes them                                                               | <code>hytale:WorldEditor</code> |
| <code>/oquest fail &lt;quest&gt;</code>                                                                              | Fails them                                                                   | <code>hytale:WorldEditor</code> |
| <code>/oquest create player &lt;assetId&gt; &lt;player&gt;</code>                                                    | Hands a quest to a player                                                    | <code>hytale:WorldEditor</code> |
| <code>/oquest create world &lt;assetId&gt; &lt;world&gt;</code>                                                      | Shares a quest with a world                                                  | <code>hytale:WorldEditor</code> |
| <code>/oquest create universe &lt;assetId&gt;</code>                                                                 | Shares a quest with the whole server                                         | <code>hytale:WorldEditor</code> |
| <code>/oquest team invite</code>, <code>accept</code>, <code>rename</code>, <code>leave</code>, <code>members</code> | Manages your own team                                                        | <code>hytale:Adventurer</code>  |
| <code>/oquest team admin create</code>, <code>join</code>, <code>leave</code>, <code>members</code>                  | Manages anyone's team, online or not                                         | <code>hytale:WorldEditor</code> |
| <code>/ohud show</code>, <code>/ohud hide</code>                                                                     | Shows or hides your quest tracker                                            | <code>hytale:Adventurer</code>  |
| <code>/ohud move --side=&lt;side&gt; --top=&lt;n&gt;</code>                                                          | Moves it, also <code>--offset=&lt;n&gt;</code> from the side                 | <code>hytale:Adventurer</code>  |
| <code>/ohud reset</code>                                                                                             | Puts it back where the server wants it                                       | <code>hytale:Adventurer</code>  |
| <code>/ohud default show</code> and so on                                                                            | The same for everyone who chose nothing, kept in OpenSettings                | <code>hytale:WorldEditor</code> |

`<quest>` is a quest id or an asset id, and asset ids are suggested as you type. `/oquest` also answers to `/quest` and `/q`.

### Storage

Quests are saved as JSON under your universe, with nothing to set up. For a large server, or several servers sharing their players, use a database in `mods/MartelStudios_OpenQuests/config.json`:

```
{
  "Storage": {
    "Type": "Jdbc",
    "Url": "jdbc:postgresql://localhost:5432/openquests",
    "User": "openquests",
    "Password": "…",
    "DriverPath": "libs/postgresql-42.7.4.jar"
  }
}
```

PostgreSQL, MySQL, MariaDB and SQLite are supported; drop your database's driver beside the server. Servers sharing a database share server-wide quests and those spanning several worlds, and a player switching servers picks up where they left off. To keep the password out of `mods/`, point the `OPENQUESTS_CONFIG` environment variable at a file elsewhere.

***

## 💻 For developers

**OpenQuests** is the quest system with its quest types, rewards, journal and HUD, one package per feature: the reference for writing your own. A new quest type is one call:

```
QuestProgressionService.get().registerQuestType(
    "MyType",
    MyQuestAsset.class, MyQuestAsset.CODEC,
    MyQuestProgression.class, MyQuestProgression.CODEC
);
```

Rewards, constraints, HUD and journal renderers are one line each, and the tracker and journal draw your type without ever learning it exists. Declare `"MartelStudios:OpenQuests"` in your `manifest.json`.

***

**Source and documentation:** [https://github.com/MartelStudios/OpenQuests](https://github.com/MartelStudios/OpenQuests)

MIT licensed.

Italian translation by **Peppe73**.