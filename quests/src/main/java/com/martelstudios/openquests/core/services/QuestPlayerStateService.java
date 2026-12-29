package com.martelstudios.openquests.core.services;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.martelstudios.openquests.core.events.QuestCompletedEvent;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestCompletions;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestTally;
import com.martelstudios.openquests.core.persistence.PlayerMessage;
import com.martelstudios.openquests.core.rewards.models.PendingRewards;
import com.martelstudios.openquests.core.persistence.PlayerQuestRecord;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.rewards.services.QuestRewardService;
import com.martelstudios.openquests.core.rewards.stores.PendingRewardStore;
import com.martelstudios.openquests.core.rewards.stores.PendingRewardStoreComponent;
import com.martelstudios.openquests.core.stores.PlayerComponentTypes;
import com.martelstudios.openquests.core.stores.QuestProgressionStore;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.teams.TeamChange;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * A player's session, from the storage's point of view: everything they hold is read back when
 * they connect and written out when they leave.
 *
 * <p>This is what makes one database serve several servers: nothing of a player's quests lives in
 * their entity file, so the server they land on next reads the same rows the last one wrote.
 */
public class QuestPlayerStateService {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final QuestProgressionStore progressionStore;
    private final QuestStorage storage;

    /**
     * The components of everyone online, held by reference: a {@code Store} only hands one over on
     * its own world thread, and neither the save pass nor a shutdown runs there. Safe to read from
     * anywhere, the ECS moving components by reference and their contents being concurrent.
     */
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    private final QuestRewardService rewardService;
    private final Players players;
    private final PlayerComponentTypes components;

    /**
     * Applies a team change on the player's thread; set by the team service, built after this one.
     */
    @Nullable
    private volatile TeamChangeHandler teamChangeHandler;
    private volatile BiConsumer<UUID, TeamChange> prepareTeamChange = (player, change) -> {};
    private volatile BiPredicate<UUID, TeamChange> currentTeamChange = (player, change) -> true;
    private Function<AbstractQuestProgression<?>, Set<UUID>> completionPlayers = quest -> Set.copyOf(quest.getPlayers());

    /** Shares the reward service's committed membership resolution when a quest ends during a move. */
    public void completionPlayers(@Nonnull Function<AbstractQuestProgression<?>, Set<UUID>> resolve) {
        completionPlayers = resolve;
    }

    public QuestPlayerStateService(@Nonnull QuestProgressionStore progressionStore, @Nonnull QuestRewardService rewardService, @Nonnull Players players, @Nonnull PlayerComponentTypes components) {
        this.progressionStore = progressionStore;
        this.storage = progressionStore.getStorage();
        this.rewardService = rewardService;
        this.players = players;
        this.components = components;
    }

    /**
     * Subscribes to connections, disconnections and quest ends, which load, save and tally records.
     */
    public void listen(@Nonnull IEventRegistry events) {
        // EventPriority.FIRST, so the quests are back in the store before any scope resolves an id
        // against it and takes a miss for a quest that does exist
        events.registerGlobal(EventPriority.FIRST, PlayerConnectEvent.class, this::handlePlayerConnectEvent);
        // EventPriority.LAST, so whatever another listener does on the way out is written too
        events.registerGlobal(EventPriority.LAST, PlayerDisconnectEvent.class, this::handlePlayerDisconnectEvent);
        // Ahead of EventPriority.FIRST, where rewards are paid: a quest they hand out, the same one's
        // retry included, is judged on a record that already counts this end
        events.registerGlobal((short) (Short.MIN_VALUE + 1), QuestCompletedEvent.class, this::handleQuestCompletedEvent);
    }

    /**
     * Reads a player back: their record first, then every quest it names, in one go. Hosting them
     * first, which waits for the server they come from to have written them out.
     */
    private void handlePlayerConnectEvent(@Nonnull PlayerConnectEvent playerConnectEvent) {
        host(playerConnectEvent.getPlayerRef().getUuid(), EntityComponents.of(playerConnectEvent.getHolder()));
    }

