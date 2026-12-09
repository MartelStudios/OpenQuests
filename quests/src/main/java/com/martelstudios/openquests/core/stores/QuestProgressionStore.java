package com.martelstudios.openquests.core.stores;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.events.QuestLoadedEvent;
import com.martelstudios.openquests.core.events.QuestUnloadedEvent;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestEnvironment;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.services.QuestTypeRegistry;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The quests in memory, and nothing about where they are kept: a {@link QuestStorage} answers for
 * that, and this holds what has been read back, indexes it by type, and keeps what ended apart
 * from what is still running.
 */
public class QuestProgressionStore {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    private final Map<UUID, AbstractQuestProgression<?>> quests = new ConcurrentHashMap<>();

    /**
     * Quests that ended, held apart from the live ones rather than told apart by their state:
     * everything walking the store wants what can still move. Reachable by id all the same, so a
     * finished chain still opens and a prerequisite still answers.
     */
    @Nonnull
    private final Map<UUID, AbstractQuestProgression<?>> archived = new ConcurrentHashMap<>();

    @Nonnull
    private final Map<Class<?>, Set<UUID>> idsByType = new ConcurrentHashMap<>();

    /**
     * The live quests built from each asset, so a player's standing with one is read off a few
     * quests rather than the whole store.
     */
    @Nonnull
    private final Map<String, Set<UUID>> liveIdsByAsset = new ConcurrentHashMap<>();

    /**
     * The asset ids of the quests whose asset or type is gone or changed type, kept out: everything
     * holding a quest reads its asset, and would throw on these. Remembered so they are read and
     * reported once, and left as stored, so they come back with their asset.
     */
    @Nonnull
    private final Map<UUID, String> setAside = new ConcurrentHashMap<>();

    /**
     * Shared quests unloaded with changes the storage thread has yet to write: read back before
     * then, the stored copy would miss them, so this instance comes back instead.
     */
    @Nonnull
    private final Map<UUID, AbstractQuestProgression<?>> leaving = new ConcurrentHashMap<>();

    @Nonnull
    private final QuestStorage storage;

    @Nonnull
    private final QuestEnvironment environment;

    /**
     * @param environment what the quests this store holds act through, attached to each as it enters
     */
    public QuestProgressionStore(@Nonnull QuestStorage storage, @Nonnull QuestEnvironment environment) {
        this.storage = storage;
        this.environment = environment;
    }

    @Nonnull
    public QuestStorage getStorage() {
        return storage;
    }

    /**
     * A quest read back having already ended goes straight to the archive, so the split survives a
     * restart without being written down anywhere. One whose asset no longer fits is set aside.
     */
    public void add(@Nonnull AbstractQuestProgression<?> read) {
        if (quests.containsKey(read.getId()) || archived.containsKey(read.getId())) return;
        AbstractQuestProgression<?> unwritten = leaving.remove(read.getId());
        AbstractQuestProgression<?> quest = unwritten != null ? unwritten : read;

        String mismatch = QuestTypeRegistry.findAssetMismatch(quest);
        if (mismatch != null) {
            setAside(quest, mismatch);
            return;
        }

        quest.attach(environment);

        if (quest.isOver()) {
            archived.put(quest.getId(), quest);
        } else {
            quests.put(quest.getId(), quest);
            idsByType.computeIfAbsent(quest.getClass(), k -> ConcurrentHashMap.newKeySet()).add(quest.getId());
            if (quest.getAssetId() != null) {
                liveIdsByAsset.compute(quest.getAssetId(), (assetId, ids) -> {
                    Set<UUID> assetIds = ids != null ? ids : ConcurrentHashMap.newKeySet();
                    assetIds.add(quest.getId());
                    return assetIds;
                });
            }
        }

        environment.events().dispatchFor(QuestLoadedEvent.class, quest.getId()).dispatch(new QuestLoadedEvent(quest));
    }

    private void setAside(@Nonnull AbstractQuestProgression<?> quest, @Nonnull String mismatch) {
        String assetId = Objects.requireNonNullElse(quest.getAssetId(), "");
        if (setAside.put(quest.getId(), assetId) == null) LOGGER.atWarning().log("Quest %s set aside, its asset no longer fits: %s", quest.getId(), mismatch);
    }

