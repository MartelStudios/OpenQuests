package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * The banner a HUD theme draws itself, played with that theme's look.
 */
public final class BannerAnnouncer implements QuestOutcomeAnnouncer {

    private final QuestBannerStage stage;
    private final QuestBannerLook look;

    public BannerAnnouncer(@Nonnull QuestBannerStage stage, @Nonnull QuestBannerLook look) {
        this.stage = stage;
        this.look = look;
    }

    @Override
    public void announce(@Nonnull PlayerRef player, @Nonnull QuestBanner banner) {
        stage.play(player.getUuid(), banner, look);
    }

    @Override
    public long durationMillis() {
        return look.fadeInMillis() + look.holdMillis() + look.fadeOutMillis();
    }

    @Override
    public void withdraw(@Nonnull PlayerRef player) {
        stage.stop(player.getUuid());
    }
}