    /**
     * Opens the session of a connecting player: their record and quests read into the components
     * handed in, which the player is still being built from.
     */
    public void host(@Nonnull UUID playerId, @Nonnull EntityComponents holder) {
        PlayerQuestRecord record = storage.hostPlayer(playerId);

        // What other servers left them while they were away, let go of once the record holding it is written
        Set<UUID> delivered = ConcurrentHashMap.newKeySet();
        Set<UUID> seen = ConcurrentHashMap.newKeySet();
        List<PlayerMessage> teamChanges = new CopyOnWriteArrayList<>();
        for (PlayerMessage message : storage.loadMessages(List.of(playerId))) {
            message.applyTo(record);
            seen.add(message.getId());
            // A team change is let go of once applied, at connection
            if (message.getTeam() != null) teamChanges.add(message);
            else delivered.add(message.getId());
        }
        // Messages left in the same millisecond load in any order: the backend revision is the real one
        teamChanges.sort(Comparator.comparingLong(message -> message.getTeam().revision()));

        List<AbstractQuestProgression<?>> held = progressionStore.loadForPlayer(playerId);

        Set<UUID> resolved = new HashSet<>(held.size());
        for (AbstractQuestProgression<?> quest : held) {
            resolved.add(quest.getId());
        }

        if (resolved.size() != record.getQuestIds().size()) {
            LOGGER.atInfo().log("Player %s: %d of the %d quests on record answered", playerId, resolved.size(), record.getQuestIds().size());
        }

        // Kept on record, so that a quest set aside comes back with its asset rather than for good
        for (UUID questId : record.getQuestIds()) {
            if (progressionStore.isSetAside(questId)) resolved.add(questId);
        }

        QuestStoreComponent questStore = holder.ensureAndGetComponent(components.questStore());
        questStore.restore(resolved, record.getAssignments(), record.getCompletions(), record.getTracking(), record.getHud(), record.getTeams());

        PendingRewardStoreComponent rewards = holder.ensureAndGetComponent(components.pendingRewards());
        rewards.pending.restore(record.getPendingRewards());

        sessions.put(playerId, new Session(questStore, rewards, delivered, seen, teamChanges));
    }

    /**
     * Writes the player out and gives back what their session brought in, without which the store
     * only grows. Dispatched more than once for one departure, so the session is taken first and
     * the rest runs for whoever got it.
     */
    private void handlePlayerDisconnectEvent(@Nonnull PlayerDisconnectEvent playerDisconnectEvent) {
        UUID playerId = playerDisconnectEvent.getPlayerRef().getUuid();

        Session session = sessions.remove(playerId);
        if (session == null) return;

        save(playerId, session, true, true);

        for (UUID questId : session.questStore().getQuestIds()) {
            unloadIfUnheld(questId, playerId);
        }
    }

    /**
     * Reads back those of the quests that players online hold. The others wait for whoever holds
     * them to come.
     */
    public void loadHeld(@Nonnull Set<UUID> questIds) {
        Set<UUID> held = new HashSet<>();
        for (Session session : sessions.values()) held.addAll(session.questStore().getQuestIds());
        held.retainAll(questIds);
        progressionStore.loadMissing(held);
    }

    /**
     * Writes out every player currently on the server, for the save pass and for shutdown.
     *
     * @param stopping whether the server is stopping, which ends every stay here
     */
    public void saveAllOnline(boolean stopping) {
        sessions.forEach((playerId, session) -> save(playerId, session, stopping, stopping));
    }

    /**
     * Writes a hosted player out now rather than at the next save pass: their record is the only
     * way back to their teams, which a crash in between would lose.
     */
    public void saveNow(@Nonnull UUID playerId) {
        Session session = sessions.get(playerId);
        if (session != null) save(playerId, session, false, false);
    }

    /** Persists the pending rewards as they stand on the player's world entity after settlement. */
    public void saveNow(@Nonnull UUID playerId, @Nonnull Set<PendingRewards> pendingRewards) {
        Session session = sessions.get(playerId);
        if (session == null) return;

        session.rewards().pending.restore(pendingRewards);
        session.rewards().pending.markDirty();
        save(playerId, session, false, false);
    }

