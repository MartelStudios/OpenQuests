package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.V5ReplayTest.ReadAsset;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestGiver;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.core.models.QuestScope;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.scopes.team.TeamQuestScope;
import com.martelstudios.openquests.core.scopes.universe.UniverseQuestScope;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.teams.TestTeamTypes;
import com.martelstudios.openquests.core.visitors.SetStateVisitor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * An assignment continuing a chain, reached through the real service with a parent quest.
 */
class LineTest {

    private static final String OPENING = "Opening";
    private static final String NEXT = "Next";
    private static final QuestOrigin ORIGIN = new QuestOrigin("Story", OPENING, Occasion.CONNECT);
    private static final ReadAsset OPENING_ASSET = new ReadAsset(OPENING, true);
    private static final ReadAsset NEXT_ASSET = new ReadAsset(NEXT, true);

    @BeforeAll
    static void registerUniverseScope() {
        QuestScope.CODEC.register(UniverseQuestScope.TYPE, UniverseQuestScope.class, UniverseQuestScope.CODEC);
    }

    @Test
    void aFollowUpCarriesOnTheParentChain() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            QuestGiver giver = new QuestGiver() {};
            AbstractQuestProgression<?> parent = opening(harness, alice, giver);

            Service service = new Service(harness, continuing());
            service.evaluate(service.assignments.getFirst(), followingFor(harness, alice, parent));

