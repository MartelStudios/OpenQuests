---
title: Extending OpenQuests
description: Add fields, rewards, constraints and drawings of your own.
---

You can add your own kinds of almost everything. Each is a class, a codec that reads its JSON, and one line in the `setup()` of your plugin. Start with [Your first quest type](/tutorials/first-quest-type/) to see the whole path once.

Start the name of each `Type` with the name of your mod.

## A field of your own

Add it to the codec of the asset, with a text for the Asset Editor:

```java
public static final BuilderCodec<DiscoverRegionsAsset> CODEC =
    BuilderCodec.builder(DiscoverRegionsAsset.class, DiscoverRegionsAsset::new, QuantityQuestAsset.BASE_CODEC)
                .append(new KeyedCodec<>("Zone", Codec.STRING), (asset, zone) -> asset.zone = zone, asset -> asset.zone)
                .documentation("Zone whose regions count, any by default.")
                .add()
                .documentation("Counts regions discovered for the first time.")
                .build();

private String zone;
```

The visitor then reads it from `quest.getAsset()`.

## A reward

```java title="GreetingReward.java"
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.utils.EntityComponents;

import java.util.UUID;

public class GreetingReward extends QuestReward {

    public static final BuilderCodec<GreetingReward> CODEC =
        BuilderCodec.builder(GreetingReward.class, GreetingReward::new, QuestReward.BASE_CODEC)
                    .append(new KeyedCodec<>("TextKey", Codec.STRING, true), (reward, key) -> reward.textKey = key, reward -> reward.textKey)
                    .documentation("Translation key of the message to send.")
                    .add()
                    .documentation("Sends a message to the player.")
                    .build();

    private String textKey;

    @Override
    public boolean grant(OpenQuestsServices services, UUID sourceQuestId, EntityComponents player) {
        PlayerRef playerRef = player.getComponent(PlayerRef.getComponentType());
        if (playerRef == null) return false;

        playerRef.sendMessage(Message.translation(textKey));
        return true;
    }
}
```

```java
QuestReward.CODEC.register("MyModGreeting", GreetingReward.class, GreetingReward.CODEC);
```

Return `false` if the reward cannot be given right now: it stays owed, and is tried again. Give everything or nothing, or the player would be paid twice.

## A constraint

```java title="PermissionConstraint.java"
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import java.util.UUID;

public class PermissionConstraint extends QuestConstraint {

    public static final BuilderCodec<PermissionConstraint> CODEC =
        BuilderCodec.builder(PermissionConstraint.class, PermissionConstraint::new, QuestConstraint.BASE_CODEC)
                    .append(new KeyedCodec<>("Permission", Codec.STRING, true), (constraint, value) -> constraint.permission = value, constraint -> constraint.permission)
                    .documentation("Permission the player needs for progress to count.")
                    .add()
                    .documentation("Counts progress only for players with a permission.")
                    .build();

    private String permission;

    @Override
    public boolean allowsProgress(AbstractQuestProgression<?> quest, UUID actorId) {
        PlayerRef player = Universe.get().getPlayer(actorId);
        return player != null && player.hasPermission(permission);
    }
}
```

```java
QuestConstraint.CODEC.register("MyModPermission", PermissionConstraint.class, PermissionConstraint.CODEC);
```

Override only what your rule is about:

| Method | Decides |
| --- | --- |
| `allowsAssignment(request)` | Whether the player can receive the quest |
| `allowsProgress(quest, actorId)` | Whether an action counts |
| `getDeadline(quest)`, `getExpiredState()` | When the quest ends by itself, and how |
| `validate(asset)` | Whether the file makes sense, checked as the server starts |

## Drawing in the tracker and the journal

Counted quests are drawn for you. For the rest, register a renderer:

| To draw | Implement | Register with |
| --- | --- | --- |
| A quest type in the tracker | `QuestHudRenderer` | `QuestHudService.register` |
| A constraint in the journal | `QuestConstraintRenderer` | `QuestPageService.register` |
| A reward in the journal | `QuestRewardRenderer` | `QuestPageService.register` |

A renderer also serves the classes that extend the one it is made for. Ask the context for its documents, `context.document(HudDocuments.ROW)` for example, so that [themes](/interface/themes/) apply.

## A quest made of other quests

Extend `AbstractCompositeQuestProgression`, and adopt each step before you register it:

```java
AbstractQuestProgression<?> step = stepAsset.create();
adopt(step);
environment().services().getQuestProgressionService().registerQuest(step);
```

## Watching something every tick

Some objectives have no event, such as a distance. Do not look at every player on every tick. Declare an empty component that marks those who hold your type:

```java
var listener = getEntityStoreRegistry().registerComponent(MyQuestListener.class, MyQuestListener::new);
QuestListenerService.register(MyQuestProgression.class, listener);
```

`MyQuestListener` extends `QuestListenerComponent`. OpenQuests puts it on players as they take a quest of your type and removes it after the last one. Your ticking system queries it, and reads `getQuestIds()`.

## Two rules for shared quests

A quest can live on [several servers](/server/several-servers/) at once. To stay right:

1. **Change it only with `apply`.** Read what you need in the visitor, then apply an operation that depends on nothing but the quest.
2. **No `final` field** among those that are saved. OpenQuests refuses the type otherwise.

## Other things you can add

| Add | Register on |
| --- | --- |
| When quests are handed out | `AssignmentSource.CODEC` |
| Who receives them | `AssignmentScope.CODEC` |
| Which ones are picked | `AssignmentPick.CODEC` |
| How a quest is shared | `QuestScope.CODEC` |
| A value for `ReachValue` | `ValueSource.CODEC` |
| A [visibility](/openquests/visibility/) | `QuestVisibility.TYPES` |
| A place to save quests | `QuestStorageProvider.CODEC` |

A storage must keep the promises written on `QuestStorage` and the interfaces it extends, because several servers rely on them. Read [their source](https://github.com/MartelStudios/OpenSeries/tree/main/quests/src/main/java/com/martelstudios/openquests/core/persistence) first.

## Extending dialogues

OpenDialogues works the same way, through its registry:

```java
var registry = OpenDialoguesPlugin.get().getRegistry();
```

| Method | Adds |
| --- | --- |
| `registerAction` | What an answer does |
| `registerCondition` | A condition for routers and answers |
| `registerSelector` | A way for routers to choose |
| `registerFilter` | A filter for distributions |
| `registerTrait` | Something a character does |
| `registerDisplay` | A way to draw conversations |

The mods of the [repository](https://github.com/MartelStudios/OpenSeries/tree/main/mods) only use this public API. OpenQuests Dialogues is a good one to read.
