package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * Shows a player how a quest of theirs ended. The HUD display picks one from its theme.
 */
public interface QuestOutcomeAnnouncer {

    /**
     * Shows that banner to that player.
     */
    void announce(@Nonnull PlayerRef player, @Nonnull QuestBanner banner);
}
