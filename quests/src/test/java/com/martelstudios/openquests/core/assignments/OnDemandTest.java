package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.V5ReplayTest.ReadAsset;
import com.martelstudios.openquests.core.assignments.pick.OpenQuestsOnePick;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsOnDemandSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestGiver;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An assignment handed out when something asks for it, through the real service.
 */
class OnDemandTest {

    private static final String SCROLL = "Scroll";
    private static final String NEXT = "Next";
    private static final ReadAsset SCROLL_ASSET = new ReadAsset(SCROLL, true);
    private static final ReadAsset NEXT_ASSET = new ReadAsset(NEXT, true);

    @Test
    void aUseHandsTheQuestOut() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness);

            assertEquals(AssignmentResult.HANDED_OUT, service.assignOnDemand(onDemand(new OpenQuestsAssignmentPolicy()), use(harness, alice)));

            assertEquals(1, quests(harness, alice, SCROLL).size());
        }
    }

    @Test
    void aMissedChanceHandsNothing() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());
            assignment.chance = 0;

            assertEquals(AssignmentResult.MISSED, new Service(harness).assignOnDemand(assignment, use(harness, alice)));

            assertEquals(List.of(), quests(harness, alice, SCROLL));
        }
    }

    @Test
    void onceIsOnceForGood() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());

            service.assignOnDemand(assignment, use(harness, alice));

            assertEquals(AssignmentResult.NOTHING_ELIGIBLE, service.assignOnDemand(assignment, use(harness, alice)));
            assertEquals(1, quests(harness, alice, SCROLL).size());
        }
    }

    @Test
    void eachTimeHandsOutEveryUseUpToMax() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 2));

            assertEquals(AssignmentResult.HANDED_OUT, service.assignOnDemand(assignment, use(harness, alice)));
            assertEquals(AssignmentResult.HANDED_OUT, service.assignOnDemand(assignment, use(harness, alice)));
            assertEquals(AssignmentResult.NOTHING_ELIGIBLE, service.assignOnDemand(assignment, use(harness, alice)));

            assertEquals(2, quests(harness, alice, SCROLL).size());
        }
    }

    @Test
    void anotherSourceIsRefused() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());
            assignment.source = new OpenQuestsConnectSource();

            assertEquals(AssignmentResult.NOTHING_ELIGIBLE, new Service(harness).assignOnDemand(assignment, use(harness, alice)));

            assertEquals(List.of(), quests(harness, alice, SCROLL));
        }
    }

    @Test
    void theGiverIsWrittenOnTheQuest() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            QuestGiver giver = new QuestGiver() {};

            new Service(harness).assignOnDemand(onDemand(new OpenQuestsAssignmentPolicy()), use(harness, alice).givenBy(giver));

            assertSame(giver, quests(harness, alice, SCROLL).getFirst().getGiver());
        }
    }

    @Test
    void aFollowUpConcerningNobodyReachesOnlyTheParentPlayers() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            UUID bob = harness.players().connect();
            AbstractQuestProgression<?> parent = SCROLL_ASSET.builder().build();
            harness.services().getQuestProgressionService().assignQuest(parent, alice);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());
            assignment.questAssetIds = new String[]{NEXT};
            assignment.line = Line.CONTINUE;

            new Service(harness).assignOnDemand(assignment, Occasion.of(Occasion.USE).continuing(parent));

            assertEquals(1, quests(harness, alice, NEXT).size());
            assertEquals(List.of(), quests(harness, bob, NEXT));
        }
    }

    @Test
    void aRewardFollowUpKeepsTheHeadGiverOrNone() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            QuestGiver giver = new QuestGiver() {};
            AbstractQuestProgression<?> given = SCROLL_ASSET.builder().giver(giver).build();
            AbstractQuestProgression<?> found = SCROLL_ASSET.builder().build();
            harness.services().getQuestProgressionService().assignQuest(given, alice);
            harness.services().getQuestProgressionService().assignQuest(found, alice);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());
            assignment.questAssetIds = new String[]{NEXT};
            assignment.line = Line.CONTINUE;
            Service service = new Service(harness);

            // As GrantQuest asks: the player paid, following the quest paying
            service.assignOnDemand(assignment, use(harness, alice).continuing(given));
            service.assignOnDemand(assignment, use(harness, alice).continuing(found));

            Map<UUID, QuestGiver> givers = new HashMap<>();
            quests(harness, alice, NEXT).forEach(quest -> givers.put(quest.getGrantedBy(), quest.getGiver()));
            assertSame(giver, givers.get(given.getId()));
            assertTrue(givers.containsKey(found.getId()));
            assertNull(givers.get(found.getId()));
        }
    }

    @Test
    void aPreviewTellsWhatTheNextUseDoes() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 0));
            assignment.questAssetIds = new String[]{SCROLL, NEXT};
            assignment.pick = new OpenQuestsOnePick();
            assignment.chance = 0.5;

            Set<AssignmentResult> seen = EnumSet.noneOf(AssignmentResult.class);
            for (int use = 0; use < 12; use++) {
                AssignmentResult previewed = service.previewOnDemand(assignment, use(harness, alice));
                assertEquals(previewed, service.assignOnDemand(assignment, use(harness, alice)));
                seen.add(previewed);
            }
            assertEquals(EnumSet.of(AssignmentResult.HANDED_OUT, AssignmentResult.MISSED), seen);
        }
    }

    @Test
    void aPreviewStoresNothing() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());
            assignment.chance = 0.5;

            new Service(harness).previewOnDemand(assignment, use(harness, alice));

            assertEquals(List.of(), quests(harness, alice, SCROLL));
            assertNull(harness.players().of(alice).ensureAndGetComponent(harness.players().types().questStore()).getAssignments().get("Notice", AssignmentOffer.DRAWN));
        }
    }

    @Test
    void aUsedOncePreviewsNothingEligible() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness);
            OpenQuestAssignment assignment = onDemand(new OpenQuestsAssignmentPolicy());

            assertEquals(AssignmentResult.HANDED_OUT, service.previewOnDemand(assignment, use(harness, alice)));
            service.assignOnDemand(assignment, use(harness, alice));

            assertEquals(AssignmentResult.NOTHING_ELIGIBLE, service.previewOnDemand(assignment, use(harness, alice)));
        }
    }

    static Occasion use(QuestHarness harness, UUID playerId) {
        return Occasion.of(Occasion.USE).concerning(playerId, harness.players().of(playerId));
    }

    static List<AbstractQuestProgression<?>> quests(QuestHarness harness, UUID playerId, String questAssetId) {
        QuestProgressionService progression = harness.services().getQuestProgressionService();
        return harness.questsOf(playerId).stream().map(progression::getQuest).filter(quest -> quest.getAsset() != null && questAssetId.equals(quest.getAsset().getId())).toList();
    }

    static OpenQuestAssignment onDemand(OpenQuestsAssignmentPolicy policy) {
        OpenQuestAssignment assignment = new OpenQuestAssignment();
        assignment.id = "Notice";
        assignment.source = new OpenQuestsOnDemandSource();
        assignment.questAssetIds = new String[]{SCROLL};
        assignment.policy = policy;
        return assignment;
    }

    /**
     * The real service, its quest assets given directly, there being no asset store behind a test.
     */
    static final class Service extends QuestAssignmentService {
        private final Map<String, OpenQuestAsset> assets = Map.of(SCROLL, SCROLL_ASSET, NEXT, NEXT_ASSET);

        Service(QuestHarness harness) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                Clock.systemUTC(), harness.scheduler());
        }

        @Override
        List<OpenQuestAssignment> assignments() {
            return List.of();
        }

        @Override
        OpenQuestAsset asset(String questAssetId) {
            return assets.get(questAssetId);
        }
    }
}