    /**
     * Writes a player record and the quests it names together: written apart, one can name a quest
     * the other never stored.
     *
     * <p>The changes are taken before anything is read: one made during the write is left for the
     * next, and a write that fails gives them back.
     *
     * @param force writes the record even if nothing changed, for the last write of a session.
     * @param leaving whether their stay here ends with this write, letting another server host them
     */
    private void save(@Nonnull UUID playerId, @Nonnull Session session, boolean force, boolean leaving) {
        QuestStoreComponent questStore = session.questStore();
        PendingRewardStore rewards = session.rewards().pending;
        boolean questsChanged = questStore.consumeChanges();
        boolean rewardsChanged = rewards.consumeChanges();

        try {
            write(playerId, session, force || questsChanged || rewardsChanged, leaving);
        } catch (RuntimeException e) {
            if (questsChanged) questStore.markDirty();
            if (rewardsChanged) rewards.markDirty();
            throw e;
        }
    }

    /**
     * @param changed writes the record, which is otherwise written only to let go of a message
     */
    private void write(@Nonnull UUID playerId, @Nonnull Session session, boolean changed, boolean leaving) {
        QuestStoreComponent questStore = session.questStore();

        Set<UUID> questIds = new HashSet<>();

        for (UUID questId : questStore.getQuestIds()) {
            AbstractQuestProgression<?> quest = progressionStore.get(questId);

            // A quest asking not to be kept would leave an id resolving to nothing next session
            if (quest != null && !QuestProgressionStore.isPersisted(quest)) continue;

            questIds.add(questId);
        }

        progressionStore.save(progressionStore.resolveAll(questIds));

        // Let go of only after the write, so one that fails leaves the player owed another pass
        Set<UUID> delivered = Set.copyOf(session.delivered());
        if (!changed && delivered.isEmpty()) return;

        PlayerQuestRecord record = new PlayerQuestRecord(questIds, questStore.getAssignments().snapshot(), session.rewards().pending.snapshot(), questStore.getCompletions(), questStore.getTracking());
        record.setHud(questStore.getHud());
        record.getTeams().putAll(questStore.getTeams());

        if (!storage.savePlayer(playerId, record, delivered, leaving))
            throw new com.martelstudios.openquests.core.persistence.QuestStorageException("The player's hosting lease was lost: " + playerId);
        session.delivered().removeAll(delivered);
    }

    /**
     * Takes in what other servers left the players this server hosts, each message once: a debt is
     * owed, and paid at once where it claims itself; an ending is counted. The next write of the
     * player's record lets go of them.
     */
    public void deliverMessages(@Nonnull List<PlayerMessage> messages) {
        for (PlayerMessage message : messages) {
            Session session = sessions.get(message.getPlayerId());
            if (session == null || !session.seen().add(message.getId())) continue;

            // Into the component held here, so the debt is written with the record even if the player
            // leaves before it is paid; then paid on their thread where it claims itself
            if (message.getOwed() != null) {
                session.rewards().pending.add(message.getOwed());
                players.update(message.getPlayerId(), rewardService::claimAuto);
            }

            PlayerMessage.Ending ending = message.getEnding();
            if (ending != null) session.questStore().recordCompletion(ending.getAssetId(), ending.getOutcome(), ending.startedAt(), ending.completedAt());

            if (message.getTeam() == null) session.delivered().add(message.getId());
            else if (prepareTeamChange(session, message)) players.update(message.getPlayerId(), player -> applyTeamChange(session, message, player));
        }
    }

