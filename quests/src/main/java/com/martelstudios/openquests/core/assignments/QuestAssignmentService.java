package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.events.RemoveWorldEvent;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsOnDemandSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestScope;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.scopes.ScopeServices;
import com.martelstudios.openquests.core.scopes.world.WorldQuestService;
import com.martelstudios.openquests.core.services.QuestPlayerStateService;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.PlayerComponentTypes;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.SetStateVisitor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Hands out what the {@link OpenQuestAssignment} assets ask for. Each part of an assignment does
 * its share: the source brings an occasion, the scope picks its holders, the policy weighs
 * what was handed before. This brings occasions to them and reaches the holders picked.
 */
public class QuestAssignmentService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    /**
     * How often the schedules are asked where they stand, which bounds how late a
     * period is handed out after it begins.
     */
    private static final long TICK_SECONDS = 30;

    @Nonnull
    private final SharedAssignmentRecords records;

    @Nonnull
    private final AssignmentHolders holders;

    @Nonnull
    private final AssignmentOffer offer;

    @Nonnull
    private final QuestProgressionService progression;

    private final SettledOccasions settled = new SettledOccasions();

    @Nonnull
    private final Clock clock;

    @Nonnull
    private final ScheduledExecutorService scheduler;

    @Nonnull
    private final ScopeServices scopes;

    @Nonnull
    private final Players players;

    @Nonnull
    private final PlayerComponentTypes components;

    @Nonnull
    private final QuestPlayerStateService playerState;

    // Registered by plugins as they set up, read on every arrival
    private final Map<Class<?>, List<ArrivalHandler<?>>> arrivalHandlers = new ConcurrentHashMap<>();

    /**
     * @param scheduler where the schedule is checked, shared with the rest of the server
     */
    public QuestAssignmentService(@Nonnull QuestStorage storage, @Nonnull QuestProgressionService progression, @Nonnull ScopeServices scopes,
                                  @Nonnull Players players, @Nonnull PlayerComponentTypes components, @Nonnull QuestPlayerStateService playerState, @Nonnull Clock clock, @Nonnull ScheduledExecutorService scheduler) {
        this.records = new SharedAssignmentRecords(storage);
        this.holders = new AssignmentHolders(records, progression, scopes, components);
        this.progression = progression;
        this.offer = new AssignmentOffer(ids -> progression.progress(new SetStateVisitor(QuestState.FAILED), ids), clock);
        this.scopes = scopes;
        this.players = players;
        this.components = components;
        this.playerState = playerState;
        this.clock = clock;
        this.scheduler = scheduler;

        onArrival(OpenQuestsConnectSource.class, (source, arrival, offer) -> {
            if (arrival.kind() == Arrival.Kind.CONNECT) offer.accept(Occasion.of(Occasion.CONNECT).concerning(arrival.playerId(), arrival.player()));
        });
        onArrival(OpenQuestsEnterWorldSource.class, (source, arrival, offer) -> {
            World world = arrival.world();
            if (arrival.kind() == Arrival.Kind.ENTER_WORLD && world != null && source.matches(world.getName())) {
                offer.accept(Occasion.of(Occasion.ENTER).concerning(arrival.playerId(), arrival.player()).in(world));
            }
        });
        // A player connecting while a period runs is handed it, not only those online as it began
        onArrival(OpenQuestsScheduleSource.class, (source, arrival, offer) -> {
            if (arrival.kind() == Arrival.Kind.CONNECT) source.occasionAt(clock.instant()).ifPresent(period -> offer.accept(period.concerning(arrival.playerId(), arrival.player())));
        });
    }

    /**
     * Subscribes to the occasions assignments are handed out on.
     */
    public void listen(@Nonnull IEventRegistry events) {
        events.registerGlobal(PlayerConnectEvent.class, this::handlePlayerConnectEvent);
        events.registerGlobal(AddPlayerToWorldEvent.class, this::handleAddPlayerToWorldEvent);
        events.registerGlobal(PlayerDisconnectEvent.class, event -> settled.forget(AssignmentHolders.playerKey(event.getPlayerRef().getUuid())));
        events.registerGlobal(RemoveWorldEvent.class, this::handleRemoveWorldEvent);
    }

    /**
     * Starts asking the schedules where they stand, soon and then every so often: a
     * period that began while the server was down is handed out as it comes back.
     */
    public void start() {
        scheduler.scheduleWithFixedDelay(this::tick, 5, TICK_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Brings an occasion to the assignment's scope, which picks the holders it concerns.
     */
    public void evaluate(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
        reach(assignment, occasion, false);
    }

    /**
     * Hands an {@code OnDemand} assignment out for an item used, an answer or a reward, on the
     * caller's thread, so the caller knows at once whether it was spent.
     *
     * @return the best result over the holders reached; one reached later, on another thread, as
     * handed out. Any other source is refused, logged, as nothing eligible.
     */
    @Nonnull
    public AssignmentResult assignOnDemand(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
        return onDemand(assignment, occasion, false);
    }

    /**
     * Tells what {@link #assignOnDemand} would do now, running the same seeded draw and storing
     * nothing, so an icon shows exactly when the next use hands a quest out.
     *
     * @return the result the next use would give; a holder only reachable on another thread, as
     * handed out.
     */
    @Nonnull
    public AssignmentResult previewOnDemand(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
        return onDemand(assignment, occasion, true);
    }

    @Nonnull
    private AssignmentResult onDemand(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, boolean preview) {
        if (!(assignment.getSource() instanceof OpenQuestsOnDemandSource)) {
            LOGGER.atWarning().log("Assignment %s was asked for on demand, but its source is not OnDemand: nothing handed out", assignment.getId());
            return AssignmentResult.NOTHING_ELIGIBLE;
        }
        return reach(assignment, occasion, preview);
    }

    @Nonnull
    private AssignmentResult reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, boolean preview) {
        AssignmentOffer.Chain chain = null;
        if (assignment.getLine() == Line.CONTINUE) {
            AbstractQuestProgression<?> parent = occasion.getParent();
            if (parent == null) {
                LOGGER.atWarning().log("Assignment %s continues a chain, but occasion %s follows no quest: nothing handed out", assignment.getId(), occasion.getIdentity());
                return AssignmentResult.NOTHING_ELIGIBLE;
            }
            chain = new AssignmentOffer.Chain(parent, progression.headOf(parent));
        }
        Reach reach = new Reach(assignment, occasion, chain, preview);
        assignment.getScope().reach(assignment, occasion, reach);
        return reach.result;
    }

    /** Lets a plugin offer occasions only to the sources its event satisfies. */
    public <T extends AssignmentSource> void occur(@Nonnull Class<T> sourceType, @Nonnull Function<T, Optional<Occasion>> occasionOf) {
        forEachAssignment("a pushed occasion", assignment -> {
            AssignmentSource source = assignment.getSource();
            if (!sourceType.isInstance(source)) return;

            occasionOf.apply(sourceType.cast(source)).ifPresent(occasion -> evaluate(assignment, occasion));
        });
    }

    /** Lets a plugin source catch arriving players up on what it owes them. */
    public final <T extends AssignmentSource> void onArrival(@Nonnull Class<T> sourceType, @Nonnull ArrivalHandler<T> handler) {
        arrivalHandlers.computeIfAbsent(sourceType, type -> new CopyOnWriteArrayList<>()).add(handler);
    }

    /**
     * Each assignment hears the arrival through the handlers of its source type, one that throws
     * leaving the others to run.
     */
    @SuppressWarnings("unchecked")
    void arrive(@Nonnull Arrival arrival) {
        forEachAssignment("an arrival", assignment -> {
            AssignmentSource source = assignment.getSource();
            arrivalHandlers.forEach((sourceType, handlers) -> {
                if (!sourceType.isInstance(source)) return;

                // Registered under that type by onArrival, so it takes this source
                for (ArrivalHandler<?> handler : handlers) ((ArrivalHandler<AssignmentSource>) handler).arrive(source, arrival, occasion -> offerLater(assignment, occasion));
            });
        });
    }

    /** A handler may offer after the arrival returned, outside the per-assignment guard. */
    private void offerLater(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
        try {
            evaluate(assignment, occasion);
        } catch (RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Assignment %s failed on a deferred arrival offer", assignment.getId());
        }
    }

    private void tick() {
        try {
            Instant now = clock.instant();
            occur(OpenQuestsScheduleSource.class, source -> source.occasionAt(now));
        } catch (Throwable e) {
            // Anything thrown out of a scheduled task cancels every tick after it, silently
            LOGGER.atWarning().withCause(e).log("Handing out scheduled quests failed");
        }
    }

    /**
     * Through the incoming holder: the player is not online yet, and what is written to their
     * stored data would be overwritten.
     */
    private void handlePlayerConnectEvent(@Nonnull PlayerConnectEvent playerConnectEvent) {
        arrive(new Arrival(playerConnectEvent.getPlayerRef().getUuid(), EntityComponents.of(playerConnectEvent.getHolder()), null, Arrival.Kind.CONNECT));
    }

    /**
     * The group a world belongs to takes its running quests up first, so that an occasion the
     * entry is finds the world already in its group.
     */
    private void handleAddPlayerToWorldEvent(@Nonnull AddPlayerToWorldEvent addPlayerToWorldEvent) {
        PlayerRef playerRef = addPlayerToWorldEvent.getHolder().getComponent(PlayerRef.getComponentType());
        if (playerRef == null) return;

        EntityComponents player = EntityComponents.of(addPlayerToWorldEvent.getHolder());
        World world = addPlayerToWorldEvent.getWorld();

        forEachAssignment("a world entry", assignment -> {
            String group = assignment.getScope().groupOf(assignment, world);
            if (group != null) scopes.worldGroups().enter(group, world, playerRef.getUuid());
        });
        arrive(new Arrival(playerRef.getUuid(), player, world, Arrival.Kind.ENTER_WORLD));
    }

    /**
     * @return the teams of that type the occasion reaches: its player's, or for an occasion with
     * none, those of every player online here, read from their sessions on the calling thread.
     */
    @Nonnull
    Set<UUID> teamsReached(@Nonnull String teamType, @Nonnull Occasion occasion) {
        EntityComponents player = occasion.getPlayer();
        if (player != null) {
            QuestStoreComponent questStore = player.getComponent(components.questStore());
            UUID teamId = questStore == null ? null : questStore.getTeams().get(teamType);
            return teamId == null ? Set.of() : Set.of(teamId);
        }

        Set<UUID> teamIds = new HashSet<>();
        for (UUID playerId : players.online()) {
            QuestStoreComponent questStore = playerState.getQuestStore(playerId);
            UUID teamId = questStore == null ? null : questStore.getTeams().get(teamType);
            if (teamId != null) teamIds.add(teamId);
        }
        return teamIds;
    }

    /**
     * Lets go of what is kept in memory for that holder, the storage keeping its records: read
     * again the next time something is handed to it.
     */
    public void forgetHolder(@Nonnull String holderKey) {
        settled.forget(holderKey);
        records.forget(holderKey);
    }

    /**
     * Deletes the records of a holder gone for good, a disbanded team.
     */
    public void deleteHolder(@Nonnull String holderKey) {
        settled.forget(holderKey);
        records.delete(holderKey);
    }

    /**
     * Gives a holder what another was handed, so a player going on alone from a team is not
     * handed again what the team already got. A record the holder already has is kept.
     */
    public void copyHolder(@Nonnull String fromKey, @Nonnull String toKey) {
        records.reload(fromKey);
        records.get(fromKey).snapshot().forEach((assignmentId, byAsset) -> byAsset.forEach((questAssetId, record) -> records.claim(toKey, assignmentId, questAssetId, null, record)));
    }

    /**
     * A world closing for good takes its records with it, deleted from the store as it closes.
     */
    private void handleRemoveWorldEvent(@Nonnull RemoveWorldEvent removeWorldEvent) {
        String key = AssignmentHolders.worldKey(removeWorldEvent.getWorld());
        settled.forget(key);
        records.forget(key);
    }

    /**
     * Each assignment on its own: one that throws, a storage that failed, leaves the others to
     * run, and never reaches the event it was answering.
     */
    private void forEachAssignment(@Nonnull String occasion, @Nonnull Consumer<OpenQuestAssignment> action) {
        for (OpenQuestAssignment assignment : assignments()) {
            try {
                action.accept(assignment);
            } catch (RuntimeException e) {
                LOGGER.atWarning().withCause(e).log("Assignment %s failed on %s", assignment.getId(), occasion);
            }
        }
    }

    List<OpenQuestAssignment> assignments() {
        return List.copyOf(OpenQuestAssignment.getAssetMap().getAssetMap().values());
    }

    /**
     * @return the asset to hand out under that id, {@code null} if it, or a step of it, is gone.
     */
    @Nullable
    OpenQuestAsset asset(@Nonnull String questAssetId) {
        OpenQuestAsset asset = OpenQuestAsset.getAsset(questAssetId);
        return asset != null && asset.isComplete() ? asset : null;
    }

    /**
     * One occasion of one assignment, reaching the holders its scope picks: each on the thread
     * allowed to touch it, and none settled already for a lasting one. A holder that moves, a player,
     * tells hand-outs apart by place and time; the others by time alone.
     */
    private final class Reach implements AssignmentTargets {

        @Nonnull
        private final OpenQuestAssignment assignment;

        @Nonnull
        private final Occasion occasion;

        // Only a lasting occasion comes back while it runs, so only it is worth settling
        private final boolean lasting;

        @Nullable
        private final AssignmentOffer.Chain chain;

        // Read by the caller once the scope returns; what a later thread writes is too late to matter
        @Nonnull
        private AssignmentResult result = AssignmentResult.NOTHING_ELIGIBLE;

        // Decides, storing nothing, to tell what the next use would do
        private final boolean preview;

        private Reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, @Nullable AssignmentOffer.Chain chain, boolean preview) {
            this.assignment = assignment;
            this.occasion = occasion;
            this.chain = chain;
            this.preview = preview;
            this.lasting = !assignment.getSource().instant();
        }

        @Override
        public void player(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
            String key = occasion.keyFor(true);
            if (isSettled(AssignmentHolders.playerKey(playerId), key)) return;

            offerAll(holders.player(playerId, player), key);
        }

        @Override
        public void onlinePlayers() {
            eachPlayer(players.online());
        }

        @Override
        public void players(@Nonnull Collection<UUID> playerIds) {
            eachPlayer(playerIds);
        }

        private void eachPlayer(@Nonnull Collection<UUID> playerIds) {
            String key = occasion.keyFor(true);

            for (UUID playerId : playerIds) {
                if (isSettled(AssignmentHolders.playerKey(playerId), key)) continue;

                AtomicBoolean ran = new AtomicBoolean();
                players.update(playerId, player -> {
                    ran.set(true);
                    offerAll(holders.player(playerId, player), key);
                });
                if (!ran.get()) later();
            }
        }

        /**
         * A holder reached later, on another thread, cannot tell its result in time: reported handed
         * out, a caller on demand being on that holder's thread in practice.
         */
        private void later() {
            result = AssignmentResult.HANDED_OUT;
        }

        /**
         * Only a continuation reaches a chain: {@code Chain} is refused at load with any other line.
         */
        @Override
        public void chain() {
            if (chain == null) return;

            QuestScope scope = chain.head().getScope();
            AssignmentHolder shared = scope != null && scope.isReachable(scopes) ? holders.chain(scope) : null;
            if (shared == null) {
                eachPlayer(List.copyOf(chain.parent().getPlayers()));
                return;
            }

            String key = occasion.keyFor(false);
            if (!isSettled(shared.getKey(), key)) offerAll(shared, key);
        }

        @Override
        public void world(@Nonnull World world, @Nullable UUID joining) {
            String key = occasion.keyFor(false);
            if (isSettled(AssignmentHolders.worldKey(world), key)) return;

            if (!world.isInThread()) {
                later();
                if (preview) return;
            }
            WorldQuestService.onThreadOf(world, () -> offerAll(holders.world(world, joining), key));
        }

        @Override
        public void group(@Nonnull String group, @Nullable UUID joining) {
            String key = occasion.keyFor(false);
            if (isSettled(AssignmentHolders.groupKey(group), key)) return;

            offerAll(holders.group(group, joining), key);
        }

        @Override
        public void universe(@Nullable UUID joining) {
            String key = occasion.keyFor(false);
            if (isSettled(AssignmentHolders.universeKey(), key)) return;

            offerAll(holders.universe(joining), key);
        }

        @Override
        public void team(@Nonnull String teamType, @Nonnull Occasion occasion) {
            UUID joining = occasion.getPlayer() != null ? occasion.getPlayerId() : null;
            String key = occasion.keyFor(false);

            for (UUID teamId : teamsReached(teamType, occasion)) {
                if (isSettled(AssignmentHolders.teamKey(teamId), key)) continue;

                offerAll(holders.team(teamId, joining), key);
            }
        }

        private boolean isSettled(@Nonnull String holderKey, @Nonnull String key) {
            return lasting && settled.isSettled(holderKey, assignment, key);
        }

        /**
         * Often run later, on another thread, where nothing would report what it throws.
         */
        private void offerAll(@Nonnull AssignmentHolder holder, @Nonnull String key) {
            try {
                AssignmentOffer.Handout handout = new AssignmentOffer.Handout(assignment, holder, key, chain, occasion.getGiver());
                if (assignment.draws()) {
                    offerDrawn(handout);
                    return;
                }
                for (String questAssetId : assignment.getQuestAssetIds()) {
                    OpenQuestAsset asset = asset(questAssetId);
                    if (asset == null) continue;

                    AssignmentResult offered = preview
                        ? offer.preview(handout, asset)
                        : offer.offer(handout, asset);
                    result = result.or(offered);
                    if (offered != AssignmentResult.NOTHING_ELIGIBLE && lasting && !preview) {
                        settled.settle(holder.getKey(), assignment.getId(), questAssetId, key);
                    }
                }
            } catch (RuntimeException e) {
                LOGGER.atWarning().withCause(e).log("Assignment %s failed to reach %s", assignment.getId(), holder.getKey());
            }
        }

        /**
         * A draw settles the whole assignment for that holder, hit or miss.
         */
        private void offerDrawn(@Nonnull AssignmentOffer.Handout handout) {
            List<OpenQuestAsset> assets = new ArrayList<>();
            for (String questAssetId : assignment.getQuestAssetIds()) {
                OpenQuestAsset asset = asset(questAssetId);
                if (asset != null) assets.add(asset);
            }

            AssignmentResult drawn = preview
                ? offer.previewDrawn(handout, assets)
                : offer.offerDrawn(handout, assets);
            result = result.or(drawn);
            if (drawn != AssignmentResult.NOTHING_ELIGIBLE && lasting && !preview) {
                settled.settle(handout.holder().getKey(), assignment.getId(), AssignmentOffer.DRAWN, handout.occasion());
            }
        }
    }
}
