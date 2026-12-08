package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.Arrival;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;
import com.martelstudios.openquests.livingworldquests.run.RunLifecycleListener;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Offers each matching run to its participants through the existing assignment scopes. */
public final class RunSourceFeature implements RunLifecycleListener {

    private final QuestAssignmentService assignments;
    private final Players players;
    private final LweSource source;
    private final Function<String, World> worlds;

    /** Keeps participant selection independent of LWE and Hytale's universe singleton. */
    public RunSourceFeature(QuestAssignmentService assignments, Players players, LweSource source,
                            Function<String, World> worlds) {
        this.assignments = assignments;
        this.players = players;
        this.source = source;
        this.worlds = worlds;
    }

    /** Makes authored assignments decodable before the live event bridge starts. */
    public void registerCodec() {
        AssignmentSource.CODEC.register("LivingWorldQuestsRunStarted", LivingWorldQuestsRunStartedSource.class,
            LivingWorldQuestsRunStartedSource.CODEC);
    }

    /** Uses the offer channel so a joining player can receive and advance the same quest. */
    public void subscribe(RunEvents events) {
        events.subscribeOffers(this);
    }

    /** Hands a participant connecting during a run the quest they missed while away. */
    public void registerArrivals(QuestAssignmentService assignments) {
        assignments.onArrival(LivingWorldQuestsRunStartedSource.class, (source, arrival, offer) -> {
            if (arrival.kind() != Arrival.Kind.CONNECT) return;

            // A connection carries no world yet, so every run the player takes part in is checked.
            for (var run : this.source.runs()) {
                if (run.participants().contains(arrival.playerId()) && source.matches(run)) {
                    offer.accept(occasion(run, worlds.apply(run.world()), arrival.playerId(), arrival.player()));
                }
            }
        });
    }

    /** Reaches players who connected before LWE resumed its runs, which the core's arrival found empty. */
    public void catchUpOnline() {
        for (var run : source.runs()) onStarted(run);
    }

    /** Reaches the participants already known when the run starts. */
    @Override
    public void onStarted(RunSnapshot run) {
        offerOnline(run, new LinkedHashSet<>(run.participants()), source -> source.matches(run));
    }

    /** Reaches a player entering after the run or selected step began. */
    @Override
    public void onJoined(RunJoin join) {
        if (join.player() != null) {
            offerOnline(join.run(), List.of(join.player()), source -> source.matches(join.run()));
        }
    }

    /** Reaches current participants when an assignment's chosen step is met. */
    @Override
    public void onStep(RunStepReached step) {
        offerOnline(step.run(), new LinkedHashSet<>(step.run().participants()), source -> source.matches(step));
    }

    private void offerOnline(RunSnapshot run, Collection<UUID> participants,
                             Predicate<LivingWorldQuestsRunStartedSource> accepts) {
        if (participants.isEmpty()) return;

        var liveRuns = source.runs(run.world()).stream().map(RunSnapshot::identity).collect(Collectors.toSet());
        if (!liveRuns.contains(run.identity())) return;

        for (UUID playerId : participants) {
            if (players.isOnline(playerId)) {
                players.update(playerId, player -> {
                    var occasion = occasion(run, worlds.apply(run.world()), playerId, player);
                    assignments.occur(LivingWorldQuestsRunStartedSource.class, source ->
                        accepts.test(source) ? Optional.of(occasion) : Optional.empty());
                });
            }
        }
    }

    private static Occasion occasion(RunSnapshot run, @Nullable World world, UUID playerId, EntityComponents player) {
        var targeted = Occasion.pushed(RunOccasion.keyOf(run.identity())).concerning(playerId, player);
        return world == null ? targeted : targeted.in(world);
    }
}