    /**
     * Let go of only once applied: one that fails is taken in again on the next pass.
     *
     * @return whether it was applied.
     */
    private boolean applyTeamChange(@Nonnull Session session, @Nonnull PlayerMessage message, @Nonnull EntityComponents player) {
        TeamChangeHandler handler = teamChangeHandler;
        try {
            if (handler != null) handler.apply(message.getPlayerId(), player, Objects.requireNonNull(message.getTeam()));
            session.delivered().add(message.getId());
            return true;
        } catch (RuntimeException e) {
            LOGGER.atWarning().withCause(e).log("Could not apply a team change to player %s, retried on the next pass", message.getPlayerId());
            session.seen().remove(message.getId());
            return false;
        }
    }

    private boolean prepareTeamChange(Session session, PlayerMessage message) {
        try {
            prepareTeamChange.accept(message.getPlayerId(), message.getTeam());
            if (currentTeamChange.test(message.getPlayerId(), message.getTeam())) return true;
            session.delivered().add(message.getId());
        } catch (RuntimeException failure) {
            session.seen().remove(message.getId());
            LOGGER.atWarning().withCause(failure).log("Could not recover a team move for player %s", message.getPlayerId());
        }
        return false;
    }

    /** Prepares durable quest effects on the storage worker before scheduling a component-only update. */
    public void prepareTeamChanges(@Nonnull BiConsumer<UUID, TeamChange> prepare, @Nonnull BiPredicate<UUID, TeamChange> current) {
        prepareTeamChange = prepare;
        currentTeamChange = current;
    }

    /**
     * Sets what applies the team changes other servers leave the players hosted here.
     */
    public void handleTeamChanges(@Nonnull TeamChangeHandler handler) {
        this.teamChangeHandler = handler;
    }

    /**
     * Applies the team changes read with the player's record at connection, in the order they were
     * left. One that fails stops the rest, all taken in again on the next pass.
     */
    public void applyTeamChanges(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
        Session session = sessions.get(playerId);
        if (session == null) return;

        List<PlayerMessage> messages = List.copyOf(session.teamChanges());
        session.teamChanges().clear();
        for (int i = 0; i < messages.size(); i++) {
            PlayerMessage message = messages.get(i);
            if (!prepareTeamChange(session, message) && session.delivered().contains(message.getId())) continue;
            if (session.seen().contains(message.getId()) && applyTeamChange(session, message, player)) continue;

            for (PlayerMessage rest : messages.subList(i + 1, messages.size())) session.seen().remove(rest.getId());
            return;
        }
    }

    /**
     * Applies one team change to a player, on their thread.
     */
    @FunctionalInterface
    public interface TeamChangeHandler {
        /**
         * Applies the change to the player, whose components are handed in.
         */
        void apply(@Nonnull UUID playerId, @Nonnull EntityComponents player, @Nonnull TeamChange change);
    }

    /**
     * @return the players this server hosts, whose messages it takes in.
     */
    @Nonnull
    public Set<UUID> getHostedPlayers() {
        return Set.copyOf(sessions.keySet());
    }

    /**
     * Reads and takes in the messages other servers left the players hosted here.
     */
    public void takeInMessages() {
        Set<UUID> hosted = getHostedPlayers();
        if (!hosted.isEmpty()) deliverMessages(storage.loadMessages(hosted));
    }

    /**
     * @return the quests of a player this server hosts, held by reference and safe to read from any
     * thread, or {@code null} for one it does not.
     */
    @Nullable
    public QuestStoreComponent getQuestStore(@Nonnull UUID playerId) {
        Session session = sessions.get(playerId);
        return session == null ? null : session.questStore();
    }

    /**
     * @return how quests from that asset ended for the player so far. An offline player is read
     * from the storage, which blocks: meant for the rare question asked about someone away.
     */
    @Nonnull
    public QuestCompletions getCompletions(@Nonnull UUID playerId, @Nonnull String assetId) {
        Session session = sessions.get(playerId);
        if (session != null) return session.questStore().getCompletions(assetId);

        return storage.loadPlayer(playerId).getCompletions().getOrDefault(assetId, QuestCompletions.NONE);
    }

