package com.martelstudios.opennotifications;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.sentry.SkipSentryException;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/**
 * Hands tasks to the world the player is in.
 */
final class WorldPlayerThread implements PlayerThread {

    @Override
    public void run(@Nonnull PlayerRef player, @Nonnull Runnable task, @Nonnull Runnable absent) {
        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            absent.run();
            return;
        }
        try {
            ref.getStore().getExternalData().getWorld().execute(() -> (ref.isValid() ? task : absent).run());
        } catch (SkipSentryException e) {
            // The world is closing: its thread takes nothing more
            absent.run();
        }
    }
}
