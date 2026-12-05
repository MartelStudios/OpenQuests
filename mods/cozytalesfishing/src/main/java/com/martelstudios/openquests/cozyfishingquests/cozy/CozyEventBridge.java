package com.martelstudios.openquests.cozyfishingquests.cozy;

import com.hexvane.cozytalefishing.event.AquariumStockedEvent;
import com.hexvane.cozytalefishing.event.FishingCatchEvent;
import com.hypixel.hytale.event.EventRegistry;
import com.martelstudios.openquests.cozyfishingquests.fishing.AquariumStocking;
import com.martelstudios.openquests.cozyfishingquests.fishing.Catch;
import com.martelstudios.openquests.cozyfishingquests.fishing.CatchKind;
import com.martelstudios.openquests.cozyfishingquests.fishing.FishingListener;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nonnull;

/** The only class that reads Cozy Tales: Fishing, turning its events into the bridge's own moments. */
public final class CozyEventBridge {

    private final List<FishingListener> listeners = new CopyOnWriteArrayList<>();

    /** Adds a listener for every catch and aquarium stocking from now on. */
    public void subscribe(@Nonnull FishingListener listener) {
        listeners.add(listener);
    }

    /** Listens to the mod's events on the server event bus. */
    public void install(@Nonnull EventRegistry events) {
        events.registerGlobal(FishingCatchEvent.class, this::onCatch);
        events.registerGlobal(AquariumStockedEvent.class, this::onAquariumStocked);
    }

    private void onCatch(FishingCatchEvent event) {
        var moment = new Catch(event.getPlayer().getUuid(), kindOf(event.getKind()), event.getSpecies().getItemId(), event.isNewSpecies());
        listeners.forEach(listener -> listener.onCatch(moment));
    }

    private void onAquariumStocked(AquariumStockedEvent event) {
        var moment = new AquariumStocking(event.getPlayer().getUuid(), event.getItemId(), event.isDecoration());
        listeners.forEach(listener -> listener.onAquariumStocked(moment));
    }

    @Nonnull
    static CatchKind kindOf(@Nonnull FishingCatchEvent.Kind kind) {
        return switch (kind) {
            case FISH -> CatchKind.FISH;
            case TRASH -> CatchKind.TRASH;
            case TREASURE -> CatchKind.TREASURE;
            case MONSTER -> CatchKind.MONSTER;
        };
    }
}
