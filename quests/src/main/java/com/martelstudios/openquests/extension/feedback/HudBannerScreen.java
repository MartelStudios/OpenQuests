package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Draws banners as a custom HUD of their own, on the world thread of the player's world.
 */
public final class HudBannerScreen implements QuestBannerScreen {

    @Override
    public void draw(@Nonnull UUID playerId, @Nonnull QuestBanner banner, @Nonnull Step step, int textLevels, boolean opening, @Nonnull BooleanSupplier current) {
        onPlayer(playerId, current, (playerRef, player) -> {
            var hudManager = player.getHudManager();
            UICommandBuilder builder = new UICommandBuilder();
            QuestBannerHud.write(builder, banner, step.textLevel(), textLevels);

            // A new banner or document needs a new HUD, whose sprites play from their first frame
            if (!opening && hudManager.getCustomHud(QuestBannerHud.KEY) instanceof QuestBannerHud shown && shown.getDocument().equals(step.document())) {
                shown.update(false, builder);
                return;
            }
            hudManager.removeCustomHud(playerRef, QuestBannerHud.KEY);
            QuestBannerHud hud = new QuestBannerHud(playerRef, step.document());
            hudManager.addCustomHud(playerRef, hud);
            hud.update(false, builder);
        });
    }

    @Override
    public void remove(@Nonnull UUID playerId, @Nonnull BooleanSupplier current) {
        onPlayer(playerId, current, (playerRef, player) -> player.getHudManager().removeCustomHud(playerRef, QuestBannerHud.KEY));
    }

    private interface PlayerAction {
        void run(@Nonnull PlayerRef playerRef, @Nonnull Player player);
    }

    /**
     * Nothing for a player who left or has no entity yet: the banner was only ever for the screen.
     * {@code current} is asked again on the world thread, where a newer banner may already be queued.
     */
    private static void onPlayer(@Nonnull UUID playerId, @Nonnull BooleanSupplier current, @Nonnull PlayerAction action) {
        PlayerRef playerRef = Universe.get().getPlayer(playerId);
        if (playerRef == null) return;
        Ref<EntityStore> ref = playerRef.getReference();
        if (ref == null || !ref.isValid()) return;

        ref.getStore().getExternalData().getWorld().execute(() -> {
            if (!ref.isValid() || !current.getAsBoolean()) return;
            Player player = ref.getStore().getComponent(ref, Player.getComponentType());
            if (player != null) action.run(playerRef, player);
        });
    }
}
