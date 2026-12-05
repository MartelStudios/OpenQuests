package com.martelstudios.openquests.cozyfishingquests.quests;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.martelstudios.openquests.cozyfishingquests.fishing.AquariumStocking;
import com.martelstudios.openquests.cozyfishingquests.fishing.Catch;
import com.martelstudios.openquests.cozyfishingquests.fishing.CatchKind;
import com.martelstudios.openquests.cozyfishingquests.quests.aquarium.AquariumQuestProgression;
import com.martelstudios.openquests.cozyfishingquests.quests.aquarium.CozyFishingQuestsAquariumQuestAsset;
import com.martelstudios.openquests.cozyfishingquests.quests.fishcatch.CatchQuestProgression;
import com.martelstudios.openquests.cozyfishingquests.quests.fishcatch.CozyFishingQuestsCatchQuestAsset;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestMatchingTest {

    private final UUID player = UUID.randomUUID();

    @Test
    void catchCountsFishByDefaultAndNothingElse() throws IOException {
        var quest = catchQuest("{}");

        assertTrue(quest.accepts(new Catch(player, CatchKind.FISH, "Fish_Minnow_Item", false)));
        assertFalse(quest.accepts(new Catch(player, CatchKind.TRASH, "CozyFishing_Leather_Boots", false)));
    }

    @Test
    void catchOfAllKindsCountsAMonsterWithNoItem() throws IOException {
        var quest = catchQuest("{\"CatchKind\":\"All\"}");

        assertTrue(quest.accepts(new Catch(player, CatchKind.MONSTER, null, false)));
        assertTrue(quest.accepts(new Catch(player, CatchKind.TREASURE, "CozyFishing_Sunken_Treasure", false)));
    }

    @Test
    void newSpeciesOnlySkipsAKnownSpecies() throws IOException {
        var quest = catchQuest("{\"NewSpeciesOnly\":true}");

        assertTrue(quest.accepts(new Catch(player, CatchKind.FISH, "Fish_Minnow_Item", true)));
        assertFalse(quest.accepts(new Catch(player, CatchKind.FISH, "Fish_Minnow_Item", false)));
    }

    @Test
    void aquariumCountsOnlyTheContentAsked() throws IOException {
        var any = aquariumQuest("{}");
        var decorations = aquariumQuest("{\"Content\":\"Decoration\"}");
        var fish = new AquariumStocking(player, "Fish_Minnow_Item", false);
        var coral = new AquariumStocking(player, "Deco_Plant_Coral_Bush_Blue", true);

        assertTrue(any.accepts(fish));
        assertTrue(any.accepts(coral));
        assertTrue(decorations.accepts(coral));
        assertFalse(decorations.accepts(fish));
    }

    private static CatchQuestProgression catchQuest(String json) throws IOException {
        var asset = decode(CozyFishingQuestsCatchQuestAsset.CODEC, json);
        return new CatchQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public CozyFishingQuestsCatchQuestAsset getAsset() {
                return asset;
            }
        };
    }

    private static AquariumQuestProgression aquariumQuest(String json) throws IOException {
        var asset = decode(CozyFishingQuestsAquariumQuestAsset.CODEC, json);
        return new AquariumQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public CozyFishingQuestsAquariumQuestAsset getAsset() {
                return asset;
            }
        };
    }

    private static <T> T decode(BuilderCodec<T> codec, String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return codec.decodeJson(reader, new ExtraInfo());
        }
    }
}
