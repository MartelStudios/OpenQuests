package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Where a quest banner is drawn for a player. Keeps the timing of {@link QuestBannerStage} apart from the game's UI.
 */
public interface QuestBannerScreen {

    /**
     * Draws that step, loading its document afresh when it opens a banner or changes document, so the sprites
     * replay their fade. Skipped when {@code current} no longer holds by the time the screen can draw.
     */
    void draw(@Nonnull UUID player, @Nonnull QuestBanner banner, @Nonnull Step step, int textLevels, boolean opening, @Nonnull BooleanSupplier current);

    /**
     * Takes the banner off the player's screen, unless {@code current} no longer holds by then.
     */
    void remove(@Nonnull UUID player, @Nonnull BooleanSupplier current);
}
