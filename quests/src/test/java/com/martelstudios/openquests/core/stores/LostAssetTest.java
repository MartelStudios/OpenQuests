package com.martelstudios.openquests.core.stores;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.lookup.ACodecMapCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.event.EventBus;
import com.hypixel.hytale.server.core.Options;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.persistence.QuestStorage;
import com.martelstudios.openquests.core.persistence.TestQuestReward;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import com.martelstudios.openquests.core.persistence.jdbc.JdbcQuestStorage;
import com.martelstudios.openquests.core.persistence.jdbc.SqlDialect;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.rewards.models.PendingRewards;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.extension.quests.composite.OpenQuestsCompositeAsset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A quest whose asset or type goes away is set aside, costing neither the server nor the player
 * anything else, and comes back with it.
 */
class LostAssetTest {

    private static final String TYPE = "LostAssetTest";
    private static final String ASSET_ID = "LostAssetTest_Quest";

    private final EventBus assetEvents = new EventBus(false);
    private final UUID player = UUID.randomUUID();
    private final String url = "jdbc:h2:mem:openquests-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    private AssetStore<String, OpenQuestAsset, DefaultAssetMap<String, OpenQuestAsset>> assets;

    @TempDir
    Path folder;

    @BeforeEach
    void registerStore() throws IOException {
        AbstractQuestProgression.CODEC.register(TYPE, LostQuest.class, LostQuest.CODEC);
        // The store reads the server's command line as it loads, and announces itself on the server's bus
        if (Options.getOptionSet() == null) Options.parse(new String[0]);
        HytaleAssetStore.Builder<String, OpenQuestAsset, DefaultAssetMap<String, OpenQuestAsset>> builder = HytaleAssetStore.builder(OpenQuestAsset.class, new DefaultAssetMap<String, OpenQuestAsset>());
        builder.setPath("OpenQuests/Quests/").setCodec(OpenQuestAsset.CODEC).setKeyFunction(OpenQuestAsset::getId);
        assets = AssetRegistry.register(new HytaleAssetStore<>(builder) {
            @Override
            protected EventBus getEventBus() {
                return assetEvents;
            }
        });
        loadAsset();
    }

    @AfterEach
    void unregisterStore() {
        AssetRegistry.unregister(assets);
        AbstractQuestProgression.CODEC.remove(LostQuest.class);
    }

    @Test
    void aRunningQuestKeepsTheAssetItWasLastSeenWith() {
        try (var server = new QuestHarness()) {
            AbstractQuestProgression<?> quest = assign(server);
            OpenQuestAsset asset = quest.getAsset();

            assets.removeAssets(Set.of(ASSET_ID));

            assertSame(asset, quest.getAsset());
        }
    }

    @Test
    void aQuestWhoseAssetIsRemovedIsSetAsideAndComesBackWithIt() {
        try (var server = new QuestHarness()) {
            follow(server);
            UUID id = assign(server).getId();
            var progression = server.services().getQuestProgressionService();

            assets.removeAssets(Set.of(ASSET_ID));
            server.settle();

            assertNull(progression.getQuest(id));
            assertTrue(progression.isSetAside(id));
            assertTrue(server.questsOf(player).contains(id));
            assertNotNull(server.storage().loadProgression(id));

            loadAsset();
            server.settle();

            assertNotNull(progression.getLiveQuest(id));
            assertEquals(Set.of(player), progression.getLiveQuest(id).getPlayers());
        }
    }

