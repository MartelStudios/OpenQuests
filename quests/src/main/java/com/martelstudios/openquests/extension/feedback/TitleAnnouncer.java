package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.util.EventTitleUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The native title a zone discovery takes over the middle of the screen with: the quest's name over the line saying
 * what became of it. What a theme without a banner of its own shows.
 */
public final class TitleAnnouncer implements QuestOutcomeAnnouncer {

    /**
     * Held for less than a zone discovery's 4 seconds and 1.5 second fades: quests end far more
     * often than zones are found.
     */
    private static final float TITLE_DURATION = 3.0f;
    private static final float TITLE_FADE_DURATION = 1.0f;

    /**
     * Majors get the larger treatment client-side, which is what a finished quest is worth.
     */
    private static final EventTitleStyle TITLE_STYLE = EventTitleStyle.Major;

    @Nullable
    private static final String TITLE_ICON = null;

    @Override
    public void announce(@Nonnull PlayerRef player, @Nonnull QuestBanner banner) {
        EventTitleUtil.showEventTitleToPlayer(player, banner.title(), banner.status(), TITLE_STYLE, TITLE_ICON, TITLE_DURATION, TITLE_FADE_DURATION, TITLE_FADE_DURATION);
    }

    @Override
    public long durationMillis() {
        return Math.round((TITLE_FADE_DURATION + TITLE_DURATION + TITLE_FADE_DURATION) * 1000);
    }

    @Override
    public void withdraw(@Nonnull PlayerRef player) {
        EventTitleUtil.hideEventTitleFromPlayer(player, 0);
    }
}
