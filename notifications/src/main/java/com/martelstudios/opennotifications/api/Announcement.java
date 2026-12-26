package com.martelstudios.opennotifications.api;

import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.util.EventTitleUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Something that takes over the middle of a player's screen for a while. The mod draws it itself, with
 * the sound that goes with it. Both methods run on the world thread of the player.
 */
public interface Announcement {

    /** The longest an announcement may hold the screen. */
    long MAX_DURATION_MILLIS = 30_000;

    /**
     * @return how long the announcement holds the screen, fades included, from 1 to {@link #MAX_DURATION_MILLIS}.
     */
    long durationMillis();

    /**
     * Shows the announcement. A native title sent from here is shown at once instead of being queued again.
     */
    void show(@Nonnull PlayerRef player);

    /**
     * Takes the announcement off the screen before its end. Only called when it is cancelled while
     * showing: one shown to its end removes itself.
     */
    void hide(@Nonnull PlayerRef player);

    /**
     * A native title, for a mod without a banner of its own.
     *
     * @param icon            path of the icon, or {@code null} for none
     * @param durationSeconds time between the two fades
     * @param soundEventId    sound played with the title, or {@code null} for silence
     */
    @Nonnull
    static Announcement title(@Nonnull Message primary, @Nonnull Message secondary, @Nonnull EventTitleStyle style, @Nullable String icon, float durationSeconds, float fadeInSeconds, float fadeOutSeconds, @Nullable String soundEventId) {
        return new Announcement() {
            @Override
            public long durationMillis() {
                return Math.round((fadeInSeconds + durationSeconds + fadeOutSeconds) * 1000.0);
            }

            @Override
            public void show(@Nonnull PlayerRef player) {
                EventTitleUtil.showEventTitleToPlayer(player, primary, secondary, style, icon, durationSeconds, fadeInSeconds, fadeOutSeconds);
                SoundUtil.playSoundEvent2dToPlayer(player, soundEventId, SoundCategory.UI);
            }

            @Override
            public void hide(@Nonnull PlayerRef player) {
                EventTitleUtil.hideEventTitleFromPlayer(player, 0);
            }
        };
    }
}
