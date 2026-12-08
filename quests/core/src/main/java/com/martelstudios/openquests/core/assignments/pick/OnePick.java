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
public class OnePick extends AssignmentPick {

    public static final String TYPE = "One";

    public static final BuilderCodec<OnePick> CODEC = BuilderCodec.builder(OnePick.class, OnePick::new, AssignmentPick.BASE_CODEC)
                                                                  .append(new KeyedCodec<>("Weights", new MapCodec<>(Codec.DOUBLE, HashMap<String, Double>::new)), (pick, weights) -> pick.weights = weights, pick -> pick.weights.isEmpty() ? null : pick.weights)
                                                                  .documentation("Weight of each quest asset ID in the draw, 1 for a quest left out.")
                                                                  .add()
                                                                  .documentation("Draws one eligible quest of the assignment by weight.")
                                                                  .build();

    @Nonnull
    private Map<String, Double> weights = Map.of();

    public OnePick() {}

    /**
     * Builds a pick in code, as a plugin or a test does without an asset.
     */
    public OnePick(@Nonnull Map<String, Double> weights) {
        this.weights = weights;
    }

    @Override
    public boolean drawsOne() {
        return true;
    }

    @Override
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
