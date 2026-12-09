package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.AssignmentOffer.Handout;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import com.martelstudios.openquests.core.persistence.jdbc.JdbcQuestStorage;
import com.martelstudios.openquests.core.persistence.jdbc.SqlDialect;
import com.martelstudios.openquests.core.persistence.migration.V6Migration;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A v5 save written through each real storage, migrated as the first v6 start does, then every
 * occasion it holds replayed: nothing is handed out twice.
 */
class V5ReplayTest {

    private static final Clock DURING_PERIOD = Clock.fixed(Instant.parse("2026-10-12T00:00:00Z"), ZoneOffset.UTC);
    private static final String PERIOD = "period:2026-10-11T18:00:00Z";
    private static final String QUEST = "Test";
    private static final String EPHEMERAL = "Ephemeral";

    private final UUID lair = UUID.randomUUID();
    private final UUID arena = UUID.randomUUID();
    private final String url = "jdbc:h2:mem:openquests-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";

    @TempDir
    Path folder;

    @BeforeAll
    static void registerSources() {
        AssignmentSource.CODEC.register(OpenQuestsConnectSource.TYPE, OpenQuestsConnectSource.class, OpenQuestsConnectSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsEnterWorldSource.TYPE, OpenQuestsEnterWorldSource.class, OpenQuestsEnterWorldSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsScheduleSource.TYPE, OpenQuestsScheduleSource.class, OpenQuestsScheduleSource.CODEC);
        AssignmentSource.CODEC.register(LweSource.TYPE, LweSource.class, LweSource.CODEC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"jdbc", "disk"})
    void aV5SaveReplayedUnderV6HandsNothingOutTwice(String backend) throws ReflectiveOperationException {
        Supplier<QuestStorage> storage = backend.equals("jdbc") ? () -> jdbc(url) : () -> new DiskQuestStorage(folder.resolve("quests"));
        List<OpenQuestAssignment> assignments = List.of(
            assignment("Welcome", new OpenQuestsConnectSource(), new OpenQuestsAssignmentPolicy()),
            assignment("Entry", new OpenQuestsEnterWorldSource(null), new OpenQuestsAssignmentPolicy()),
            // v5 AfterEnd, as the pack migration maps it
            assignment("Daily", new OpenQuestsConnectSource(), new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.WAIT, 0)),
            assignment("Weekly", new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P1D"), new OpenQuestsAssignmentPolicy()),
            assignment("Boss", new LweSource(), new OpenQuestsAssignmentPolicy()),
            // Its quest leaves the player's index as it ends: only the record remembers the hand-out
            assignment("Greeting", new OpenQuestsConnectSource(), new OpenQuestsAssignmentPolicy(), EPHEMERAL));
        UUID playerId = UUID.randomUUID();

        Map<String, Long> v5Lines;
        UUID followUpId;
        try (QuestHarness v5 = new QuestHarness(storage.get())) {
            host(v5, playerId);
            ReadAsset asset = new ReadAsset(QUEST, true);
            handOut(v5, playerId, asset, "Welcome", "once", true);
            handOut(v5, playerId, asset, "Entry", "world:" + lair, false);
            handOut(v5, playerId, asset, "Entry", "world:" + arena, false);
            AbstractQuestProgression<?> head = handOut(v5, playerId, asset, "Daily", "once", true);
            // As GrantQuest builds it: the chain head's origin, carried on
            AbstractQuestProgression<?> followUp = asset.builder().grantedBy(head.getId()).origin(head.getOrigin()).build();
            v5.services().getQuestProgressionService().assignQuest(followUp, playerId);
            followUpId = followUp.getId();
            handOut(v5, playerId, asset, "Weekly", PERIOD, false);
            handOut(v5, playerId, asset, "Boss", "event:boss", false);
            handOut(v5, playerId, new ReadAsset(EPHEMERAL, false), "Greeting", "once", true);

            v5Lines = lines(v5, playerId);
            // As a stopping server writes its players, letting go of them for the next start
            v5.services().getQuestPlayerStateService().saveAllOnline(true);
            v5.settle();
        }
        // The layout v5 left, whose keys the first v6 start rewrites: a disk store has no marker yet
        if (backend.equals("jdbc")) sql(url, "UPDATE oqtest_schema_version SET version = 6");

        try (QuestHarness v6 = new QuestHarness(storage.get())) {
            V6Migration.run(v6.storage(), assignments, java.util.Set.of());
            host(v6, playerId);
            var service = new Replay(v6, assignments);
            assertEquals(v5Lines, lines(v6, playerId), "the save reads back whole");

            service.arrive(new Arrival(playerId, v6.players().of(playerId), null, Arrival.Kind.CONNECT));
            enter(v6, playerId, assignments.get(1), List.of(lair, arena));
            Method tick = QuestAssignmentService.class.getDeclaredMethod("tick");
            tick.setAccessible(true);
            tick.invoke(service);
            service.occur(LweSource.class, source -> Optional.of(Occasion.pushed("boss")));

            assertEquals(v5Lines, lines(v6, playerId), "nothing handed out twice");
            assertEquals(1, record(v6, playerId, "Daily", QUEST).getCount(), "AfterEnd waits while the follow-up runs");
            assertEquals(1, record(v6, playerId, "Greeting", EPHEMERAL).getCount(), "connect Once with no history kept stays handed out");

            v6.count((TestQuestProgression) v6.services().getQuestProgressionService().getQuest(followUpId), 1, 1);
            service.arrive(new Arrival(playerId, v6.players().of(playerId), null, Arrival.Kind.CONNECT));

            assertEquals(2, record(v6, playerId, "Daily", QUEST).getCount(), "AfterEnd hands out again once the chain ended");
            assertEquals(v5Lines.get("Welcome"), lines(v6, playerId).get("Welcome"), "connect Once stays handed out");
        }
    }

