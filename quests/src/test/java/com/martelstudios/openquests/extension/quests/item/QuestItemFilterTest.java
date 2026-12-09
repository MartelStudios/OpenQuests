package com.martelstudios.openquests.extension.quests.item;

import com.hypixel.hytale.protocol.BenchRequirement;
import com.hypixel.hytale.server.core.asset.type.item.config.CraftingRecipe;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;
import com.martelstudios.openquests.core.persistence.CodecJson;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestItemFilterTest {

    @Test
    void aFilterNamingNothingIsRefused() {
        assertNull(CodecJson.decode(OpenQuestsItemFilter.CODEC, "{}", "filter"));
    }

    @Test
    void aTagAloneIsEnough() {
        OpenQuestsItemFilter filter = CodecJson.decode(OpenQuestsItemFilter.CODEC, "{ \"BlockTag\": \"Wood\" }", "filter");

        assertNotNull(filter);
        assertNull(filter.getItemId());
        assertNull(filter.getResourceTypeId());
    }

    @Test
    void nothingMatchesAMissingId() {
        OpenQuestsItemFilter filter = CodecJson.decode(OpenQuestsItemFilter.CODEC, "{ \"BlockTag\": \"Wood\" }", "filter");

        assertNotNull(filter);
        assertFalse(filter.matches(null));
    }

    @Test
    void aCategoryIsReadOffTheBenchesOfARecipe() {
        OpenQuestsItemFilter filter = CodecJson.decode(OpenQuestsItemFilter.CODEC, "{ \"Category\": \"GoblinLab_Runes\" }", "filter");

        assertNotNull(filter);
        assertTrue(filter.benchesList(new BenchRequirement[] {bench("Other"), bench("GoblinLab_Runes")}));
        assertFalse(filter.benchesList(new BenchRequirement[] {bench("Other")}));
        assertFalse(filter.benchesList(new BenchRequirement[] {new BenchRequirement()}));
        assertFalse(filter.benchesList(null));
    }

    @Test
    void aSeparateRecipeAtABenchOfTheCategoryCounts() {
        OpenQuestsItemFilter filter = CodecJson.decode(OpenQuestsItemFilter.CODEC, "{ \"Category\": \"FishingBench_Decorations\" }", "filter");
        MaterialQuantity shell = new MaterialQuantity("Decoration_Shell", null, null, 1, null);
        List<CraftingRecipe> recipes = List.of(
                new CraftingRecipe(MaterialQuantity.EMPTY_ARRAY, null, new MaterialQuantity[] {shell}, 1,
                                   new BenchRequirement[] {bench("FishingBench_Decorations")}, 1f, false, 0));

        assertNotNull(filter);
        assertTrue(filter.isInCategory("Decoration_Shell", recipes));
        assertFalse(filter.isInCategory("Decoration_Castle", recipes));
    }

    private static BenchRequirement bench(String category) {
        BenchRequirement bench = new BenchRequirement();
        bench.categories = new String[] {category};
        return bench;
    }
}
