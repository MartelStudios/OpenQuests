---
title: Tracker
description: Show quests on the player's screen and choose where the panel sits.
---

The tracker lists quests on the screen while the player explores, up to five at once.

![The tracker showing a composite quest with its steps and counters](../../../../../docs/images/quest-tracker.png)

## Put a quest in the tracker

Add `AutoTrack` to the quest, and it shows as soon as it is handed out:

```json
{
  "Type": "Gather",
  "ItemToGather": { "ItemId": "Ingredient_Stick" },
  "TargetQuantity": 5,
  "AutoTrack": true
}
```

Players have the last word: the **Track** and **Untrack** buttons of the journal work on any quest, for them alone. They can also track a single step of a composite.

A tracked quest that has a place to reach shows it on the compass.

## Quests with a time limit

A quest with a [time limit](/openquests/constraints/#time) gets a bar and a clock:

![A gold bar and a clock under the title of a timed quest](../../../../../docs/images/tracker-time-bar.png)

## Move the panel

Each player places the tracker where they like, in [`/settings`](/interface/opensettings/) or with these commands:

```text
/ohud hide
/ohud show
/ohud move --side=Left --offset=24 --top=120
/ohud reset
```

`--offset` is the distance from the side, `--top` the distance from the top of the screen, in pixels.

## Change its look

The tracker follows the [theme](/interface/themes/) of the server. You can [make your own](/tutorials/first-theme/).

## Change the default for everyone

Admins use the same words after `/ohud default`:

```text
/ohud default move --side=Left
```

A player who made their own choice keeps it. The defaults are saved in `hud.json`, in the `mods/MartelStudios_OpenQuests/` folder of the server:

```json title="hud.json"
{ "Visible": true, "Side": "Right", "Offset": 24, "Top": 120 }
```
