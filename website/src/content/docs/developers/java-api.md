---
title: Java API
description: Hand out quests, read their progress and react to them from your own mod.
---

This page is for Java mods that work with quests. To add objectives, start with [Your first quest type](/tutorials/first-quest-type/).

Depend on `MartelStudios:OpenQuests` in your `manifest.json`. Everything then starts from one object, ready as soon as your `setup()` runs:

```java
OpenQuestsServices services = OpenQuestsServices.installed();
```

| Service | For |
| --- | --- |
| `getQuestProgressionService()` | Giving quests, making them progress |
| `getQuestAssignmentService()` | Calling [assignments](/openquests/assignments/) |
| `getQuestPlayerStateService()` | What a player did before |
| `getTeamService()` | Teams |

Read it once in `setup()` and pass the services to the classes that need them.

## Give a quest

```java
OpenQuestAsset asset = OpenQuestAsset.getAsset("MyPack_FirstSticks");
AbstractQuestProgression<?> quest = services.getQuestProgressionService().assignQuest(asset, playerId);
```

`quest` is `null` when the [constraints](/openquests/constraints/) refuse the player.

To follow the rules of an assignment instead, such as a random draw, call an `OnDemand` one:

```java
OpenQuestAssignment assignment = OpenQuestAssignment.getAsset("MyPack_ScrollOffer");
AssignmentResult result = services.getQuestAssignmentService().assignOnDemand(assignment, Occasion.usedBy(player));
```

`previewOnDemand` answers the same without giving anything.

## Give a quest with its own target

Some types let you change the target for one quest. A bounty board picks who to hunt:

```java
KillPlayerQuestProgression bounty = ((OpenQuestsKillPlayerAsset) asset).builder()
    .playerToKill(target.getUsername())
    .targetQuantity(1)
    .build();
QuestProgressionService quests = services.getQuestProgressionService();
quests.registerQuest(bounty);
quests.assignQuest(bounty, playerId);
```

## React to quests

```java
getEventRegistry().registerGlobal(QuestCompletedEvent.class, event -> {
    if (!event.isEndedHere()) return;
    if (event.getState() == QuestState.SUCCESSFUL) celebrate(event.getQuest());
});
```

| Event | Sent when |
| --- | --- |
| `QuestRegisteredEvent` | A quest is created |
| `QuestPlayerAddedEvent` | A player receives it |
| `QuestUpdatedEvent` | It progresses |
| `QuestStateChangedEvent` | Its state changes |
| `QuestCompletedEvent` | It ends |
| `QuestPlayerAbandonedEvent` | A player gives it up |

Use `registerGlobal`. With `register`, the key is the id of one quest to follow.

:::caution
When servers share a database, all of them hear that a quest ended. Check `isEndedHere()` for anything that must happen once.
:::

## Read the past

```java
QuestCompletions past = services.getQuestPlayerStateService().getCompletions(playerId, "MyPack_FirstSticks");
```

It counts how many times the player succeeded, failed or abandoned quests from this file.

## Threads

Move a quest on the world thread of the player who acted. The systems and events of the game already run there.

## Test without a server

`OpenQuestsServices` can be built over a `Platform` of your own: a clock, an event bus and players you control. The [tests of OpenQuests](https://github.com/MartelStudios/OpenSeries/tree/main/quests/src/test/java/com/martelstudios/openquests) do it everywhere.

## Look inside

The [model](https://github.com/MartelStudios/OpenSeries/blob/main/docs/model.md) draws every class and its links.