    /**
     * Below the arrival: a world with an id needs a config, which cannot load off a server, so
     * the keys an entry spells are offered to the real player holder directly.
     */
    private static void enter(QuestHarness harness, UUID playerId, OpenQuestAssignment entry, List<UUID> worlds) {
        var holders = new AssignmentHolders(new SharedAssignmentRecords(harness.storage()), harness.services().getQuestProgressionService(),
            harness.services().getScopeServices(), harness.players().types());
        var offer = new AssignmentOffer(ids -> {}, harness.clock());
        for (UUID worldId : worlds) {
            offer.offer(Handout.of(entry, holders.player(playerId, harness.players().of(playerId)), Occasion.key(Occasion.ENTER, worldId, true)), new ReadAsset(QUEST, true));
        }
    }

    /** Hands a quest out the way v5 did, its record and origin under the v5 key. */
    private static AbstractQuestProgression<?> handOut(QuestHarness harness, UUID playerId, ReadAsset asset, String assignmentId, String v5Key, boolean ended) {
        AbstractQuestProgression<?> quest = asset.builder().origin(new QuestOrigin(assignmentId, asset.getId(), v5Key)).build();
        harness.services().getQuestProgressionService().assignQuest(quest, playerId);
        QuestStoreComponent questStore = questStore(harness, playerId);
        questStore.getAssignments().put(assignmentId, asset.getId(), AssignmentRecord.next(questStore.getAssignments().get(assignmentId, asset.getId()), v5Key, Instant.EPOCH));
        questStore.markDirty();
        if (ended) harness.count((TestQuestProgression) quest, 1, 1);
        return quest;
    }

    /** The quests the player holds, counted by the assignment whose line they belong to. */
    private static Map<String, Long> lines(QuestHarness harness, UUID playerId) {
        Map<String, Long> lines = new TreeMap<>();
        for (UUID questId : harness.questsOf(playerId)) {
            QuestOrigin origin = harness.services().getQuestProgressionService().getQuest(questId).getOrigin();
            lines.merge(origin.getAssignmentId(), 1L, Long::sum);
        }
        return lines;
    }

    private static AssignmentRecord record(QuestHarness harness, UUID playerId, String assignmentId, String questAssetId) {
        return questStore(harness, playerId).getAssignments().get(assignmentId, questAssetId);
    }

    private static QuestStoreComponent questStore(QuestHarness harness, UUID playerId) {
        return harness.players().of(playerId).getComponent(harness.players().types().questStore());
    }

    /** Opens the player's session as their connection would, their record read from the storage. */
    private static void host(QuestHarness harness, UUID playerId) {
        harness.players().connect(playerId);
        harness.services().getQuestPlayerStateService().host(playerId, harness.players().of(playerId));
    }

    private static OpenQuestAssignment assignment(String id, AssignmentSource source, OpenQuestsAssignmentPolicy policy) {
        return assignment(id, source, policy, QUEST);
    }

    private static OpenQuestAssignment assignment(String id, AssignmentSource source, OpenQuestsAssignmentPolicy policy, String questAssetId) {
        var assignment = new OpenQuestAssignment();
        assignment.id = id;
        assignment.source = source;
        assignment.policy = policy;
        assignment.questAssetIds = new String[] {questAssetId};
        return assignment;
    }

    private static JdbcQuestStorage jdbc(String url) {
        return new JdbcQuestStorage(new JdbcQuestStorage.JdbcSettings(url, null, null, null, null, "oqtest_", 4, 10, true, SqlDialect.fromUrl(url)));
    }

    private static void sql(String url, String statement) {
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            sql.execute(statement);
        } catch (SQLException e) {
            throw new AssertionError(e);
        }
    }

    /** A pushed source as LWE registers one, its runs keyed by event. */
    private static final class LweSource extends AssignmentSource {
        private static final String TYPE = "LweEvent";
        private static final BuilderCodec<LweSource> CODEC = BuilderCodec.builder(LweSource.class, LweSource::new, AssignmentSource.BASE_CODEC).build();

        @Override
        public boolean instant() {
            return false;
        }
    }

    /**
     * The real service, its assignments and quest asset given directly, there being no asset
     * store behind a test.
     */
    private static final class Replay extends QuestAssignmentService {
        private final List<OpenQuestAssignment> assignments;
        private final Map<String, OpenQuestAsset> assets = Map.of(QUEST, new ReadAsset(QUEST, true), EPHEMERAL, new ReadAsset(EPHEMERAL, false));

        private Replay(QuestHarness harness, List<OpenQuestAssignment> assignments) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                DURING_PERIOD, harness.scheduler());
            this.assignments = assignments;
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

    /**
     * Builds quests that read it back without its id: no asset store resolves it in a test, and a
     * quest whose id resolves to nothing is set aside.
     */
    static final class ReadAsset extends OpenQuestAsset {
        ReadAsset(String id, boolean persistHistory) {
            this.id = id;
            this.persistHistory = persistHistory;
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
