package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

/** Delivers quest credit through each recipient's own quest store and world thread. */
public final class LwePlayerMoments {

    private final Players players;
    private final ComponentType<EntityStore, QuestStoreComponent> storeType;
    private final QuestProgressionService progression;
    private final RunGate gate;

    /** Uses the core's platform to reach players and apply their quest constraints. */
    public LwePlayerMoments(Players players, ComponentType<EntityStore, QuestStoreComponent> storeType,
                            QuestProgressionService progression, RunGate gate) {
        this.players = players;
        this.storeType = storeType;
        this.progression = progression;
        this.gate = gate;
    }

    /** Limits the work to connected recipients so it does not read offline player data. */
    public <Q extends LweQuestProgression<Q>> void count(Collection<UUID> recipients, Class<Q> type,
                                                         @Nullable RunIdentity run, Predicate<Q> accepts) {
        Predicate<Q> allowed = quest -> gate.admits(quest, run) && accepts.test(quest);
        for (UUID playerId : new LinkedHashSet<>(recipients)) {
            if (players.isOnline(playerId)) deliver(playerId, type, allowed, null);
        }
    }

    /** Gives every connected participant a chance to finish before run-bound quests close. */
    public <Q extends LweQuestProgression<Q>> CompletionStage<Void> countBeforeEnd(Collection<UUID> recipients,
            Class<Q> type, RunOutcome outcome, Predicate<Q> accepts) {
        Predicate<Q> allowed = quest -> gate.admitsOutcome(quest, outcome) && accepts.test(quest);
        var completions = new ArrayList<CompletableFuture<Void>>();
        for (UUID playerId : new LinkedHashSet<>(recipients)) {
            if (!players.isOnline(playerId)) continue;

            var completion = new CompletableFuture<Void>();
            completions.add(completion);
            try {
                deliver(playerId, type, allowed, completion);
            } catch (RuntimeException failure) {
                completion.completeExceptionally(failure);
            }
        }
        return CompletableFuture.allOf(completions.toArray(CompletableFuture<?>[]::new));
    }

    private <Q extends LweQuestProgression<Q>> void deliver(UUID playerId, Class<Q> type, Predicate<Q> accepts,
                                                            @Nullable CompletableFuture<Void> completion) {
        players.update(playerId, player -> {
            try {
                var quests = player.getComponent(storeType);
                if (quests != null) progression.progress(new Visitor<>(playerId, type, accepts), quests.getQuestIds());
                if (completion != null) completion.complete(null);
            } catch (RuntimeException failure) {
                if (completion == null) throw failure;
                completion.completeExceptionally(failure);
            }
        });
    }

    private record Visitor<Q extends LweQuestProgression<Q>>(UUID playerId, Class<Q> type, Predicate<Q> accepts)
        implements QuestVisitor<Q> {

        /** Uses the registered type to avoid unrelated quests in the player's index. */
        @Override
        public Class<Q> getQuestType() {
            return type;
        }

        /** Gives the core the actor for its ordinary progress constraints. */
        @Override
        public UUID getActorId() {
            return playerId;
        }

        /** Counts only quests this player holds and this run is allowed to advance. */
        @Override
        public void progress(Q quest) {
            if (quest.getPlayers().contains(playerId) && accepts.test(quest)) {
                quest.apply(new QuantityQuestProgression.Add(1));
            }
        }
    }
}
