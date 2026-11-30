package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.events.RemoveWorldEvent;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Hands out what the {@link OpenQuestAssignment} assets ask for. Each part of an assignment does
 * its share: the trigger recognises an occasion, the scope picks its holders, the repeat weighs
 * what was handed before. This brings occasions to them and reaches the holders picked.
 */
public class QuestAssignmentService {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    /**
     * How often the triggers keeping time are asked where they stand, which bounds how late a
     * period is handed out after it begins.
     */
    private static final long TICK_SECONDS = 30;

    @Nonnull
    private final SharedAssignmentRecords records;

    @Nonnull
    private final AssignmentHolders holders;

    @Nonnull
    private final AssignmentOffer offer;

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

    /**
     * @param scheduler where the schedule is checked, shared with the rest of the server
     */
    public QuestAssignmentService(@Nonnull QuestStorage storage, @Nonnull QuestProgressionService progression, @Nonnull ScopeServices scopes,
                                  @Nonnull Players players, @Nonnull PlayerComponentTypes components, @Nonnull QuestPlayerStateService playerState, @Nonnull Clock clock, @Nonnull ScheduledExecutorService scheduler) {
        this.records = new SharedAssignmentRecords(storage);
        this.holders = new AssignmentHolders(records, progression, scopes, components);
        this.offer = new AssignmentOffer(ids -> progression.progress(new SetStateVisitor(QuestState.FAILED), ids), clock);
        this.scopes = scopes;
        this.players = players;
        this.components = components;
        this.playerState = playerState;
        this.clock = clock;
        this.scheduler = scheduler;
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
     * Starts asking the triggers that keep time where they stand, soon and then every so often: a
     * period that began while the server was down is handed out as it comes back.
     */
    public void start() {
        scheduler.scheduleWithFixedDelay(this::tick, 5, TICK_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Brings an occasion to the assignment's scope, which picks the holders it concerns.
     */
    public void evaluate(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
        assignment.getScope().reach(assignment, occasion, new Reach(assignment, occasion));
    }

    /** Lets a plugin offer occasions only to the triggers its event satisfies. */
    public <T extends AssignmentTrigger> void occur(@Nonnull Class<T> triggerType, @Nonnull Function<T, Optional<Occasion>> occasionOf) {
        forEachAssignment("a pushed occasion", assignment -> {
            AssignmentTrigger trigger = assignment.getTrigger();
            if (!triggerType.isInstance(trigger)) return;

            occasionOf.apply(triggerType.cast(trigger)).ifPresent(occasion -> evaluate(assignment, occasion));
        });
    }

    private void tick() {
        try {
            Instant now = clock.instant();

            forEachAssignment("the schedule", assignment -> {
                Occasion occasion = assignment.getTrigger().onTick(now);
                if (occasion != null) evaluate(assignment, occasion);
            });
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
        UUID playerId = playerConnectEvent.getPlayerRef().getUuid();
        EntityComponents player = EntityComponents.of(playerConnectEvent.getHolder());

        forEachAssignment("a connection", assignment -> {
            Occasion occasion = assignment.getTrigger().onConnect(playerId, player);
            if (occasion != null) evaluate(assignment, occasion);
        });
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

            Occasion occasion = assignment.getTrigger().onEnterWorld(playerRef.getUuid(), player, world);
            if (occasion != null) evaluate(assignment, occasion);
        });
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
     * One occasion of one assignment, reaching the holders its scope picks: each on the thread
     * allowed to touch it, and none settled already for the period. A holder that moves, a player,
     * tells hand-outs apart by place and time; the others by time alone.
     */
    private final class Reach implements AssignmentTargets {

        @Nonnull
        private final OpenQuestAssignment assignment;

        @Nonnull
        private final Occasion occasion;

        private Reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion) {
            this.assignment = assignment;
            this.occasion = occasion;
        }

        @Override
        public void player(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
            String key = occasion.keyFor(true);
            if (isSettled(AssignmentHolders.playerKey(playerId), key)) return;

            offerAll(holders.player(playerId, player), key);
        }

        @Override
        public void onlinePlayers() {
            String key = occasion.keyFor(true);

            for (UUID playerId : players.online()) {
                if (isSettled(AssignmentHolders.playerKey(playerId), key)) continue;

                players.update(playerId, player -> offerAll(holders.player(playerId, player), key));
            }
        }

        @Override
        public void world(@Nonnull World world, @Nullable UUID joining) {
            String key = occasion.keyFor(false);
            if (isSettled(AssignmentHolders.worldKey(world), key)) return;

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
            return occasion.isTracked() && settled.isSettled(holderKey, assignment, key);
        }

        /**
         * Often run later, on another thread, where nothing would report what it throws.
         */
        private void offerAll(@Nonnull AssignmentHolder holder, @Nonnull String key) {
            try {
                boolean tracked = occasion.isTracked();
                for (String questAssetId : assignment.getQuestAssetIds()) {
                    OpenQuestAsset asset = OpenQuestAsset.getAsset(questAssetId);
                    if (asset == null) continue;

                    if (offer.offer(assignment, asset, holder, key, tracked) && tracked) {
                        settled.settle(holder.getKey(), assignment.getId(), questAssetId, key);
                    }
                }
            } catch (RuntimeException e) {
                LOGGER.atWarning().withCause(e).log("Assignment %s failed to reach %s", assignment.getId(), holder.getKey());
            }
        }
    }
}