            AbstractQuestProgression<?> followUp = followUps(harness, alice).getFirst();
            assertEquals(ORIGIN, followUp.getOrigin());
            assertSame(giver, followUp.getGiver());
            assertEquals(parent.getId(), followUp.getGrantedBy());
        }
    }

    @Test
    void reachingTheSameParentTwiceHandsOneFollowUp() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            AbstractQuestProgression<?> first = opening(harness, alice, null);
            AbstractQuestProgression<?> second = opening(harness, alice, null);
            Service service = new Service(harness, continuing());
            OpenQuestAssignment assignment = service.assignments.getFirst();

            service.evaluate(assignment, followingFor(harness, alice, first));
            service.evaluate(assignment, followingFor(harness, alice, second));
            service.evaluate(assignment, followingFor(harness, alice, first));

            assertEquals(2, followUps(harness, alice).size());
        }
    }

    @Test
    void theOpeningAssignmentWaitsForTheWholeChain() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            OpenQuestAssignment opener = assignment("Story", OPENING, new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.WAIT, 0));
            Service service = new Service(harness, opener, continuing());
            Occasion connect = Occasion.of(Occasion.CONNECT).concerning(alice, harness.players().of(alice));
            QuestProgressionService progression = harness.services().getQuestProgressionService();

            service.evaluate(opener, connect);
            AbstractQuestProgression<?> parent = quests(harness, alice, OPENING).getFirst();
            service.evaluate(service.assignments.get(1), connect.continuing(parent));
            progression.progress(new SetStateVisitor(QuestState.SUCCESSFUL), List.of(parent.getId()));
            service.evaluate(opener, connect);

            assertEquals(1, quests(harness, alice, OPENING).size());

            progression.progress(new SetStateVisitor(QuestState.SUCCESSFUL), List.of(followUps(harness, alice).getFirst().getId()));
            service.evaluate(opener, connect);

            assertEquals(2, quests(harness, alice, OPENING).size());
        }
    }

    @Test
    void anOccasionFollowingNoQuestHandsNothing() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            Service service = new Service(harness, continuing());

            service.evaluate(service.assignments.getFirst(), Occasion.of(Occasion.CONNECT).concerning(alice, harness.players().of(alice)));

            assertEquals(List.of(), followUps(harness, alice));
            assertNull(harness.players().of(alice).ensureAndGetComponent(harness.players().types().questStore()).getAssignments().get("Sequel", NEXT));
        }
    }

    @Test
    void aServerChainGetsOneSharedFollowUp() {
        try (QuestHarness harness = new QuestHarness()) {
            AbstractQuestProgression<?> parent = OPENING_ASSET.builder().origin(ORIGIN).build();
            harness.services().getQuestProgressionService().registerQuest(parent);
            UniverseQuestScope.INSTANCE.share(harness.services().getScopeServices(), parent);
            Service service = new Service(harness, chained());

            service.evaluate(service.assignments.getFirst(), Occasion.of("reward").continuing(parent));
            service.evaluate(service.assignments.getFirst(), Occasion.of("reward").continuing(parent));

            assertEquals(2, harness.services().getUniverseQuestService().getQuestIds().size());
        }
    }

    @Test
    void aTeamChainGetsAFollowUpItsMembersShare() {
        try (QuestHarness harness = new QuestHarness()) {
            harness.teamTypes().add(TestTeamTypes.type("party", true));
            UUID alice = harness.players().connect();
            UUID bob = harness.players().connect();
            UUID amis = harness.services().getTeams().create("party", alice, "Alice", "Amis").getId();
            harness.services().getTeams().addMember(amis, bob);
            AbstractQuestProgression<?> parent = OPENING_ASSET.builder().origin(ORIGIN).build();
            harness.services().getQuestProgressionService().registerQuest(parent);
            new TeamQuestScope(amis).share(harness.services().getScopeServices(), parent);
            Service service = new Service(harness, chained());

            service.evaluate(service.assignments.getFirst(), Occasion.of("reward").continuing(parent));

            assertEquals(Set.of(alice, bob), Set.copyOf(followUps(harness, alice).getFirst().getPlayers()));
            assertEquals(followUps(harness, alice), followUps(harness, bob));
        }
    }

    @Test
    void aChainNothingSharesGivesEachPlayerTheirOwn() {
        try (QuestHarness harness = new QuestHarness()) {
            UUID alice = harness.players().connect();
            UUID bob = harness.players().connect();
            AbstractQuestProgression<?> parent = opening(harness, alice, null);
            harness.services().getQuestProgressionService().joinQuest(parent, bob);
            Service service = new Service(harness, chained());

            service.evaluate(service.assignments.getFirst(), Occasion.of("reward").continuing(parent));

            assertEquals(1, followUps(harness, alice).size());
            assertEquals(1, followUps(harness, bob).size());
            assertNotEquals(followUps(harness, alice), followUps(harness, bob));
        }
    }

    private static OpenQuestAssignment chained() {
        OpenQuestAssignment assignment = continuing();
        assignment.scope = new OpenQuestsChainAssignmentScope();
        return assignment;
    }

    private static AbstractQuestProgression<?> opening(QuestHarness harness, UUID playerId, QuestGiver giver) {
        AbstractQuestProgression<?> quest = OPENING_ASSET.builder().origin(ORIGIN).giver(giver).build();
        harness.services().getQuestProgressionService().assignQuest(quest, playerId);
        return quest;
    }

    private static Occasion followingFor(QuestHarness harness, UUID playerId, AbstractQuestProgression<?> parent) {
        return Occasion.of("reward").concerning(playerId, harness.players().of(playerId)).continuing(parent);
    }

    private static List<AbstractQuestProgression<?>> followUps(QuestHarness harness, UUID playerId) {
        return quests(harness, playerId, NEXT);
    }

    private static List<AbstractQuestProgression<?>> quests(QuestHarness harness, UUID playerId, String questAssetId) {
        QuestProgressionService progression = harness.services().getQuestProgressionService();
        return harness.questsOf(playerId).stream().map(progression::getQuest).filter(quest -> quest.getAsset() != null && questAssetId.equals(quest.getAsset().getId())).toList();
    }

    private static OpenQuestAssignment continuing() {
        OpenQuestAssignment assignment = assignment("Sequel", NEXT, new OpenQuestsAssignmentPolicy());
        assignment.line = Line.CONTINUE;
        return assignment;
    }

    private static OpenQuestAssignment assignment(String id, String questAssetId, OpenQuestsAssignmentPolicy policy) {
        OpenQuestAssignment assignment = new OpenQuestAssignment();
        assignment.id = id;
        assignment.source = new OpenQuestsConnectSource();
        assignment.questAssetIds = new String[]{questAssetId};
        assignment.policy = policy;
        return assignment;
    }

    /**
     * The real service, its assignments and quest assets given directly, there being no asset
     * store behind a test.
     */
    static final class Service extends QuestAssignmentService {
        final List<OpenQuestAssignment> assignments;
        private final Map<String, OpenQuestAsset> assets = Map.of(OPENING, OPENING_ASSET, NEXT, NEXT_ASSET);

        Service(QuestHarness harness, OpenQuestAssignment... assignments) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                Clock.systemUTC(), harness.scheduler());
            this.assignments = List.of(assignments);
        }

        @Override
        List<OpenQuestAssignment> assignments() {
            return assignments;
        }

        @Override
        OpenQuestAsset asset(String questAssetId) {
            return assets.get(questAssetId);
        }
    }
}
