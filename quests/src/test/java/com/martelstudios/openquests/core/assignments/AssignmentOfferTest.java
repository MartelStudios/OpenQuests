package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.AssignmentOffer.Handout;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentOfferTest {

    private static final String WEEK_ONE = "period:2026-10-10T18:00:00Z";
    private static final String WEEK_TWO = "period:2026-10-17T18:00:00Z";

    private final List<List<UUID>> failed = new ArrayList<>();
    private final AssignmentOffer offer = new AssignmentOffer(failed::add, Clock.systemUTC());
    private final StepAsset asset = new StepAsset("Chores");

    @Test
    void anOccasionIsHandedOutOnceAndRecorded() {
        OpenQuestAssignment assignment = assignment(new OpenQuestsAssignmentPolicy());
        FakeHolder holder = new FakeHolder();

        assertEquals(AssignmentResult.HANDED_OUT, offer.offer(Handout.of(assignment, holder, "connect"), asset));
        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offer(Handout.of(assignment, holder, "connect"), asset));

        assertEquals(1, holder.quests.size());
        assertEquals(1, holder.records.get("Daily/Chores").getCount());
        assertEquals("connect", holder.quests.getFirst().getOrigin().getOccasion());
    }

    @Test
    void aWorldEnteredBeforeIsKnownByItsQuestsWhenTheRecordMovedOn() {
        OpenQuestAssignment assignment = assignment(new OpenQuestsAssignmentPolicy());
        FakeHolder holder = new FakeHolder();

        offer.offer(Handout.of(assignment, holder, "enter@world:lair"), asset);
        offer.offer(Handout.of(assignment, holder, "enter@world:arena"), asset);
        offer.offer(Handout.of(assignment, holder, "enter@world:lair"), asset);

        assertEquals(2, holder.quests.size());
    }

    @Test
    void afterEndWaitsForTheLineToEnd() {
        OpenQuestAssignment assignment = assignment(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.WAIT, 0));
        FakeHolder holder = new FakeHolder();

        offer.offer(Handout.of(assignment, holder, "connect"), asset);
        offer.offer(Handout.of(assignment, holder, "connect"), asset);
        assertEquals(1, holder.quests.size());

        holder.running.clear();
        offer.offer(Handout.of(assignment, holder, "connect"), asset);
        assertEquals(2, holder.quests.size());
    }

    @Test
    void aReplacementFailsWhatIsStillRunningOnceTheNewQuestIsOut() {
        OpenQuestAssignment assignment = scheduled(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.REPLACE, 0));
        FakeHolder holder = new FakeHolder();

        offer.offer(Handout.of(assignment, holder, WEEK_ONE), asset);
        UUID first = holder.quests.getFirst().getId();

        assertEquals(AssignmentResult.HANDED_OUT, offer.offer(Handout.of(assignment, holder, WEEK_TWO), asset));

        assertEquals(List.of(List.of(first)), failed);
    }

    @Test
    void aRefusedReplacementLeavesTheLineBe() {
        OpenQuestAssignment assignment = scheduled(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.REPLACE, 0));
        FakeHolder holder = new FakeHolder();

        offer.offer(Handout.of(assignment, holder, WEEK_ONE), asset);
        holder.refusing = true;

        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offer(Handout.of(assignment, holder, WEEK_TWO), asset));
        assertTrue(failed.isEmpty());
    }

    @Test
    void aClaimAnotherServerWonIsDecidedOnceMoreOnWhatItWrote() {
        OpenQuestAssignment assignment = assignment(new OpenQuestsAssignmentPolicy());
        FakeHolder holder = new FakeHolder();
        holder.shared = true;
        holder.rival = AssignmentRecord.next(null, "connect", Instant.now());

        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offer(Handout.of(assignment, holder, "connect"), asset));

        assertEquals(1, holder.handOuts);
        assertTrue(holder.quests.isEmpty());
    }

    @Test
    void aPlayerRefusedIsNotAskedTwice() {
        OpenQuestAssignment assignment = assignment(new OpenQuestsAssignmentPolicy());
        FakeHolder holder = new FakeHolder();
        holder.refusing = true;

        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offer(Handout.of(assignment, holder, "connect"), asset));
        assertEquals(1, holder.handOuts);
    }

    private static OpenQuestAssignment assignment(OpenQuestsAssignmentPolicy policy) {
        OpenQuestAssignment assignment = new OpenQuestAssignment();
        assignment.id = "Daily";
        assignment.source = new OpenQuestsConnectSource();
        assignment.policy = policy;
        return assignment;
    }

    private static OpenQuestAssignment scheduled(OpenQuestsAssignmentPolicy policy) {
        OpenQuestAssignment assignment = assignment(policy);
        assignment.source = new OpenQuestsScheduleSource("2026-01-05T00:00Z", "P7D");
        return assignment;
    }

    static final class StepAsset extends OpenQuestAsset {
        StepAsset(String id) {
            this.id = id;
        }

        @Override
        public AbstractQuestProgression.Builder<?, ?> builder() {
            return AbstractQuestProgression.Builder.of(new TestQuestProgression(), getId());
        }
    }

    /**
     * A holder that takes whatever it is handed unless told to refuse, every quest running until
     * the test says otherwise. A shared one may find a rival server wrote its record first.
     */
    static final class FakeHolder implements AssignmentHolder {
        final Map<String, AssignmentRecord> records = new HashMap<>();
        final List<AbstractQuestProgression<?>> quests = new ArrayList<>();
        final Set<UUID> running = new HashSet<>();
        final Set<String> ineligible = new HashSet<>();
        boolean refusing;
        boolean shared;
        AssignmentRecord rival;
        int handOuts;

        @Override
        public boolean writeRecord(@Nonnull String assignmentId, @Nonnull String questAssetId, @Nullable AssignmentRecord expected, @Nonnull AssignmentRecord next) {
            records.put(assignmentId + "/" + questAssetId, next);
            return true;
        }

        @Override
        public boolean isEligible(@Nonnull OpenQuestAsset asset) {
            return !ineligible.contains(asset.getId());
        }

        @Nonnull
        @Override
        public String getKey() {
            return "fake";
        }

        @Nullable
        @Override
        public AssignmentRecord getRecord(@Nonnull String assignmentId, @Nonnull String questAssetId) {
            return records.get(assignmentId + "/" + questAssetId);
        }

        @Nonnull
        @Override
        public List<AbstractQuestProgression<?>> getQuests() {
            return quests;
        }

        @Override
        public boolean isRunning(@Nonnull AbstractQuestProgression<?> quest) {
            return running.contains(quest.getId());
        }

        @Override
        public boolean handOut(@Nonnull AbstractQuestProgression<?> quest, @Nonnull String assignmentId, @Nonnull String questAssetId, @Nullable AssignmentRecord expected, @Nonnull AssignmentRecord next) {
            handOuts++;
            if (refusing) return false;
            if (rival != null) {
                records.put(assignmentId + "/" + questAssetId, rival);
                rival = null;
                return false;
            }

            records.put(assignmentId + "/" + questAssetId, next);
            quests.add(quest);
            running.add(quest.getId());
            return true;
        }

        @Override
        public boolean refresh() {
            return shared;
        }
    }
}
