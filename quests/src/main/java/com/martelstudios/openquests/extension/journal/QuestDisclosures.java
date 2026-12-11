package com.martelstudios.openquests.extension.journal;

import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecret;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestVisibility;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.extension.quests.composite.CompositeQuestProgression;
import com.martelstudios.openquests.extension.quests.composite.CompositeStep;
import com.martelstudios.openquests.extension.quests.composite.CompositeSteps;
import com.martelstudios.openquests.extension.rewards.grantquest.GrantedQuests;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What one player may read of any quest, held or not. Built anew for each draw, from the quests
 * they hold at that moment.
 */
public final class QuestDisclosures {

    private final Collection<AbstractQuestProgression<?>> held;
    private final CompositeSteps steps;
    private final Function<String, OpenQuestAsset> assets;
    private final Function<OpenQuestAsset, Set<String>> grants;

    /** Read on the first question needing it, which few quests ask. */
    @Nullable
    private Set<String> next;

    /**
     * @param held   the quests the player holds, running or ended
     * @param quests finds a quest still in memory, and answers {@code null} for one that is not
     * @param assets finds an asset by id, and answers {@code null} for an unknown one
     * @param grants the ids of the quests an asset hands out
     */
    QuestDisclosures(@Nonnull Collection<AbstractQuestProgression<?>> held, @Nonnull Function<UUID, AbstractQuestProgression<?>> quests,
                     @Nonnull Function<String, OpenQuestAsset> assets, @Nonnull Function<OpenQuestAsset, Set<String>> grants) {
        this.held = held;
        this.steps = new CompositeSteps(quests, assets);
        this.assets = assets;
        this.grants = grants;
    }

    /**
     * @param store the player's quests, or {@code null} for a player with none loaded.
     */
    @Nonnull
    public static QuestDisclosures of(@Nonnull QuestProgressionService progression, @Nullable QuestStoreComponent store) {
        List<AbstractQuestProgression<?>> held = new ArrayList<>();
        if (store != null) {
            for (UUID questId : store.getQuestIds()) {
                AbstractQuestProgression<?> quest = progression.getQuest(questId);
                if (quest != null) held.add(quest);
            }
        }
        return new QuestDisclosures(held, progression::getQuest, OpenQuestAsset::getAsset, asset -> GrantedQuests.of(asset).keySet());
    }

    /**
     * @param target a quest id or an asset id
     */
    @Nonnull
    public QuestDisclosure of(@Nonnull String target) {
        AbstractQuestProgression<?> run = run(target);
        OpenQuestAsset asset = run != null ? run.getAsset() : assets.apply(target);
        if (run == null && asset == null) return QuestDisclosure.ABSENT;

        boolean visible = run != null ? run.isVisible() : isReached(asset.getVisibility(), target);
        if (!visible) return QuestDisclosure.ABSENT;

        QuestSecret secret = asset == null ? null : asset.getSecret();
        if (secret == null) return QuestDisclosure.REVEALED;

        boolean revealed = run != null ? !run.isSecret() : isReached(secret.getUntil(), target);
        return revealed ? QuestDisclosure.REVEALED : QuestDisclosure.MASKED;
    }

    /**
     * @return the secret masking that quest, or {@code null} when nothing masks it.
     */
    @Nullable
    public QuestSecret secretOf(@Nonnull String target) {
        if (of(target) != QuestDisclosure.MASKED) return null;

        AbstractQuestProgression<?> run = run(target);
        return (run != null ? run.getAsset() : assets.apply(target)).getSecret();
    }

    /**
     * The player's quest answering to {@code target}, running or finished, steps of a chain
     * included. Of several runs of one asset, the one still going, or else the one that ended last.
     */
    @Nullable
    AbstractQuestProgression<?> run(@Nonnull String target) {
        AbstractQuestProgression<?> best = null;

        for (AbstractQuestProgression<?> quest : held) {
            // A quest id names one run, and there is nothing to choose between
            if (target.equals(quest.getId().toString())) return quest;

            if (!target.equals(quest.getAssetId())) continue;

            if (best == null || isLater(quest, best)) best = quest;
        }
        return best;
    }

    /**
     * Without a run, only a chain the player holds can still speak for a quest, having recorded
     * how that step ended.
     */
    private boolean isReached(@Nonnull QuestVisibility moment, @Nonnull String assetId) {
        if (moment.isReachedBy(null)) return true;
        if (moment == QuestVisibility.WHEN_NEXT && next().contains(assetId)) return true;

        for (AbstractQuestProgression<?> quest : held) {
            if (!(quest instanceof CompositeQuestProgression composite)) continue;

            for (CompositeStep step : steps.allIn(composite)) {
                if (step.asset() == null || !assetId.equals(step.asset().getId())) continue;

                QuestState recorded = step.run() != null ? step.run().getState() : step.recorded();
                if (moment.isReachedByOutcome(recorded)) return true;
            }
        }
        return false;
    }

    @Nonnull
    private Set<String> next() {
        if (next != null) return next;

        next = new HashSet<>();
        for (AbstractQuestProgression<?> quest : held) {
            OpenQuestAsset asset = quest.getAsset();
            if (asset != null) next.addAll(grants.apply(asset));
        }
        return next;
    }

    /**
     * A run still going beats one that is over, whenever it ended. Between two that are over the
     * later one wins, and one left without a date is the oldest there is.
     */
    private static boolean isLater(@Nonnull AbstractQuestProgression<?> quest, @Nonnull AbstractQuestProgression<?> than) {
        if (!quest.isCompleted()) return true;
        if (!than.isCompleted()) return false;

        Instant at = quest.getCompletedAt();
        Instant other = than.getCompletedAt();

        return at != null && (other == null || at.isAfter(other));
    }
}
