package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.AssetStore;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.event.EventBus;
import com.hypixel.hytale.server.core.Options;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsOnDemandSource;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An assignment written where it is used takes the id of its place in the containing asset, which
 * its records are kept under.
 */
class InlineAssignmentTest {

    private static final String INLINE = "{ \"Assignment\": { \"Source\": { \"Type\": \"OnDemand\" }, \"QuestAssetIds\": [\"Next\"] } }";
    private static final String BY_ID = "{ \"Assignment\": \"Notice\" }";

    private static AssetStore<String, OpenQuestAssignment, DefaultAssetMap<String, OpenQuestAssignment>> store;

    @BeforeAll
    static void registerStore() throws IOException {
        // The store reads the server's command line as it loads, and announces itself on the server's bus
        if (Options.getOptionSet() == null) Options.parse(new String[0]);
        HytaleAssetStore.Builder<String, OpenQuestAssignment, DefaultAssetMap<String, OpenQuestAssignment>> builder = HytaleAssetStore.builder(OpenQuestAssignment.class, new DefaultAssetMap<String, OpenQuestAssignment>());
        builder.setPath("OpenQuests/Assignments/").setCodec(OpenQuestAssignment.CODEC).setKeyFunction(OpenQuestAssignment::getId);
        store = AssetRegistry.register(new HytaleAssetStore<>(builder) {
            private final EventBus events = new EventBus(false);

            @Override
            protected EventBus getEventBus() {
                return events;
            }
        });
    }

    @AfterAll
    static void unregisterStore() {
        AssetRegistry.unregister(store);
    }

    @Test
    void aReloadKeepsTheId() {
        String first = decode("[" + INLINE + "]")[0].assignment;

        assertEquals(first, decode("[" + INLINE + "]")[0].assignment);
        assertEquals("*Story_Rewards_0_Assignment", first);
    }

    @Test
    void anAssignmentMovedInTheListTakesTheIdOfItsNewPlace() {
        String alone = decode("[" + INLINE + "]")[0].assignment;

        assertNotEquals(alone, decode("[" + BY_ID + ", " + INLINE + "]")[1].assignment);
    }

    @Test
    void anIdNamesTheAssignment() {
        assertEquals("Notice", decode("[" + BY_ID + "]")[0].assignment);
    }

    @Test
    void anAssignmentWrittenInPlaceIsOnDemandWithoutASource() {
        AssetExtraInfo<String> info = story();
        String id = decode("[{ \"Assignment\": { \"QuestAssetIds\": [\"Next\"] } }]", info)[0].assignment;
        info.getData().loadContainedAssets(false);

        OpenQuestAssignment assignment = store.getAssetMap().getAsset(id);
        assertNotNull(assignment);
        assertTrue(assignment.isInline());
        assertInstanceOf(OpenQuestsOnDemandSource.class, assignment.getSource());
        assertNull(assignment.findInconsistency());
    }

    private static Reward[] decode(String rewards) {
        return decode(rewards, story());
    }

    private static AssetExtraInfo<String> story() {
        return new AssetExtraInfo<>(new AssetExtraInfo.Data(OpenQuestAsset.class, "Story", null));
    }

    private static Reward[] decode(String rewards, AssetExtraInfo<String> info) {
        try (RawJsonReader reader = RawJsonReader.fromBuffer(("{ \"Rewards\": " + rewards + " }").toCharArray())) {
            return Holder.CODEC.decodeJson(reader, info).rewards;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static final class Reward {
        static final BuilderCodec<Reward> CODEC = BuilderCodec.builder(Reward.class, Reward::new)
                                                              .append(new KeyedCodec<>("Assignment", OpenQuestAssignment.CONTAINED_CODEC), (reward, id) -> reward.assignment = id, reward -> reward.assignment)
                                                              .add()
                                                              .build();
        String assignment;
    }

    static final class Holder {
        static final BuilderCodec<Holder> CODEC = BuilderCodec.builder(Holder.class, Holder::new)
                                                              .append(new KeyedCodec<>("Rewards", new ArrayCodec<>(Reward.CODEC, Reward[]::new)), (holder, rewards) -> holder.rewards = rewards, holder -> holder.rewards)
                                                              .add()
                                                              .build();
        Reward[] rewards;
    }
}
