package com.martelstudios.openquests.core.assignments.pick;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One quest drawn by weight among the eligible ones the assignment lists.
 */
public class OpenQuestsOnePick extends AssignmentPick {

    public static final String TYPE = "One";

    public static final BuilderCodec<OpenQuestsOnePick> CODEC = BuilderCodec.builder(OpenQuestsOnePick.class, OpenQuestsOnePick::new, AssignmentPick.BASE_CODEC)
                                                                  .append(new KeyedCodec<>("Weights", new MapCodec<>(Codec.DOUBLE, HashMap<String, Double>::new)), (pick, weights) -> pick.weights = weights, pick -> pick.weights.isEmpty() ? null : pick.weights)
                                                                  .documentation("Weight of each quest asset ID in the draw, 1 for a quest left out.")
                                                                  .add()
                                                                  .documentation("Draws one eligible quest of the assignment by weight.")
                                                                  .build();

    @Nonnull
    private Map<String, Double> weights = Map.of();

    public OpenQuestsOnePick() {}

    /**
     * Builds a pick in code, as a plugin or a test does without an asset.
     */
    public OpenQuestsOnePick(@Nonnull Map<String, Double> weights) {
        this.weights = weights;
    }

    @Nonnull
    @Override
    public List<String> choose(@Nonnull List<String> eligible, @Nonnull AssignmentDraw draw) {
        if (eligible.isEmpty()) return List.of();

        double total = 0;
        for (String questAssetId : eligible) total += weightOf(questAssetId);

        double roll = draw.nextDouble() * total;
        for (String questAssetId : eligible) {
            roll -= weightOf(questAssetId);
            if (roll < 0) return List.of(questAssetId);
        }
        // Rounding may leave a sliver past the last weight
        return List.of(eligible.get(eligible.size() - 1));
    }

    @Override
    public boolean decidesPerAssignment() {
        return true;
    }

    /**
     * @return the weight of that quest in the draw, {@code 1} unless written otherwise.
     */
    public double weightOf(@Nonnull String questAssetId) {
        Double weight = weights.get(questAssetId);
        return weight == null ? 1 : weight;
    }

    @Nullable
    @Override
    public String findInconsistency(@Nonnull String[] questAssetIds) {
        List<String> listed = List.of(questAssetIds);
        for (Map.Entry<String, Double> weight : weights.entrySet()) {
            if (!listed.contains(weight.getKey())) return "Weights names " + weight.getKey() + ", which QuestAssetIds does not list";
            if (!(weight.getValue() > 0)) return "Weight of " + weight.getKey() + " must be positive";
        }
        return null;
    }
}
