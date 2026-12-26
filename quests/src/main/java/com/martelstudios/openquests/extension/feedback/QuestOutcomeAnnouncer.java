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

    /**
     * @return how long the banner holds the screen, fades included: 5 seconds unless said otherwise.
     */
    default long durationMillis() {
        return 5000;
    }

    /**
     * Takes the banner shown to that player off the screen. Leaves it there unless said otherwise.
     */
    default void withdraw(@Nonnull PlayerRef player) {}
}