    /**
     * @return where the player stands with that asset, running quests included. An offline player
     * is read from the storage, quests and all, which blocks: meant for the rare question asked
     * about someone away.
     */
    @Nonnull
    public QuestTally getTally(@Nonnull UUID playerId, @Nonnull String assetId) {
        Session session = sessions.get(playerId);
        if (session != null) {
            return QuestTally.of(session.questStore().getCompletions(assetId), playerId, progressionStore.getLiveForAsset(assetId));
        }

        PlayerQuestRecord record = storage.loadPlayer(playerId);
        List<AbstractQuestProgression<?>> quests = new ArrayList<>();
        for (AbstractQuestProgression<?> quest : storage.loadProgressions(record.getQuestIds())) {
            if (assetId.equals(quest.getAssetId())) quests.add(quest);
        }
        return QuestTally.of(record.getCompletions().getOrDefault(assetId, QuestCompletions.NONE), playerId, quests);
    }

    /**
     * Counts the outcome for everyone holding the quest as it ends, those who gave it up as having
     * abandoned it. Counted here rather than as they leave, so a player who comes back and sees
     * it through counts once, the way it ended for them. Counted by the server that
     * ended it alone, so that every server learning of the end does not count it again.
     */
    private void handleQuestCompletedEvent(@Nonnull QuestCompletedEvent questCompletedEvent) {
        if (!questCompletedEvent.isEndedHere()) return;

        AbstractQuestProgression<?> quest = questCompletedEvent.getQuest();

        String assetId = quest.getAssetId();
        if (assetId == null) return;

        for (UUID playerId : questCompletedEvent.recipients(() -> completionPlayers.apply(quest))) {
            recordCompletion(playerId, assetId, questCompletedEvent.getState(), questCompletedEvent.getVersion(), quest);
        }

        for (UUID playerId : quest.getAbandonedPlayers()) {
            recordCompletion(playerId, assetId, QuestState.ABANDONED, questCompletedEvent.getVersion(), quest);
        }
    }

    /**
     * Into the session of a player this server hosts, written with the rest of their record; left
     * as a message for one it does not.
     */
    private void recordCompletion(@Nonnull UUID playerId, @Nonnull String assetId, @Nonnull QuestState outcome, int completionVersion, @Nonnull AbstractQuestProgression<?> quest) {
        Session session = sessions.get(playerId);
        if (session != null) {
            session.questStore().recordCompletion(assetId, outcome, quest.getStartedAt(), quest.getCompletedAt());
            return;
        }

        storage.postMessage(PlayerMessage.ended(playerId, quest.getId(), completionVersion, assetId, outcome, quest.getStartedAt(), quest.getCompletedAt()));
    }

    /**
     * Keeps a quest someone else is still playing, and lets the rest go.
     */
    private void unloadIfUnheld(@Nonnull UUID questId, @Nonnull UUID leavingPlayerId) {
        AbstractQuestProgression<?> quest = progressionStore.get(questId);
        if (quest == null) return;

        if (isAnyOnline(quest.getPlayers(), leavingPlayerId)) return;
        if (isAnyOnline(quest.getAbandonedPlayers(), leavingPlayerId)) return;

        progressionStore.unload(questId);
    }

    /**
     * @param leavingPlayerId discounted, being still listed among the online while their own
     * departure is announced.
     */
    private boolean isAnyOnline(@Nonnull Set<UUID> playerIds, @Nonnull UUID leavingPlayerId) {
        for (UUID playerId : playerIds) {
            if (!playerId.equals(leavingPlayerId) && players.isOnline(playerId)) return true;
        }

        return false;
    }

    /**
     * What one player's session holds, as the components themselves rather than a way back to them,
     * and the messages taken into them that the next write lets go of.
     *
     * @param seen the messages taken in or being applied, so a pass reading them again skips them
     * @param teamChanges the team changes read at connection, for the team service to apply once the
     * player is far enough along to be handed quests
     */
    private record Session(@Nonnull QuestStoreComponent questStore, @Nonnull PendingRewardStoreComponent rewards, @Nonnull Set<UUID> delivered, @Nonnull Set<UUID> seen, @Nonnull List<PlayerMessage> teamChanges) {}
}
