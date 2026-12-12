# OpenDialogues

💬 **Dialogue trees for your Hytale server. Give your NPCs and items something to say, let players answer, and make every answer count.**

No code required. Write dialogues in the Asset Editor, drop the plugin in `mods/`, and talk. Works in multiplayer and singleplayer, on new or existing worlds.

[![Discord](<https://img.shields.io/badge/Discord-Join Server-5865F2?style=for-the-badge&logo=discord&logoColor=white>)](https://discord.gg/vtgfpA9nPQ) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MartelStudios/OpenQuests)

***

## 📦 Content packs

Want to see it in action? Install a pack: in Adventure Quests, _The strange plush_ chapter hands you a hungry goblin plush that talks, begs for ore and changes its tune once fed. Click a pack to open its page.

[![Adventure Quests: 200+ quests for vanilla Hytale](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/adventurequests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/adventure-quests) [![Living World Quests: quests for Living World Events](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/livingworldquests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/living-world-events-quests) [![Cozy Fishing Quests: quests for Cozy Tales: Fishing](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/cozyfishingquests-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/cozy-fishing-quests)

## 🎨 Want a different theme?

Give your dialogues and the settings screen another look. Click a theme to open its page.

[![Cinematic Theme: gold on black](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/cinematic-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-cinematic-theme) [![Neon Theme: neon blue over dark mist](https://github.com/MartelStudios/OpenQuests/blob/main/docs/branding/neon-medal.png?raw=true)](https://www.curseforge.com/hytale/mods/openseries-neon-theme)

***

## ✨ What you get

📝 **Everything in the Asset Editor.** Dialogues, characters and routers are assets, checked as you type. Nest a whole conversation in a single file, or split it as you like.

🎭 **Two displays, a third in a free pack, or your own.** A framed panel or plain chat, and a cinematic band across the bottom of the screen with the [OpenSeries Cinematic Theme](https://github.com/MartelStudios/OpenQuests/tree/main/mods/cinematic) pack. Each dialogue picks its own, the server owner has the last word, and a mod can add a display matching its server's UI.

🗣️ **Characters who speak.** A name, a title and a portrait, written once on the character and shared by every dialogue it speaks. A villager dialogue can speak as whichever NPC the player talks to.

📄 **Pages and answers.** Several pages read one after the other, then answers that close the dialogue, open the next one or run a command.

🔍 **Answers that show when they make sense.** An answer can ask for an item in hand, enough ore in the bag, a permission, or a choice made earlier. Otherwise it stays hidden.

🧠 **A memory per player.** Every dialogue opened and every answer picked is saved with the player, so a character greets a newcomer and a regular differently. Memory can count what was said to any NPC, to one character, or to the very NPC being talked to, so two farmers each keep their own story with each player.

🔀 **One character, many moods.** Routers pick the first dialogue whose condition holds, or one at random by weight.

👥 **Characters for passive NPCs.** Villagers, children, even a stag get a name, a dialogue on F and a place in your quests. When a named character dies, word spreads in the chat. A distribution filter keeps characters apart, such as one farmer per village.

🗺️ **On the map.** Characters a player has met show on their world map with their name; one can show from the start, or never. A key character can also show on the compass of every player nearby.

🖱️ **Opened from the world.** Press F on an NPC, use an item, run a command: each opens a dialogue.

🛡️ **Checked at boot.** A missing dialogue or a router going round in circles is logged when assets load, not met by a player hours later.

🈯 **English, French and Italian included.** Every line is a translation key.

***

## 🎭 Displays

### 🖼️ Default

![The default display: Grizzle's portrait in a frame, the text in the middle, and three coloured answer buttons on the right](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/dialogue-default.png?raw=true)

A framed panel in the game's own style. Each answer is a button you can colour and give an icon.

![The default display on the first of three pages of Grizzle's story, with an arrow to the next page](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/dialogue-default-next.png?raw=true)

Long texts are cut into pages, with an arrow to turn them and a counter of where you are.

### 🎬 Cinematic

![The cinematic display after Grizzle was fed: the epithet now reads Well-fed plush, and four new answers are offered](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/dialogue-cinematic-fed.png?raw=true)

The character's portrait, large, over a band darkening the bottom of the screen, and the answers on the right. The world stays in view: made for characters you meet. It comes with the free **OpenSeries Cinematic Theme** pack, which dresses the quest journal and tracker in the same style.

### 💬 Chat

![The chat display: Grizzle's line followed by three numbered answers, the first in green and the second in red, and the /oda command reminder](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/dialogue-chat.png?raw=true)

The text and numbered answers straight in the chat, picked with `/oda <n>`. Nothing opens, nothing stops the game.

A dialogue names its display. Server owners can override it for one dialogue, for a tag, for a whole pack or for everything, without touching the files.

### 🎨 Your own

Your server has its own look? Give its dialogues the same. A custom display takes a few lines of plugin code: point the panel at your own `.ui` files, or draw dialogues any way you like, and register it under a name. Dialogues then name it like any other.

***

## 🔀 Conditions and routers

| Condition                  | Holds when                                                  |
| -------------------------- | ----------------------------------------------------------- |
| <code>Opened</code>        | A dialogue was opened a number of times                     |
| <code>Answered</code>      | An answer of a dialogue was picked a number of times        |
| <code>Cooldown</code>      | Enough real time went by since a dialogue was opened        |
| <code>OpenedAfter</code>   | A dialogue was opened more recently than another            |
| <code>Period</code>        | Today falls between two days, once or every week, month or year |
| <code>Holding</code>       | The item in hand matches                                    |
| <code>Inventory</code>     | The inventory holds enough of an item, a resource or a tag  |
| <code>HasPermission</code> | The player has a permission                                 |
| <code>NearNpc</code>       | Enough NPCs of a role or group stand around the NPC talking |
| <code>NearBlock</code>     | Enough blocks of a kind lie around the NPC talking          |
| <code>Composite</code>     | All of its conditions hold, or one of them                  |

Every condition can be turned around with `"Not": true`. Put one in an answer's `When` to show it only when it holds, or in a router to pick the dialogue.

| Router                | Picks                                                 |
| --------------------- | ----------------------------------------------------- |
| <code>Sequence</code> | The first route whose condition holds, else a default |
| <code>Weighted</code> | One entry drawn at random, by weight                  |

Routers lead to dialogues or to other routers, so a character's whole personality can hang on a single id.

## 🎬 Answer actions

| Action                        | Effect                                                  |
| ----------------------------- | ------------------------------------------------------- |
| <code>Close</code>            | Ends the dialogue                                       |
| <code>Open</code>             | Moves on to another dialogue, or to what a router picks |
| <code>Command</code>          | Runs a command as the player                            |
| <code>ConsumeInventory</code> | Takes items from the player, all of them or none        |

***

## ⚔️ With OpenQuests

Install the **[OpenQuests Dialogues](https://www.curseforge.com/hytale/mods/openquests-dialogues)** bridge next to [OpenQuests](https://www.curseforge.com/hytale/mods/openquests) and dialogues and quests talk to each other:

*   **A `Dialogue` quest type:** open a dialogue, or pick one of its answers, a number of times. "Talk to the merchant" is one quest.
*   **A `Deliver` quest type:** bring items to a character, handed over a few at a time.
*   **Answers that hand out quests** with `AssignQuest`, or end them with `SetQuestState`.
*   **A `RequiresQuest` condition:** an answer that only shows while a quest is running, or once it is done.
*   **A `NearCharacter` constraint:** a quest that only counts near an NPC carrying a character, "plant carrots in the village" in every world.
*   **Quests aimed at a character:** talk to the Kweebec mage, bring seeds to the enchanted stag. A quest aimed at a character lost for good fails on its own.

***

## 🛠️ For server owners

### Installing

Drop **OpenDialogues** and [OpenSettings](https://www.curseforge.com/hytale/mods/opensettings) in `mods/`. In the `/settings` screen, players turn NPC death messages on or off, and admins pick the default display.

### Writing a dialogue

A dialogue is a JSON asset under `Server/OpenDialogues/Dialogues/`, edited in the Asset Editor:

```
{
  "Title": "grizzle.name",
  "Character": "MyPack_Grizzle",
  "Display": "Cinematic",
  "Pages": [
    { "Text": "grizzle.hungry.text" }
  ],
  "Responses": [
    {
      "Text": "grizzle.hungry.feed",
      "Icon": "Icons/ItemsGenerated/Ore_Gold.png",
      "Color": "#7aff81",
      "When": { "Type": "Inventory", "Item": { "ItemId": "Ore_Gold" }, "Min": 10 },
      "Actions": [
        { "Type": "ConsumeInventory", "Items": [{ "Item": { "ItemId": "Ore_Gold" }, "Quantity": 10 }] },
        { "Type": "Open", "Target": { "Dialogue": "MyPack_GrizzleFed" } }
      ]
    },
    { "Text": "grizzle.hungry.later", "Actions": [{ "Type": "Close" }] }
  ]
}
```

To open it in game, add the `OpenDialoguesOpen` action to an NPC role's interaction, or the `OpenDialoguesOpen` interaction to an item.

Rather describe it in plain words? The **openquests-author** skill writes characters, dialogues, routers and their translations for Claude and other AI agents, then checks your pack loads. [See how to get it](https://github.com/MartelStudios/OpenQuests#writing-quests-with-an-ai-agent).

### Commands

| Command                                                                    | Effect                                                                      | Granted to    |
| -------------------------------------------------------------------------- | --------------------------------------------------------------------------- | ------------- |
| <code>/oda &lt;n&gt;</code>                                                | Picks an answer of the dialogue open in the chat                            | Everyone      |
| <code>/odialogues open &lt;id&gt;</code>                                   | Opens a dialogue or a router, also <code>/od</code>                         | World editors |
| <code>/odialogues display default &lt;display&gt;</code>                   | Sets the display of dialogues naming none                                   | Admins        |
| <code>/odialogues display set &lt;target&gt; &lt;display&gt;</code>        | Forces a display on a dialogue, a tag, a pack or everything                 | Admins        |
| <code>/odialogues display which &lt;dialogue&gt;</code>                    | Tells where a dialogue will open, and why                                   | Admins        |
| <code>/odialogues history reset &lt;player&gt;</code>                      | Forgets what a player said, so everyone greets them anew                    | Admins        |
| <code>/ocharacters info</code>, <code>assign</code>, <code>unassign</code> | Inspects or changes the character of the NPC in view, also <code>/oc</code> | Admins        |
| <code>/ocharacters reset</code>, <code>draws stop</code>                   | Draws every character again, or stops new draws                             | Admins        |

***

## 💻 For developers

Other mods plug in through `OpenDialoguesPlugin.get().getRegistry()`: answer actions, conditions, router selectors and whole new displays are one line each. `DialogueEvent.Opened`, `Answered` and `Closed` tell you what players do.

A display in your server's style reuses the panel with your own layout, the way the OpenSeries Cinematic Theme pack does:

```
public class MyDialoguePage extends DialogueCustomPage {
    public MyDialoguePage(PlayerRef player, DialogueSession session, DialogueService dialogues) {
        super(player, session, dialogues, "MyMod/Dialogue/Page.ui", "MyMod/Dialogue/Answer.ui");
    }
}

OpenDialoguesPlugin plugin = OpenDialoguesPlugin.get();
plugin.getRegistry().registerDisplay("MyModPanel", new PageDisplay(plugin.getDialogueService(), MyDialoguePage::new));
```

Keep the element ids of the bundled `.ui` files and style the rest freely. For something else entirely, implement `DialogueDisplay`: `show` and `close`, and every answer goes back through `DialogueService.answer`. Declare `"MartelStudios:OpenDialogues"` in your `manifest.json`.

***

**Source and documentation:** [https://github.com/MartelStudios/OpenQuests](https://github.com/MartelStudios/OpenQuests)

MIT licensed.

Italian translation by **Peppe73**.