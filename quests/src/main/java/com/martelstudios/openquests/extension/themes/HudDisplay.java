package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.extension.feedback.BannerAnnouncer;
import com.martelstudios.openquests.extension.feedback.QuestBannerLook;
import com.martelstudios.openquests.extension.feedback.QuestBannerStage;
import com.martelstudios.openquests.extension.feedback.QuestOutcomeAnnouncer;
import com.martelstudios.openquests.extension.feedback.TitleAnnouncer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * How the quest tracker is organized on screen. Its themes only swap the documents it draws,
 * under the keys it lists.
 */
public interface HudDisplay {

    /**
     * @return the id themes name in their {@code Display} field.
     */
    @Nonnull
    String getId();

    /**
     * @return the version of the documents' element names; a theme written for another is not drawn.
     */
    int getContract();

    /**
     * @return the built-in document of every key this display draws, used where a theme names none.
     */
    @Nonnull
    Map<String, String> getDocuments();

    /**
     * @return {@code true} if this player's tracker has something timed to draw again.
     */
    boolean isDue(@Nonnull Player player);

    /**
     * Draws the player's tracker, unless it was drawn too recently.
     *
     * @param quests the player's quests, only gathered when the tracker is drawn
     * @return {@code false} when the draw was held back and should be asked for again
     */
    boolean draw(@Nonnull Player player, @Nonnull PlayerRef playerRef, @Nonnull Supplier<List<AbstractQuestProgression<?>>> quests, @Nonnull Theme theme);

    /**
     * @param look the banner of the theme drawn now, or {@code null} when it has none
     * @return what shows a player how a quest ended: the theme's banner, else the native title.
     */
    @Nonnull
    default QuestOutcomeAnnouncer announcer(@Nullable QuestBannerLook look, @Nonnull QuestBannerStage stage) {
        return look == null ? new TitleAnnouncer() : new BannerAnnouncer(stage, look);
    }
}
