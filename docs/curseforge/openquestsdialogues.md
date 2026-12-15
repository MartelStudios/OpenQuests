# OpenQuests Dialogues

💬 **Quests and dialogues that talk to each other: send players to speak with someone, hand out quests from an answer,
and let a character greet players by their quest progress.**

Install it next to OpenQuests and OpenDialogues. Players get quests from the people they talk to, and their answers
can finish them. Works in multiplayer and singleplayer, on new or existing worlds.

[![Discord](https://img.shields.io/badge/Discord-Join%20Server-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/vtgfpA9nPQ) [![GitHub](https://img.shields.io/badge/GitHub-Source-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MartelStudios/OpenQuests)

![Grizzle's answers in the chat while the tracker shows Miner's appetite, its three ore steps done and Feed Grizzle waiting at 0/1](https://github.com/MartelStudios/OpenQuests/blob/main/docs/images/dialogue-chat.png?raw=true)

***

## ✨ What you get

### 🎯 Two quest types

🗣️ **Talk to someone** (`Dialogue`): asks the player to open a dialogue, or to pick one of its answers, a number of times. "Talk to the
merchant" or "Agree to help the blacksmith" is one quest, usable as a step of any chain. With `"UseHistory": true`,
what the player said before getting the quest counts too.

🎁 **Bring them something** (`Deliver`): asks the player to bring items to a character. While the quest runs, F on that character opens the
delivery, your own dialogue or router or a generated one, and items can be handed over a few at a time.
With `"Take": false` the player only shows the items and keeps them; with `"Partial": false` everything goes at once,
and F only opens the delivery once the player carries it all. The `Delivery` dialogue condition tells whether the player
carries all, some, any or none of what is still missing.

👥 **Aimed at a character.** Both quest types can name an OpenDialogues character instead of a dialogue: "talk to the
village mage" works whichever NPC became the mage. A quest aimed at a character unique for the whole server fails on
its own if that character is lost for good.

📍 **Near a character** (`NearCharacter` constraint): any quest only counts within a radius of an NPC carrying a
character, wherever it stands: "plant 4 carrots here, in the village" works in every world.

🗺️ **On the map.** While such a quest runs, its character shows on the map with a "to turn in" mark, and on the compass
while the quest is tracked. The mark is grey while the quest is under way and turns golden once you can hand it in, for a
delivery as soon as you carry what it needs. An NPC whose next conversation would hand you a quest shows a "quest to give" mark on the map.
Above their heads, a golden spinning `!` floats over an NPC with a quest for you, and a golden `?` over the one you can
hand a quest in to, as soon as its map mark turns golden. Each player sees only their own marks.

👤 **Aimed at who gave it.** A quest handed out in a dialogue remembers the NPC who gave it, and shows its name. `Deliver` and `Dialogue` quests and `NearCharacter` constraints can aim at that very NPC (`GiverNpc`) or any NPC of its character (`GiverCharacter`). If that NPC dies or loses its character, the quest fails.

### 🎬 Answer actions

📜 **Hand out a quest** (`AssignQuest`): through an assignment, named by id or written right there in the dialogue, which can draw one quest at random or hand it out by chance. The quest's own rules
still apply, so a daily quest stays daily.

🏁 **End a quest** (`SetQuestState`): as completed, failed or abandoned, rewards included, as if the player had
played it to the end.

### 🔍 Dialogue conditions

🔒 **Check a quest** (`RequiresQuest`): holds while one of the player's quests, or a list of them, stands as asked: running, done, failed, or never taken. With `GivenBy`, only the quests given by the NPC being talked to count.
Put it on an answer to show it only to the right players, or in a router so a character greets them according to
their progress.

```json
{
  "Text": "mypack.blacksmith.help",
  "When": { "Type": "RequiresQuest", "QuestAssetId": "MyPack_Blacksmith", "Not": true },
  "Actions": [
    { "Type": "AssignQuest", "Assignment": { "Source": { "Type": "OnDemand" }, "QuestAssetIds": ["MyPack_Blacksmith"] } },
    { "Type": "Close" }
  ]
}
```

⏳ **Wait after a quest** (`QuestCooldown`): holds once enough time went by since one of the player's quests ended.

### 🧸 An example to start from

*The strange plush* chapter of
**[Adventure Quests](https://www.curseforge.com/hytale/mods/adventure-quests)** uses all of it: a goblin plush
that hands you its quest when you first talk to it, asks to be fed ore, and has new things to say once its belly is
full. Its Kweebec farmers show the rest: one per village, each with its own story with each player.

***

## 🛠️ Installing

Requires **OpenQuests** 6.1.0 or newer, and **OpenDialogues** 4.1.0 or newer. CurseForge
installs them with it; by hand, drop them all in `mods/`.

***

**Source and documentation:** [https://github.com/MartelStudios/OpenQuests](https://github.com/MartelStudios/OpenQuests)

MIT licensed.

Italian translation by **Peppe73**.