    /**
     * Sets aside the quests in memory whose asset was removed or changed type since, written out
     * first. One that fails to be written stays in memory, on the asset it was last seen with.
     */
    public void setAsideLost() {
        for (AbstractQuestProgression<?> quest : getLoaded()) {
            String mismatch = QuestTypeRegistry.findAssetMismatch(quest);
            if (mismatch == null) continue;

            try {
                unload(quest.getId());
                // One asking not to be kept was never written: nothing would come back
                if (isPersisted(quest)) setAside(quest, mismatch);
            } catch (RuntimeException e) {
                LOGGER.atWarning().withCause(e).log("Failed to set aside quest %s, whose asset no longer fits: %s", quest.getId(), mismatch);
            }
        }
    }

    /**
     * Lets the quests set aside whose asset is back be read again.
     *
     * @return their ids.
     */
    @Nonnull
    public Set<UUID> releaseSetAside() {
        Set<UUID> released = new HashSet<>();
        setAside.forEach((questId, assetId) -> {
            if (OpenQuestAsset.getAsset(assetId) != null && setAside.remove(questId, assetId)) released.add(questId);
        });
        return released;
    }

    /**
     * Drops a quest from memory, leaving it where it is stored: the next lookup by id reads it
     * back. What it changed is written out first, a shared one by the storage thread, since nothing
     * else will now hold it.
     *
     * @return {@code null} for a quest the store was not holding.
     */
    public AbstractQuestProgression<?> unload(@Nonnull UUID id) {
        AbstractQuestProgression<?> quest = quests.containsKey(id) ? quests.get(id) : archived.get(id);
        if (quest == null) return null;

        save(quest);
        if (quest.isShared() && quest.hasChanges()) {
            leaving.put(id, quest);
            // Queued behind the write save() just handed the storage thread
            environment.services().getQuestSyncService().execute("letting go of quest " + id, () -> leaving.remove(id, quest));
        }

        if (remove(id) == null) archived.remove(id);

        environment.events().dispatchFor(QuestUnloadedEvent.class, id).dispatch(new QuestUnloadedEvent(quest));

        return quest;
    }

    /**
     * Moves a quest that ended out of the way of everything that walks the live ones, keeping it
     * answerable by id. What it is stored as does not change: only which map holds it, and the
     * quest itself already says it is over.
     *
     * @return {@code false} for a quest the live half was not holding.
     */
    public boolean archive(@Nonnull AbstractQuestProgression<?> quest) {
        if (remove(quest.getId()) == null) return false;

        archived.put(quest.getId(), quest);
        return true;
    }

    public AbstractQuestProgression<?> remove(@Nonnull UUID id) {
        if (!quests.containsKey(id)) return null;

        AbstractQuestProgression<?> quest = quests.remove(id);

        Set<UUID> ids = idsByType.get(quest.getClass());
        if (ids != null) ids.remove(id);

        if (quest.getAssetId() != null) {
            liveIdsByAsset.computeIfPresent(quest.getAssetId(), (assetId, assetIds) -> {
                assetIds.remove(id);
                return assetIds.isEmpty() ? null : assetIds;
            });
        }

        return quest;
    }

    /**
     * Removes a quest from memory and does away with what was written of it.
     */
    public AbstractQuestProgression<?> removeAndDelete(@Nonnull UUID id) {
        AbstractQuestProgression<?> quest = remove(id);
        if (quest == null) quest = archived.remove(id);
        if (quest == null) return null;

        storage.deleteProgression(quest);
        return quest;
    }

    /**
     * @return the quest under that id, running or ended alike, or {@code null} for one that is not
     * in memory. Looking at a quest never reads it back in: {@link #load} is the only way in, so
     * that a store nobody is filling can only shrink.
     */
    @Nullable
    public AbstractQuestProgression<?> get(@Nonnull UUID id) {
        AbstractQuestProgression<?> quest = quests.get(id);

        return quest != null ? quest : archived.get(id);
    }

