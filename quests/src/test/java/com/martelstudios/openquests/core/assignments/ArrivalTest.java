package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.AssignmentOffer.Handout;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArrivalTest {

    private static final Clock SECOND_DAY = Clock.fixed(Instant.parse("2026-10-12T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void connectArrivalOffersTheConnection() {
        var connect = assignment(new OpenQuestsConnectSource());
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, harness.clock(), List.of(connect, assignment(new OpenQuestsEnterWorldSource(null))));
            service.arrive(connecting(harness));
            assertEquals(List.of(new Evaluated(connect, "connect")), service.evaluated);
        }
    }

    @Test
    void enterArrivalOffersOnlyMatchingWorlds() throws ReflectiveOperationException {
        var anyWorld = assignment(new OpenQuestsEnterWorldSource(null));
        UUID templeId = UUID.randomUUID();
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, harness.clock(), List.of(assignment(new OpenQuestsEnterWorldSource("Kweebec.*")), anyWorld));
            World temple = world("Temple");
            service.worldIds.put(temple, templeId);
            UUID playerId = harness.players().connect();
            service.arrive(new Arrival(playerId, harness.players().of(playerId), temple, Arrival.Kind.ENTER_WORLD));
            assertEquals(List.of(new Evaluated(anyWorld, "enter@world:" + templeId)), service.evaluated);
        }
    }

    @Test
    void scheduleCatchesTheCurrentPeriodUpOnConnect() {
        var daily = assignment(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P1D"));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, SECOND_DAY, List.of(daily));
            service.arrive(connecting(harness));
            assertEquals(List.of(new Evaluated(daily, "period:2026-10-11T18:00:00Z")), service.evaluated);

            var early = new RecordingAssignments(harness, Clock.fixed(Instant.parse("2026-10-10T00:00:00Z"), ZoneOffset.UTC), List.of(daily));
            early.arrive(connecting(harness));
            assertTrue(early.evaluated.isEmpty());
        }
    }

    @Test
    void aHandlerOnlyHearsItsOwnSourceType() {
        List<TestSource> heard = new ArrayList<>();
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, harness.clock(), List.of(assignment(new OpenQuestsConnectSource())));
            service.onArrival(TestSource.class, (source, arrival, offer) -> heard.add(source));
            service.arrive(connecting(harness));
            assertTrue(heard.isEmpty());
        }
    }

    @Test
    void aThrowingHandlerLeavesTheOthersReached() {
        var working = assignment(new TestSource(false));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, harness.clock(), List.of(assignment(new TestSource(true)), working));
            service.onArrival(TestSource.class, (source, arrival, offer) -> {
                if (source.broken) throw new IllegalStateException("Test failure");
                offer.accept(Occasion.pushed("test"));
            });
            service.arrive(connecting(harness));
            assertEquals(List.of(new Evaluated(working, "event:test")), service.evaluated);
        }
    }

    @Test
    void aDeferredOfferThatThrowsDoesNotEscapeNorStopTheOthers() {
        var broken = assignment(new TestSource(true));
        var working = assignment(new TestSource(false));
        List<Runnable> deferred = new ArrayList<>();
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, harness.clock(), List.of(broken, working));
            service.failOn = broken;
            service.onArrival(TestSource.class, (source, arrival, offer) -> deferred.add(() -> offer.accept(Occasion.pushed("test"))));
            service.arrive(connecting(harness));

            deferred.forEach(Runnable::run);
            assertEquals(List.of(new Evaluated(working, "event:test")), service.evaluated);
        }
    }

    @Test
    void reconnectingDuringAPeriodHandsItOutOnce() {
        var daily = assignment(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P1D"));
        daily.id = "Daily";
        daily.questAssetIds = new String[] {"Test"};
        try (var harness = new QuestHarness()) {
            var service = new AssetAssignments(harness, List.of(daily));
            UUID playerId = harness.players().connect();

            service.arrive(new Arrival(playerId, harness.players().of(playerId), null, Arrival.Kind.CONNECT));
            // As a disconnection does, so the second arrival reads the stored record again
            service.forgetHolder(AssignmentHolders.playerKey(playerId));
            service.arrive(new Arrival(playerId, harness.players().of(playerId), null, Arrival.Kind.CONNECT));

            assertEquals(1, harness.questsOf(playerId).size());
            assertNull(recordOf(harness, playerId, AssignmentOffer.DRAWN));
        }
    }

    @Test
    void reconnectingDuringAPeriodDrawsOnce() {
        var daily = assignment(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P1D"));
        daily.id = "Daily";
        daily.questAssetIds = new String[] {"Test"};
        daily.chance = 0.5;
        try (var harness = new QuestHarness()) {
            var service = new AssetAssignments(harness, List.of(daily));
            UUID playerId = harness.players().connect();

            service.arrive(new Arrival(playerId, harness.players().of(playerId), null, Arrival.Kind.CONNECT));
            int handed = harness.questsOf(playerId).size();
            service.forgetHolder(AssignmentHolders.playerKey(playerId));
            service.arrive(new Arrival(playerId, harness.players().of(playerId), null, Arrival.Kind.CONNECT));

            assertEquals(1, recordOf(harness, playerId, AssignmentOffer.DRAWN).getCount());
            assertEquals(handed, harness.questsOf(playerId).size());
        }
    }

    private static AssignmentRecord recordOf(QuestHarness harness, UUID playerId, String questAssetId) {
        return harness.players().of(playerId).getComponent(harness.players().types().questStore()).getAssignments().get("Daily", questAssetId);
    }

    /**
     * Below the arrival: a world with an id needs a config, which cannot load off a server, so
     * the keys an entry would spell are offered to the real player holder directly.
     */
    @Test
    void enteringAWorldAgainHandsNothingMoreOut() {
        var entry = assignment(new OpenQuestsEnterWorldSource(null));
        entry.id = "Entry";
        try (var harness = new QuestHarness()) {
            var holders = new AssignmentHolders(new SharedAssignmentRecords(harness.storage()), harness.services().getQuestProgressionService(),
                harness.services().getScopeServices(), harness.players().types());
            var offer = new AssignmentOffer(ids -> {}, harness.clock());
            var asset = new ReadAsset();
            UUID playerId = harness.players().connect();
            UUID lair = UUID.randomUUID();
            UUID arena = UUID.randomUUID();

            for (UUID worldId : List.of(lair, arena, lair)) {
                offer.offer(Handout.of(entry, holders.player(playerId, harness.players().of(playerId)), Occasion.key(Occasion.ENTER, worldId, true)), asset);
            }

            assertEquals(2, harness.questsOf(playerId).size());
        }
    }

    private static Arrival connecting(QuestHarness harness) {
        UUID playerId = harness.players().connect();
        return new Arrival(playerId, harness.players().of(playerId), null, Arrival.Kind.CONNECT);
    }

    private static OpenQuestAssignment assignment(AssignmentSource source) {
        var assignment = new OpenQuestAssignment();
        assignment.source = source;
        return assignment;
    }

    /**
     * A world built without its constructor, which needs a running server, nor its config, which
     * cannot load off one: only its name is read on arrival.
     */
    private static World world(String name) throws ReflectiveOperationException {
        Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        World world = (World) ((Unsafe) theUnsafe.get(null)).allocateInstance(World.class);

        Field worldName = World.class.getDeclaredField("name");
        worldName.setAccessible(true);
        worldName.set(world, name);
        return world;
    }

    private record Evaluated(OpenQuestAssignment assignment, String key) {}

    private static final class TestSource extends AssignmentSource {
        private final boolean broken;

        private TestSource(boolean broken) {
            this.broken = broken;
        }

        @Override
        public boolean instant() {
            return false;
        }
    }

    private static final class RecordingAssignments extends QuestAssignmentService {
        private final List<OpenQuestAssignment> assignments;
        private final List<Evaluated> evaluated = new ArrayList<>();
        private final Map<World, UUID> worldIds = new IdentityHashMap<>();
        private OpenQuestAssignment failOn;

        private RecordingAssignments(QuestHarness harness, Clock clock, List<OpenQuestAssignment> assignments) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                clock, harness.scheduler());
            this.assignments = assignments;
        }

        @Override
        List<OpenQuestAssignment> assignments() {
            return assignments;
        }

        /** Captures which occasion reached which assignment before scopes consult asset stores. */
        @Override
        public void evaluate(OpenQuestAssignment assignment, Occasion occasion) {
            if (assignment == failOn) throw new IllegalStateException("Test failure");
            // Spelled from plain values, a test world having no config to read its id from
            evaluated.add(new Evaluated(assignment, Occasion.key(occasion.getIdentity(), worldIds.get(occasion.getWorld()), true)));
        }
    }

    /**
     * The real service, its assignments and quest asset given directly, there being no asset
     * store behind a test.
     */
    private static final class AssetAssignments extends QuestAssignmentService {
        private final List<OpenQuestAssignment> assignments;
        private final OpenQuestAsset asset = new ReadAsset();

        private AssetAssignments(QuestHarness harness, List<OpenQuestAssignment> assignments) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                SECOND_DAY, harness.scheduler());
            this.assignments = assignments;
        }

        @Override
        List<OpenQuestAssignment> assignments() {
            return assignments;
        }

        @Override
        OpenQuestAsset asset(String questAssetId) {
            return asset.getId().equals(questAssetId) ? asset : null;
        }
    }

    /**
     * Builds quests that read it back without its id: no asset store resolves it in a test, and a
     * quest whose id resolves to nothing is set aside.
     */
    private static final class ReadAsset extends OpenQuestAsset {
        private ReadAsset() {
            this.id = "Test";
        }

        @Override
        public AbstractQuestProgression.Builder<?, ?> builder() {
            TestQuestProgression quest = new TestQuestProgression().withAsset(this);
            AbstractQuestProgression.Builder<?, ?> builder = AbstractQuestProgression.Builder.of(quest, id);
            try {
                Field assetId = AbstractQuestProgression.class.getDeclaredField("assetId");
                assetId.setAccessible(true);
                assetId.set(quest, null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            return builder;
        }
    }
}
