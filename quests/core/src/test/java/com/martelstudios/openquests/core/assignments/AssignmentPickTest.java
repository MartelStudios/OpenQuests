package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.AssignmentOffer.Handout;
import com.martelstudios.openquests.core.assignments.AssignmentOfferTest.FakeHolder;
import com.martelstudios.openquests.core.assignments.AssignmentOfferTest.StepAsset;
import com.martelstudios.openquests.core.assignments.pick.AllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.pick.OnePick;
import com.martelstudios.openquests.core.assignments.policy.AssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.source.ConnectSource;
import com.martelstudios.openquests.core.assignments.source.ScheduleSource;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentPickTest {

    private static final String WEEK_ONE = "period:2026-10-10T18:00:00Z";

    private final List<List<UUID>> failed = new ArrayList<>();
    private final AssignmentOffer offer = new AssignmentOffer(failed::add, Clock.systemUTC());
    private final List<OpenQuestAsset> assets = List.of(new StepAsset("Common"), new StepAsset("Rare"));
    private final FakeHolder holder = new FakeHolder();

    @Test
    void reachingAPeriodAgainDrawsNothingNew() {
        OpenQuestAssignment assignment = assignment(new OnePick(), 1, new AssignmentPolicy());
        assignment.source = new ScheduleSource("2026-01-05T00:00Z", "P7D");

        assertEquals(AssignmentResult.HANDED_OUT, offer.offerDrawn(Handout.of(assignment, holder, WEEK_ONE), assets));
        assertEquals(AssignmentResult.HANDED_OUT, offer.offerDrawn(Handout.of(assignment, holder, WEEK_ONE), assets));

        assertEquals(1, drawn().getCount());
        assertEquals(1, holder.quests.size());
    }

    @Test
    void eachConnectionDrawsAnew() {
        OpenQuestAssignment assignment = assignment(new OnePick(), 1, new AssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 0));

        for (int i = 0; i < 3; i++) offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets);

        assertEquals(3, drawn().getCount());
        assertEquals(3, holder.quests.size());
    }

    @Test
    void aMissIsFinalForTheOccasion() {
        OpenQuestAssignment assignment = assignment(new AllPick(), 0, new AssignmentPolicy());

        assertEquals(AssignmentResult.MISSED, offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets));
        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets));

        assertEquals(1, drawn().getCount());
        assertTrue(holder.quests.isEmpty());
    }

    @Test
    void nothingEligibleDrawsNothingAndWritesNothing() {
        OpenQuestAssignment capped = assignment(new OnePick(), 1, new AssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 1));
        holder.records.put("Daily/Common", AssignmentRecord.next(null, "connect", Instant.EPOCH));
        holder.ineligible.add("Rare");

        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offerDrawn(Handout.of(capped, holder, "connect"), assets));
        assertEquals(AssignmentResult.NOTHING_ELIGIBLE, offer.offerDrawn(Handout.of(assignment(new AllPick(), 0.5, new AssignmentPolicy()), holder, "connect"), assets));

        assertNull(drawn());
        assertTrue(holder.quests.isEmpty());
    }

    @Test
    void waitHoldsWhileAnyListedQuestRuns() {
        OpenQuestAssignment assignment = assignment(new OnePick(), 1, new AssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.WAIT, 0));

        offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets);
        offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets);
        assertEquals(1, holder.quests.size());
        assertEquals(1, drawn().getCount());

        holder.running.clear();
        offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets);
        assertEquals(2, holder.quests.size());
    }

    @Test
    void replaceFailsEveryRunningLineOfTheAssignment() {
        OpenQuestAssignment every = assignment(new AllPick(), 1, new AssignmentPolicy());
        for (OpenQuestAsset asset : assets) offer.offer(Handout.of(every, holder, "connect"), asset);
        Set<UUID> running = new HashSet<>(holder.running);

        OpenQuestAssignment one = assignment(new OnePick(Map.of("Rare", 5.0)), 1, new AssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.REPLACE, 0));
        assertEquals(AssignmentResult.HANDED_OUT, offer.offerDrawn(Handout.of(one, holder, "connect"), assets));

        assertEquals(1, failed.size());
        assertEquals(running, new HashSet<>(failed.getFirst()));
        assertEquals(3, holder.quests.size());
    }

    @Test
    void theSameDrawPicksTheSameQuest() {
        OpenQuestAssignment assignment = assignment(new OnePick(), 1, new AssignmentPolicy());
        FakeHolder other = new FakeHolder();

        offer.offerDrawn(Handout.of(assignment, holder, "connect"), assets);
        offer.offerDrawn(Handout.of(assignment, other, "connect"), assets);

        assertEquals(holder.quests.getFirst().getOrigin().getQuestAssetId(), other.quests.getFirst().getOrigin().getQuestAssetId());
    }

    private AssignmentRecord drawn() {
        return holder.records.get("Daily/" + AssignmentOffer.DRAWN);
    }

    private static OpenQuestAssignment assignment(AssignmentPick pick, double chance, AssignmentPolicy policy) {
        OpenQuestAssignment assignment = new OpenQuestAssignment();
        assignment.id = "Daily";
        assignment.source = new ConnectSource();
        assignment.questAssetIds = new String[]{"Common", "Rare"};
        assignment.pick = pick;
        assignment.chance = chance;
        assignment.policy = policy;
        return assignment;
    }
}
