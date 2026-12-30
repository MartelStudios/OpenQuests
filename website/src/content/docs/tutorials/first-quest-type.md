---
title: Your first quest type
description: Teach OpenQuests a new objective in Java, from the game event to the quest file.
---

OpenQuests has [thirty objectives](/openquests/quest-types/). You will add one: **discover new regions**. This tutorial is for Java mods.

A quest type is made of four small classes and one line to register it:

| Class | Role |
| --- | --- |
| The **asset** | What the author writes in JSON |
| The **progression** | Where one player's quest stands |
| The **visitor** | What just happened, and to which quests it matters |
| The **system** | Listens to the game and sends the visitor |

## 1. Depend on OpenQuests

```json title="manifest.json"
{
  "Dependencies": {
    "MartelStudios:OpenQuests": "^6.0.0"
  }
}
```

Compile against its file on [CurseForge](https://www.curseforge.com/hytale/mods/openquests), for example with `compileOnly("curse.maven:openquests-1678106:<file id>")`.

## 2. The asset

Extending `QuantityQuestAsset` brings `TargetQuantity`, the counter and its display for free:

```java title="DiscoverRegionsAsset.java"
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

public class DiscoverRegionsAsset extends QuantityQuestAsset {

    public static final BuilderCodec<DiscoverRegionsAsset> CODEC =
        BuilderCodec.builder(DiscoverRegionsAsset.class, DiscoverRegionsAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .documentation("Counts regions discovered for the first time.")
                    .build();

    @Override
    public QuantityQuestProgression.Builder<DiscoverRegionsProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new DiscoverRegionsProgression(), getId());
    }
}
```

The `documentation` text shows in the Asset Editor.

## 3. The progression

```java title="DiscoverRegionsProgression.java"
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

public class DiscoverRegionsProgression extends QuantityQuestProgression<DiscoverRegionsProgression> {

    public static final BuilderCodec<DiscoverRegionsProgression> CODEC =
        BuilderCodec.builder(DiscoverRegionsProgression.class, DiscoverRegionsProgression::new, QuantityQuestProgression.BASE_CODEC)
                    .documentation("Stores progress toward discovering regions.")
                    .build();

    @Override
    public Message getDefaultTitle() {
        return Message.translation("mymod.quest.default.discover-regions").param("quantity", getTargetQuantity());
    }
}
```

`getDefaultTitle` is the title of a quest whose author wrote none.

## 4. The visitor

```java title="DiscoverRegionsVisitor.java"
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import java.util.UUID;

public record DiscoverRegionsVisitor(UUID playerId) implements QuestVisitor<DiscoverRegionsProgression> {

    @Override
    public Class<DiscoverRegionsProgression> getQuestType() {
        return DiscoverRegionsProgression.class;
    }

    @Override
    public UUID getActorId() {
        return playerId;
    }

    @Override
    public void progress(DiscoverRegionsProgression quest) {
        if (quest.isOver() || !quest.getPlayers().contains(playerId)) return;

        quest.apply(new QuantityQuestProgression.Add(1));
    }
}
```

- `getActorId` says whose action it is. The [constraints](/openquests/constraints/) of the quest are checked for that player.
- Always change a quest with `apply`. That is what keeps it right when [several servers share it](/server/several-servers/).

## 5. The system

The game sends `DiscoverZoneEvent.Display` when a player enters a region for the first time:

```java title="DiscoverRegionsSystem.java"
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.DiscoverZoneEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;

public class DiscoverRegionsSystem extends EntityEventSystem<EntityStore, DiscoverZoneEvent.Display> {

    private final QuestProgressionService quests;

    public DiscoverRegionsSystem(QuestProgressionService quests) {
        super(DiscoverZoneEvent.Display.class);
        this.quests = quests;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(PlayerRef.getComponentType(), QuestStoreComponent.getComponentType());
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> commands, DiscoverZoneEvent.Display event) {
        var reference = chunk.getReferenceTo(index);
        var player = store.getComponent(reference, PlayerRef.getComponentType());
        var held = store.getComponent(reference, QuestStoreComponent.getComponentType());
        if (player == null || held == null) return;

        quests.progress(new DiscoverRegionsVisitor(player.getUuid()), held.getQuestIds());
    }
}
```

`QuestStoreComponent` lists the quests the player holds, so only those are looked at.

## 6. Register it

```java title="MyPlugin.java"
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.martelstudios.openquests.core.OpenQuestsServices;

public class MyPlugin extends JavaPlugin {

    public MyPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        var quests = OpenQuestsServices.installed().getQuestProgressionService();

        quests.registerQuestType("MyModDiscoverRegions",
            DiscoverRegionsAsset.class, DiscoverRegionsAsset.CODEC,
            DiscoverRegionsProgression.class, DiscoverRegionsProgression.CODEC);
        getEntityStoreRegistry().registerSystem(new DiscoverRegionsSystem(quests));
    }
}
```

Start the name of the type with the name of your mod, so that it never clashes with another one.

## 7. Use it

```json
{
  "Type": "MyModDiscoverRegions",
  "TargetQuantity": 3,
  "AutoTrack": true
}
```

The tracker, the journal, rewards, constraints and shared quests all work with your type already.

## Go further

- [Add a field](/developers/extending/#a-field-of-your-own) to your type, such as the name of a region.
- [Add a reward or a constraint](/developers/extending/).