    @Test
    void anUnrelatedReloadLeavesARunningQuestAlone() {
        try (var server = new QuestHarness()) {
            follow(server);
            AbstractQuestProgression<?> quest = assign(server);

            loadAsset();
            server.settle();

            assertSame(quest, server.services().getQuestProgressionService().getLiveQuest(quest.getId()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"jdbc", "disk"})
    void aQuestWhoseTypeIsGoneCostsThePlayerNothingElse(String backend) {
        Supplier<QuestStorage> storage = backend.equals("jdbc") ? this::jdbc : () -> new DiskQuestStorage(folder);
        UUID lost;
        UUID kept;
        try (var server = new QuestHarness(storage.get())) {
            lost = assign(server).getId();
            kept = server.assign(null, player).getId();
            server.services().getQuestPlayerStateService().saveAllOnline(true);
        }

        AbstractQuestProgression.CODEC.remove(LostQuest.class);
        try (var server = new QuestHarness(storage.get())) {
            host(server);

            assertEquals(Set.of(lost, kept), server.questsOf(player));
            assertNull(server.services().getQuestProgressionService().getQuest(lost));
            assertTrue(server.services().getQuestProgressionService().isSetAside(lost));
            assertNotNull(server.services().getQuestProgressionService().getQuest(kept));
            // Written over, it would lose what only its own type can read
            AbstractQuestProgression<?> read = server.storage().loadProgression(lost);
            assertThrows(ACodecMapCodec.UnknownIdException.class, () -> AbstractQuestProgression.CODEC.encode(read, new ExtraInfo()));
            server.services().getQuestProgressionStore().saveAll();
            server.services().getQuestPlayerStateService().saveAllOnline(true);
        }

        AbstractQuestProgression.CODEC.register(TYPE, LostQuest.class, LostQuest.CODEC);
        try (var server = new QuestHarness(storage.get())) {
            host(server);

            assertTrue(server.services().getQuestProgressionService().getLiveQuest(lost) instanceof LostQuest);
            assertEquals(Set.of(lost, kept), server.questsOf(player));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"jdbc", "disk"})
    void aRewardOwedWhoseTypeIsGoneStaysOwedAndCostsThePlayerNothingElse(String backend) {
        Supplier<QuestStorage> storage = backend.equals("jdbc") ? this::jdbc : () -> new DiskQuestStorage(folder);
        QuestReward.CODEC.register(TYPE, LostReward.class, LostReward.CODEC);
        UUID quest;
        try (var server = new QuestHarness(storage.get())) {
            AbstractQuestProgression<?> assigned = assign(server);
            quest = assigned.getId();
            server.services().getQuestRewardService().deliver(player, new PendingRewards(assigned, new QuestReward[] {new LostReward(), new TestQuestReward("kept")}));
            server.services().getQuestPlayerStateService().saveAllOnline(true);
        }

        QuestReward.CODEC.remove(LostReward.class);
        try (var server = new QuestHarness(storage.get())) {
            host(server);

            assertEquals(Set.of(quest), server.questsOf(player));
            var rewards = server.services().getQuestRewardService();
            rewards.claim(quest, server.players().of(player));
            assertEquals(2, rewards.getPending(server.players().of(player)).get(quest).getRewards().length);
            server.services().getQuestPlayerStateService().saveAllOnline(true);
        }

        QuestReward.CODEC.register(TYPE, LostReward.class, LostReward.CODEC);
        try (var server = new QuestHarness(storage.get())) {
            host(server);

            QuestReward[] owed = server.services().getQuestRewardService().getPending(server.players().of(player)).get(quest).getRewards();
            assertEquals(7, ((LostReward) owed[0]).amount);
            assertEquals("kept", ((TestQuestReward) owed[1]).getLabel());
        } finally {
            QuestReward.CODEC.remove(LostReward.class);
        }
    }

    @Test
    void aGroupMissingAStepIsNotHandedOut() throws IOException {
        try (var server = new QuestHarness(); var reader = RawJsonReader.fromBuffer(("{ \"QuestAssetIds\": [\"" + ASSET_ID + "\"] }").toCharArray())) {
            OpenQuestsCompositeAsset group = OpenQuestsCompositeAsset.CODEC.decodeJson(reader, new AssetExtraInfo<>(new AssetExtraInfo.Data(OpenQuestAsset.class, "Group", null)));
            var progression = server.services().getQuestProgressionService();
            assertTrue(progression.isEligible(group, player));

            assets.removeAssets(Set.of(ASSET_ID));

            assertFalse(progression.isEligible(group, player));
            assertNull(progression.assignQuest(group, player));
        }
    }

    private QuestStorage jdbc() {
        return new JdbcQuestStorage(new JdbcQuestStorage.JdbcSettings(url, null, null, null, null, "oqtest_", 4, 10, true, SqlDialect.fromUrl(url)));
    }

    /** The server has one bus; the asset store and the harness each have their own. */
    private void follow(QuestHarness server) {
        server.services().listenToAssets(assetEvents);
    }

    private void loadAsset() {
        assets.loadAssets("Test:Test", List.of(new LostAsset()));
    }

    private void host(QuestHarness server) {
        server.players().connect(player);
        server.services().getQuestPlayerStateService().host(player, server.players().of(player));
    }

    private AbstractQuestProgression<?> assign(QuestHarness server) {
        host(server);
        return server.services().getQuestProgressionService().assignQuest(OpenQuestAsset.getAsset(ASSET_ID), player);
    }

    private static final class LostQuest extends AbstractQuestProgression<LostQuest> {
        static final BuilderCodec<LostQuest> CODEC = BuilderCodec.builder(LostQuest.class, LostQuest::new, BASE_CODEC).build();
    }

    private static final class LostReward extends QuestReward {
        static final BuilderCodec<LostReward> CODEC = BuilderCodec.builder(LostReward.class, LostReward::new, BASE_CODEC)
                                                                  .append(new KeyedCodec<>("Amount", Codec.INTEGER), (reward, amount) -> reward.amount = amount, reward -> Integer.valueOf(reward.amount))
                                                                  .add()
                                                                  .build();

        private int amount = 7;

        @Override
        public boolean grant(OpenQuestsServices services, UUID sourceQuestId, EntityComponents player) {
            return false;
        }
    }

    private static final class LostAsset extends OpenQuestAsset {
        LostAsset() {
            id = ASSET_ID;
        }

        @Override
        public AbstractQuestProgression.Builder<?, ?> builder() {
            return AbstractQuestProgression.Builder.of(new LostQuest(), ASSET_ID);
        }
    }
}