    /**
     * @return the quest under that id only if it is still running, so a caller meaning to progress
     * something never lands on one that is over.
     */
    @Nullable
    public AbstractQuestProgression<?> getLive(@Nonnull UUID id) {
        return quests.get(id);
    }

    /**
     * @return every quest still running. What ended is left out: a caller walking the store is
     * looking for something to do, and the archive is only ever read by name.
     */
    @Nonnull
    public Collection<AbstractQuestProgression<?>> getAll() {
        return quests.values();
    }

    /**
     * @return every quest in memory, running or ended alike, as it stands now.
     */
    @Nonnull
    public List<AbstractQuestProgression<?>> getLoaded() {
        List<AbstractQuestProgression<?>> loaded = new ArrayList<>(quests.size() + archived.size());
        loaded.addAll(quests.values());
        loaded.addAll(archived.values());
        return loaded;
    }

    /**
     * @return those of the given quests that are in memory, running or ended alike. Never reads
     * anything back: a caller resolving an index wants what is there, not what could be.
     */
    @Nonnull
    public List<AbstractQuestProgression<?>> resolveAll(@Nonnull Collection<UUID> questIds) {
        List<AbstractQuestProgression<?>> resolved = new ArrayList<>(questIds.size());

        for (UUID questId : questIds) {
            AbstractQuestProgression<?> quest = get(questId);
            if (quest != null) resolved.add(quest);
        }
        return resolved;
    }

