package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.QuestAssignmentService;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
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
public final class RunTriggerFeature implements RunLifecycleListener {

    private final QuestAssignmentService assignments;
    private final Players players;
    private final LweSource source;
    private final Function<String, World> worlds;

    /** Keeps participant selection independent of LWE and Hytale's universe singleton. */
    public RunTriggerFeature(QuestAssignmentService assignments, Players players, LweSource source,
                             Function<String, World> worlds) {
        this.assignments = assignments;
        this.players = players;
        this.source = source;
        this.worlds = worlds;
    }

    /** Makes authored assignments decodable before the live event bridge starts. */
    public void registerCodec() {
        AssignmentTrigger.CODEC.register("LivingWorldQuestsRunStarted", LivingWorldQuestsRunStartedTrigger.class,
            LivingWorldQuestsRunStartedTrigger.CODEC);
    }

    /** Uses the offer channel so a joining player can receive and advance the same quest. */
    public void subscribe(RunEvents events) {
        events.subscribeOffers(this);
    }

    /** Reads the incoming holder after the core has restored its quest and assignment records. */
    public void listenForConnections(IEventRegistry registry) {
        registry.registerGlobal(EventPriority.LATE, PlayerConnectEvent.class, this::onConnect);
    }

    /** Reaches players who connected before LWE published its resumed runs. */
    public void catchUpOnline() {
        for (var run : source.runs()) onStarted(run);
    }

    /** Reaches the participants already known when the run starts. */
    @Override
    public void onStarted(RunSnapshot run) {
        offerOnline(run, new LinkedHashSet<>(run.participants()), trigger -> trigger.matches(run));
    }

    /** Reaches a player entering after the run or selected step began. */
    @Override
    public void onJoined(RunJoin join) {
        if (join.player() != null) {
            offerOnline(join.run(), List.of(join.player()), trigger -> trigger.matches(join.run()));
        }
    }

    /** Reaches current participants when an assignment's chosen step is met. */
    @Override
    public void onStep(RunStepReached step) {
        offerOnline(step.run(), new LinkedHashSet<>(step.run().participants()), trigger -> trigger.matches(step));
    }

    private void onConnect(PlayerConnectEvent event) {
        World world = event.getWorld();
        if (world == null) return;

        offerCurrent(world.getName(), world, event.getPlayerRef().getUuid(), EntityComponents.of(event.getHolder()));
    }

    void offerCurrent(String worldName, @Nullable World world, UUID playerId, EntityComponents player) {
        for (var run : source.runs(worldName)) {
            if (run.participants().contains(playerId)) {
                offer(run, world, playerId, player, trigger -> trigger.matches(run));
            }
        }
    }

    private void offerOnline(RunSnapshot run, Collection<UUID> participants,
                             Predicate<LivingWorldQuestsRunStartedTrigger> accepts) {
        if (participants.isEmpty()) return;

        var liveRuns = source.runs(run.world()).stream().map(RunSnapshot::identity).collect(Collectors.toSet());
        if (!liveRuns.contains(run.identity())) return;

        for (UUID playerId : participants) {
            if (players.isOnline(playerId)) {
                players.update(playerId, player -> offer(run, worlds.apply(run.world()), playerId, player, accepts));
            }
        }
    }

    private void offer(RunSnapshot run, @Nullable World world, UUID playerId, EntityComponents player,
                       Predicate<LivingWorldQuestsRunStartedTrigger> accepts) {
        var targeted = Occasion.pushed(RunOccasion.keyOf(run.identity())).concerning(playerId, player);
        var occasion = world == null ? targeted : targeted.in(world);
        assignments.occur(LivingWorldQuestsRunStartedTrigger.class, trigger ->
            accepts.test(trigger) ? Optional.of(occasion) : Optional.empty());
    }
}
