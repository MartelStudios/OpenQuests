package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Where a quest banner is drawn for a player. Keeps the timing of {@link QuestBannerStage} apart from the game's UI.
 */
public interface QuestBannerScreen {

    /**
     * Draws that step of the banner, loading its document if it is not the one on screen.
     */
    void draw(@Nonnull UUID player, @Nonnull QuestBanner banner, @Nonnull Step step, int textLevels);

    /**
     * Takes the banner off the player's screen.
     */
    void remove(@Nonnull UUID player);
}