    /**
     * @return the live quests built from that asset, as they stand now.
     */
    @Nonnull
    public List<AbstractQuestProgression<?>> getLiveForAsset(@Nonnull String assetId) {
        Set<UUID> ids = liveIdsByAsset.get(assetId);
        if (ids == null) return List.of();

        List<AbstractQuestProgression<?>> live = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            AbstractQuestProgression<?> quest = quests.get(id);
            if (quest != null) live.add(quest);
        }
        return live;
    }

    /**
     * @return the ids of every registered quest of the given concrete type, or an
     * empty set if none. Never {@code null}.
     */
    @Nonnull
    public Set<UUID> getForType(@Nonnull Class<?> questClass) {
        Set<UUID> ids = idsByType.get(questClass);
        return ids != null ? ids : Collections.emptySet();
    }

    /**
     * Writes one quest out, for a caller letting go of it. Everything else goes through
     * {@link #saveAll} or {@link #save(Collection)}: a backend charges per call, not per quest.
     */
    public void save(@Nonnull AbstractQuestProgression<?> quest) {
        save(List.of(quest));
    }

    /**
     * Writes out those of the given quests that changed and are meant to be kept, as one batch. A
     * quest other servers write too is handed to the storage thread, its changes made there on the
     * latest version; nobody waits for it.
     *
     * <p>A batch that fails is marked dirty again, so a database down for a minute does not take
     * an hour of play with it.
     */
    public void save(@Nonnull Collection<AbstractQuestProgression<?>> candidates) {
        List<AbstractQuestProgression<?>> dirty = new ArrayList<>();

        for (AbstractQuestProgression<?> quest : candidates) {
            if (!isPersisted(quest)) continue;

            if (quest.isShared()) {
                if (quest.hasChanges()) environment.writeSoon(quest);
                continue;
            }

            if (!quest.consumeChanges()) continue;

            dirty.add(quest);
        }

        if (dirty.isEmpty()) return;

        Set<UUID> moved;
        try {
            moved = storage.writeProgressions(dirty);
        } catch (RuntimeException e) {
            for (AbstractQuestProgression<?> quest : dirty) {
                quest.markDirty();
            }

            throw e;
        }

        for (AbstractQuestProgression<?> quest : dirty) {
            if (moved.contains(quest.getId())) writeOver(quest);
        }
    }

    /**
     * Writes a quest only this server writes over a version that moved under it, written meanwhile
     * by another thread here or, against the rule, by another server: the copy here has the last
     * word on it.
     */
    private void writeOver(@Nonnull AbstractQuestProgression<?> quest) {
        LOGGER.atFine().log("Quest %s was written meanwhile: writing this copy over it", quest.getId());

        QuestOperation<?> whole = quest.getReplica().overwrite();
        try {
            AbstractQuestProgression<?> written = storage.commitProgression(quest.getId(), stored -> stored.getReplica().replay(whole));

            if (written == null) {
                LOGGER.atWarning().log("Quest %s is no longer stored, done away with elsewhere: left unwritten", quest.getId());
            } else {
                quest.getReplica().markStored(written.getReplica().getStored());
            }
        } catch (RuntimeException e) {
            quest.markDirty();
            LOGGER.atWarning().withCause(e).log("Failed to write quest %s, trying again next pass", quest.getId());
        }
    }

    /**
     * Writes out every quest that changed since the last pass.
     */
    public void saveAll() {
        List<AbstractQuestProgression<?>> candidates = new ArrayList<>(quests.size() + archived.size());
        candidates.addAll(quests.values());

        // The archive too: a quest is marked dirty by the very change that ended it
        candidates.addAll(archived.values());

        save(candidates);
    }

    /**
     * Pulls every stored quest into memory, rebuilding the type index.
     */
    public void loadAll() {
        for (AbstractQuestProgression<?> quest : storage.loadAllProgressions()) {
            add(quest);
        }
    }

    /**
     * Reads back, in one go, those of the quests not in memory yet, so that a world or a group
     * coming up costs one read rather than one per quest.
     */
    public void loadMissing(@Nonnull Collection<UUID> ids) {
        List<UUID> missing = new ArrayList<>();
        for (UUID id : ids) {
            if (get(id) == null && !setAside.containsKey(id)) missing.add(id);
        }
        if (missing.isEmpty()) return;

        for (AbstractQuestProgression<?> quest : storage.loadProgressions(missing)) {
            add(quest);
        }
    }

    /**
     * Reads back everything one player takes part in, in one go: a quest at a time would make
     * connecting cost a round trip per quest.
     *
     * @return the quests now in memory for that player, those they were already holding included.
     */
    @Nonnull
    public List<AbstractQuestProgression<?>> loadForPlayer(@Nonnull UUID playerId) {
        List<AbstractQuestProgression<?>> loaded = storage.loadPlayerProgressions(playerId);

        for (AbstractQuestProgression<?> quest : loaded) {
            add(quest);
        }

        // add() keeps whichever instance was already there; the one just read is a copy, possibly
        // older than a leave whose write is still queued, so the live instance decides. Read under
        // its lock: a restack briefly holds the written copy's players before replaying the rest
        List<AbstractQuestProgression<?>> held = new ArrayList<>(loaded.size());
        for (AbstractQuestProgression<?> quest : loaded) {
            AbstractQuestProgression<?> current = get(quest.getId());
            if (current == null) continue;
            synchronized (current) {
                if (current.getPlayers().contains(playerId) || current.getAbandonedPlayers().contains(playerId)) held.add(current);
            }
        }
        return held;
    }

    /**
     * Reads a quest back in, or hands over the one already there. The one lookup allowed to cost
     * a read and to announce what it found.
     *
     * @return {@code null} for an id nothing answers to.
     */
    @Nullable
    public AbstractQuestProgression<?> load(@Nonnull UUID id) {
        AbstractQuestProgression<?> quest = quests.get(id);
        if (quest == null) quest = archived.get(id);
        if (quest != null) return quest;

        if (setAside.containsKey(id)) return null;

        AbstractQuestProgression<?> read = storage.loadProgression(id);
        if (read == null) return null;

        add(read);

        // Whichever half add() put it in: one that ended came back to the archive
        return get(id);
    }

    /**
     * @return whether that quest was set aside, its asset or type gone or changed type. An
     * index naming it should keep it, so that it comes back with its asset.
     */
    public boolean isSetAside(@Nonnull UUID id) {
        return setAside.containsKey(id);
    }

    /**
     * @return {@code true} if this quest is meant to survive a restart at all.
     */
    public static boolean isPersisted(@Nonnull AbstractQuestProgression<?> quest) {
        OpenQuestAsset asset = quest.getAsset();
        return asset == null || asset.isPersistProgression();
    }
}
