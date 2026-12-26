package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * How a quest ended for one player, ready to be played.
 *
 * @param questId   the quest that ended
 * @param announcer draws the banner
 * @param sound     plays the sound that goes with it
 */
public record QuestOutcome(@Nonnull PlayerRef player, @Nonnull UUID questId, @Nonnull QuestOutcomeAnnouncer announcer, @Nonnull QuestBanner banner, @Nonnull Runnable sound) {

    /**
     * Shows the banner with its sound.
     */
    public void play() {
        announcer.announce(player, banner);
        sound.run();
    }

    /**
     * Takes the banner off the screen.
     */
    public void hide() {
        announcer.withdraw(player);
    }
}
