package com.martelstudios.openquests.extension.quests.composite;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.events.QuestStateChangedEvent;
import com.martelstudios.openquests.core.models.AbstractCompositeQuestProgression;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestStateVersion;
import com.martelstudios.openquests.core.visitors.SetStateVisitor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Composite quest whose objective is that other quests complete successfully, combined with
 * {@code AND} or {@code OR}. The tree itself (which quests are its steps, and each step knowing
 * it) is the core's; this type adds how the group ends, derived from its children by a visitor.
 */
public class CompositeQuestProgression extends AbstractCompositeQuestProgression<CompositeQuestProgression> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static final BuilderCodec<CompositeQuestProgression> CODEC = BuilderCodec.builder(CompositeQuestProgression.class, CompositeQuestProgression::new, AbstractCompositeQuestProgression.BASE_CODEC)
                                                                                    .append(new KeyedCodec<>("ChildOutcomes", new MapCodec<>(new EnumCodec<>(QuestState.class), HashMap<String, QuestState>::new)), CompositeQuestProgression::decodeOutcomes, CompositeQuestProgression::encodeOutcomes)
                                                                                    .documentation("Last recorded status by child quest instance UUID, initially empty.")
                                                                                    .add()
                                                                                    .append(new KeyedCodec<>("ChildTransitions", new MapCodec<>(Codec.INTEGER, HashMap<String, Integer>::new)), CompositeQuestProgression::decodeVersions, CompositeQuestProgression::encodeVersions)
                                                                                    .documentation("Last processed transition number by child quest instance UUID, initially empty.")
                                                                                    .add()
                                                                                    .documentation("Stores the observed outcomes and revisions of a composite quest's children.")
                                                                                    .build();

    /**
     * What became of each child, recorded as it changes state. Kept here rather than read back
     * from the children, since a child that completed is by default unregistered along with the
     * group.
     *
     * <p>One entry per child rather than one set per outcome: a child ends one way, and a shape
     * that cannot say otherwise saves everyone reading it from wondering what two sets holding the
     * same id would have meant.
     */
    private Map<UUID, QuestState> childOutcomes = new ConcurrentHashMap<>();

    /**
     * The state version of each child when last heard of, so that news of a child, which may come
     * late or twice, is only ever taken over older news.
     */
    private Map<UUID, Integer> childVersions = new ConcurrentHashMap<>();

    private final transient List<EventRegistration<UUID, QuestStateChangedEvent>> childListeners = new ArrayList<>();

    /**
     * Every change of a step counts, not only its ends: a step kept alive by {@code StopOnComplete:
     * false} running again takes its outcome back, and the group's own rule is weighed anew.
     */
    private void handleStepStateChanged(QuestStateChangedEvent questStateChangedEvent) {
        update(new CompositeQuestVisitor(questStateChangedEvent.getQuest().getId(), questStateChangedEvent.getStateVersion()));
    }

    /**
     * Creates and registers one child quest per referenced asset. One removed while the
     * server runs is skipped: {@link CompositeQuestAsset#isComplete} keeps most from getting here.
     *
     * <p>Each child is adopted before it is registered, so everything that hears of it already
     * knows whose step it is.
     */
    @Override
    public void onRegistered(@Nonnull Instant startedAt) {
        super.onRegistered(startedAt);

        for (String assetId : getAsset().getAssetIds()) {
            OpenQuestAsset childAsset = OpenQuestAsset.getAsset(assetId);
            if (childAsset == null) {
                LOGGER.atWarning().log("Quest %s starts without its step '%s', no quest asset being named so", getId(), assetId);
                continue;
            }

            AbstractQuestProgression<?> child = childAsset.builder().persistHistory(getAsset().isPersistChildrenHistory() ? null : false).build();
            adopt(child);

            environment().services().getQuestProgressionService().registerQuest(child);
        }

        listenToChildren();
    }

    /**
     * Children have no meaning without their parent, so they end along with it. One still running
     * is called off rather than dropped: this is where the losing branches of an OR are settled,
     * and where a chain the player gave up gives up every step under it.
     *
     * <p>Called off means heard to end, which is the whole reason to do it here: each child writes
     * its record, pays what that outcome pays, and releases whoever was waiting on it. A child that
     * is itself a chain does the same to its own, so an abandoned tree settles all the way down.
     *
     * <p>The listeners go first: the group has already settled on an outcome, and hearing its own
     * children end while taking them off the board could only talk it out of one it already reached.
     */
    @Override
    public void onArchived() {
        super.onArchived();
        settleChildren();
    }

    @Override
    public void onUnregistered() {
        super.onUnregistered();
        settleChildren();
    }

    /**
     * Abandon remaining children in progress, and write down that it did. A child that already
     * ended but kept running, by {@code StopOnComplete: false}, is stopped on the outcome it has:
     * left live, it would go on changing under a group that no longer hears it.
     *
     * <p>The group records these itself rather than hearing them: its listeners are gone by the
     * line above, and {@link CompositeQuestVisitor} would refuse the news anyway, since a group
     * that has already settled stops counting. So nothing else is left to remember what became of
     * a step called off here, a step that is, by default, unregistered on the spot.
     */
    private void settleChildren() {
        releaseChildListeners();

        for (UUID questId : getChildIds()) {
            AbstractQuestProgression<?> child = environment().services().getQuestProgressionService().loadQuest(questId);
            if (child == null) continue;

            if (child.isCompleted()) {
                if (environment().services().getQuestProgressionService().getLiveQuest(questId) != null) environment().services().getQuestProgressionService().archiveQuest(child);
                continue;
            }

            environment().services().getQuestProgressionService().progress(new SetStateVisitor(QuestState.ABANDONED), List.of(questId));

            hear(List.of(new Heard(questId, child.getStateVersion())));
        }
    }

    /**
     * @return what became of a child that already ended, or {@code null} while it is still running
     * and for one this group never heard about. A child leaves the store once it completes, so the
     * group is the only thing left that knows which way it went.
     */
    @Nullable
    public QuestState outcomeOf(@Nonnull UUID childId) {
        return childOutcomes.get(childId);
    }

    /**
     * Writes down how a child stands, unless what is written already is news as late. A child that
     * is running again (which one kept alive by {@code StopOnComplete:false} can be) has its outcome
     * struck out rather than left standing: the group would otherwise keep counting an end the
     * child has moved past.
     *
     * @return {@code true} when this changed anything, so the group is only marked dirty on news.
     */
    private boolean recordOutcome(@Nonnull UUID childId, @Nonnull QuestStateVersion news) {
        // A child that never changed state is running, which is what no entry says already
        if (!news.isNewerThan(childVersions.getOrDefault(childId, 0))) return false;

        childVersions.put(childId, news.version());
        if (news.state() == QuestState.IN_PROGRESS) childOutcomes.remove(childId); else childOutcomes.put(childId, news.state());
        return true;
    }

    /**
     * Writes down where each step in memory stands, for a group read back: a step may have moved
     * on after its group was last written.
     */
    public void reconcileOutcomes() {
        List<Heard> heard = new ArrayList<>();
        for (AbstractQuestProgression<?> step : getChildren()) {
            heard.add(new Heard(step.getId(), step.getStateVersion()));
        }
        hear(heard);
    }

    /**
     * Writes down news of children as one change of the group.
     */
    private void hear(@Nonnull List<Heard> heard) {
        apply(new Hear(heard));
    }

    /**
     * News of children, written down without weighing the group: what it makes of them is {@link
     * Weigh}'s to say.
     */
    public record Hear(@Nonnull List<Heard> news) implements QuestOperation<CompositeQuestProgression> {
        @Override
        public boolean applyTo(@Nonnull CompositeQuestProgression quest) {
            boolean changed = false;
            for (Heard heard : news) changed |= quest.recordOutcome(heard.childId(), heard.stateVersion());
            return changed;
        }
    }

    /**
     * Settles the group from how its children went. Weighed whole every time: a group kept alive
     * by {@code StopOnComplete:false} whose rule no longer holds, a step having gone back to
     * running, goes back to running too.
     */
    public record Weigh() implements QuestOperation<CompositeQuestProgression> {
        @Override
        public boolean applyTo(@Nonnull CompositeQuestProgression quest) {
            if (quest.isOver()) return false;

            int children = quest.getChildIds().length;
            int successful = quest.countOutcomes(QuestState.SUCCESSFUL);
            int failed = quest.countOutcomes(QuestState.FAILED);
            int abandoned = quest.countOutcomes(QuestState.ABANDONED);

            QuestState target = switch (quest.getAsset().getOperator()) {
                case AND -> abandoned > 0 ? QuestState.ABANDONED
                          : failed > 0 ? QuestState.FAILED
                          : successful >= children ? QuestState.SUCCESSFUL
                          : QuestState.IN_PROGRESS;
                // A composite quest to be ABANDONED has to have all its subquest abandoned.
                case OR -> successful > 0 ? QuestState.SUCCESSFUL
                         : failed + abandoned >= children ? (failed == 0 ? QuestState.ABANDONED : QuestState.FAILED)
                         : QuestState.IN_PROGRESS;
            };

            return new SetState(target).applyTo(quest);
        }
    }

    /**
     * @return how many children ended that way, which is what the group's own rule is written in.
     */
    public int countOutcomes(@Nonnull QuestState state) {
        int count = 0;
        for (QuestState outcome : childOutcomes.values()) {
            if (outcome == state) count++;
        }
        return count;
    }

    /**
     * Ids are written out as text: the map codec keys on strings, and an id that is readable in a
     * saved file is worth more here than the handful of bytes packing it would save.
     */
    @Nonnull
    private Map<String, QuestState> encodeOutcomes() {
        Map<String, QuestState> encoded = new HashMap<>(childOutcomes.size());
        childOutcomes.forEach((childId, state) -> encoded.put(childId.toString(), state));

        return encoded;
    }

    /**
     * An id that no longer reads as one is dropped rather than thrown over: it names a child that
     * cannot be looked up either way, and refusing the whole group would cost the rest of them.
     */
    private void decodeOutcomes(@Nonnull Map<String, QuestState> encoded) {
        encoded.forEach((childId, state) -> {
            try {
                childOutcomes.put(UUID.fromString(childId), state);
            } catch (IllegalArgumentException e) {
                LOGGER.atWarning().log("Dropping the outcome of '%s' on quest %s: not a quest id.", childId, getId());
            }
        });
    }

    @Nonnull
    private Map<String, Integer> encodeVersions() {
        Map<String, Integer> encoded = new HashMap<>(childVersions.size());
        childVersions.forEach((childId, count) -> encoded.put(childId.toString(), count));

        return encoded;
    }

    private void decodeVersions(@Nonnull Map<String, Integer> encoded) {
        encoded.forEach((childId, count) -> {
            try {
                childVersions.put(UUID.fromString(childId), count);
            } catch (IllegalArgumentException e) {
                LOGGER.atWarning().log("Dropping what was heard of '%s' on quest %s: not a quest id.", childId, getId());
            }
        });
    }

    /**
     * What was heard of one child: how it stood, at which state version.
     */
    public record Heard(@Nonnull UUID childId, @Nonnull QuestStateVersion stateVersion) {}

    protected CompositeQuestProgression() {}

    @Override
    public OpenQuestsCompositeAsset getAsset() {
        return (OpenQuestsCompositeAsset) super.getAsset();
    }

    /**
     * Starts hearing the children out. Driven from the store rather than from the codec, which is
     * read by anything looking at a player's data: a decode that never reaches the store used to
     * leave a second group answering for the same id, and every child ended twice over.
     *
     * <p>Releases first, so a group told twice is listening once.
     */
    public void listenToChildren() {
        releaseChildListeners();

        for (UUID questId : getChildIds()) {
            var registration = environment().events()
                                           .register(QuestStateChangedEvent.class, questId, this::handleStepStateChanged);
            if (registration != null) childListeners.add(registration);
        }
    }

    /**
     * Stops hearing them, for a group leaving memory with its players. It is put back together by
     * the same event that reads it in.
     */
    public void stopListeningToChildren() {
        releaseChildListeners();
    }

    private void releaseChildListeners() {
        childListeners.forEach(EventRegistration::unregister);
        childListeners.clear();
    }
}
