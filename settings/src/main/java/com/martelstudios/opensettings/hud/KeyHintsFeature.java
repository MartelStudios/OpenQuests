package com.martelstudios.opensettings.hud;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.sentry.SkipSentryException;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opensettings.api.KeyHint;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsChangedEvent;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Shows each player the key hints on entering a world, and follows the settings hiding them.
 */
public final class KeyHintsFeature {

    private KeyHintsFeature() {}

    /**
     * Starts drawing the hints mods declare with {@link OpenSettings#control(KeyHint)}.
     */
    public static void register(@Nonnull JavaPlugin plugin) {
        // shortcut: a permission granted in play shows on the next world entry, redraw on permission events if that is missed
        plugin.getEventRegistry().registerGlobal(PlayerReadyEvent.class, event -> draw(event.getPlayerRef()));
        plugin.getEventRegistry().register(SettingsChangedEvent.class, OpenSettings.KEY_HINTS.namespace(), KeyHintsFeature::redraw);
    }

    private static void redraw(@Nonnull SettingsChangedEvent event) {
        for (PlayerRef player : Universe.get().getPlayers()) {
            if (event.getPlayer() == null || event.getPlayer().equals(player.getUuid())) drawOnWorldThread(player);
        }
    }

    private static void drawOnWorldThread(@Nonnull PlayerRef player) {
        Ref<EntityStore> ref = player.getReference();
        // Between two worlds: entering the next one draws
        if (ref == null || !ref.isValid()) return;

        try {
            ref.getStore().getExternalData().getWorld().execute(() -> {
                if (ref.isValid()) draw(ref);
            });
        } catch (SkipSentryException ignored) {
            // The world is closing: entering the next one draws
        }
    }

    private static void draw(@Nonnull Ref<EntityStore> ref) {
        Player player = ref.getStore().getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = ref.getStore().getComponent(ref, PlayerRef.getComponentType());
        if (player == null || playerRef == null) return;

        List<KeyHint> hints = OpenSettings.get().keyHints(playerRef);
        if (hints.isEmpty()) player.getHudManager().removeCustomHud(playerRef, KeyHintsHud.KEY);
        else player.getHudManager().addCustomHud(playerRef, new KeyHintsHud(playerRef, hints));
    }
}
