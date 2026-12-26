package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.assetstore.map.AssetMapWithIndexes;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.martelstudios.openquests.core.events.QuestCompletedEvent;
import com.martelstudios.openquests.core.events.QuestPlayerAbandonedEvent;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.themes.QuestThemes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;
import java.util.UUID;


/**
 * What a player hears and sees when a quest of theirs ends: a banner over the middle of the screen,
 * drawn by the HUD theme or the native title, and a cue of its own for every outcome.
 *
 * <p>A presentation choice rather than part of the quest system: the outcome is already decided
 * and paid by the time this runs, and a server wanting its own feedback leaves the feature out.
 */
public class QuestFeedbackService {

    /**
     * The zone discovery fanfare, which ducks the music under itself. Every sound below plays one
     * instance at a time, so quests ending together are heard once rather than stacked.
     */
    private static final String DEFAULT_SUCCESSFUL_SOUND = "SFX_OpenQuests_Quest_Successful";

    private static final String DEFAULT_FAILED_SOUND = "SFX_OpenQuests_Quest_Failed";

    /**
     * A sheet of paper set down.
     */
    private static final String DEFAULT_ABANDONED_SOUND = "SFX_OpenQuests_Quest_Abandoned";

    private final QuestThemes themes;
    private final QuestBannerStage banners;
    private final OutcomeStage stage;

    /**
     * @param themes  gives the HUD display and theme the outcome is shown with
     * @param banners plays the banners of themes that have one
     * @param stage   decides when each outcome plays
     */
    public QuestFeedbackService(@Nonnull QuestThemes themes, @Nonnull QuestBannerStage banners, @Nonnull OutcomeStage stage) {
        this.themes = themes;
        this.banners = banners;
        this.stage = stage;
    }

    /**
     * Announces the completed or failed outcomes to everyone still holding the quest.
     */
    void handleQuestCompleted(@Nonnull QuestCompletedEvent event) {
        AbstractQuestProgression<?> quest = event.getQuest();

        // Ignore abandoned quests from scripts
        if (event.getState() == QuestState.ABANDONED) return;

        if (!isAnnounced(quest)) return;

        for (UUID playerId : quest.getPlayers()) {
            announce(playerId, quest, event.getState());
        }
    }

    /**
     * Announces the abandoned outcome to the player that left the quest.
     */
    void handleQuestPlayerAbandoned(@Nonnull QuestPlayerAbandonedEvent event) {
        AbstractQuestProgression<?> quest = event.getQuest();
        if (!isAnnounced(quest)) return;

        announce(event.getPlayerId(), quest, QuestState.ABANDONED);
    }

    /**
     * Only for a player who is there to hear it. Nothing is written down for one who is offline.
     */
    private void announce(@Nonnull UUID playerId, @Nonnull AbstractQuestProgression<?> quest, @Nonnull QuestState state) {
        PlayerRef playerRef = Universe.get().getPlayer(playerId);
        if (playerRef == null) return;

        QuestBanner banner = bannerOf(quest, state);
        QuestOutcomeAnnouncer announcer = themes.hudDisplay().announcer(themes.hudBanner().orElse(null), banners);
        String sound = resolveSound(quest, state);

        stage.submit(new QuestOutcome(playerRef, quest.getId(), announcer, banner, () -> playSound(playerRef, sound)));
    }

    /**
     * The quest's own name and the line saying what became of it.
     */
    @Nonnull
    private static QuestBanner bannerOf(@Nonnull AbstractQuestProgression<?> quest, @Nonnull QuestState state) {
        QuestBannerKind kind = switch (state) {
            case SUCCESSFUL -> QuestBannerKind.SUCCESSFUL;
            case FAILED -> QuestBannerKind.FAILED;
            case ABANDONED -> QuestBannerKind.ABANDONED;
            default -> throw new IllegalArgumentException("A quest does not end " + state);
        };

        Message status = Message.translation("openquests.feedback." + kind.name().toLowerCase(Locale.ROOT));
        return new QuestBanner(kind, status, quest.getTitle(), null);
    }

    /**
     * Two-dimensional and to that player alone: the quest ended for them, wherever they were
     * standing when it did.
     */
    private void playSound(@Nonnull PlayerRef playerRef, @Nullable String soundEventId) {
        if (soundEventId == null) return;

        int soundEventIndex = SoundEvent.getAssetMap().getIndex(soundEventId);
        if (soundEventIndex == AssetMapWithIndexes.NOT_FOUND) return;

        SoundUtil.playSoundEvent2dToPlayer(playerRef, soundEventIndex, SoundCategory.UI);
    }

    /**
     * @return the sound event the asset named, the default for that outcome, or {@code null} for
     * an asset that named the empty string, which is how one outcome is made to end in silence.
     */
    @Nullable
    private String resolveSound(@Nonnull AbstractQuestProgression<?> quest, @Nonnull QuestState state) {
        OpenQuestAsset asset = quest.getAsset();
        String sound = asset == null ? null : asset.getSound(state);

        if (sound == null) sound = defaultSound(state);

        return sound == null || sound.isEmpty() ? null : sound;
    }

    @Nullable
    private static String defaultSound(@Nonnull QuestState state) {
        return switch (state) {
            case SUCCESSFUL -> DEFAULT_SUCCESSFUL_SOUND;
            case FAILED -> DEFAULT_FAILED_SOUND;
            case ABANDONED -> DEFAULT_ABANDONED_SOUND;
            default -> null;
        };
    }

    /**
     * @return what the quest says about announcing itself, and nothing else. A quest kept off the
     * panel and out of the journal still ends out loud unless it asked not to: being worth hiding
     * and being worth a fanfare are not the same question.
     */
    private static boolean isAnnounced(@Nonnull AbstractQuestProgression<?> quest) {
        return quest.isAnnounceOutcome() && !quest.isKeptSecret();
    }
}
