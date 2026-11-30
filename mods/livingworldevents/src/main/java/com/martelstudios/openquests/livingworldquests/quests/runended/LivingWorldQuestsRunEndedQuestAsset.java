package com.martelstudios.openquests.livingworldquests.quests.runended;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;

/** Lets authors ask players to finish runs with a selected outcome. */
public final class LivingWorldQuestsRunEndedQuestAsset extends LivingWorldQuestsQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsRunEndedQuestAsset> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRunEndedQuestAsset.class, LivingWorldQuestsRunEndedQuestAsset::new, LivingWorldQuestsQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Endings", new ArrayCodec<>(new EnumCodec<>(RunEnding.class), RunEnding[]::new)), (asset, value) -> asset.endings = value, asset -> asset.endings)
            .documentation("Endings to count, with an empty list accepting any ending.")
            .add()
            .append(new KeyedCodec<>("Results", new ArrayCodec<>(Codec.STRING, String[]::new).metadata(DataSets.RESULT_DROPDOWN)),
                (asset, value) -> asset.results = value, asset -> asset.results)
            .documentation("Result IDs to count, with an empty list or ALL accepting any result.")
            .add()
            .append(new KeyedCodec<>("MinStage", Codec.INTEGER), (asset, value) -> asset.minStage = value, asset -> asset.minStage)
            .documentation("Inclusive minimum final stage, with zero leaving the stage unrestricted.")
            .add()
            .documentation("Defines an objective to finish runs with a selected outcome.")
            .build();

    private RunEnding[] endings = new RunEnding[0];
    private String[] results = new String[0];
    private int minStage = 0;

    private LivingWorldQuestsRunEndedQuestAsset() {}

    /** Creates an instance that shares the asset's filters by default. */
    @Override
    public LweQuestProgression.Builder<RunEndedQuestProgression, ?> builder() {
        return LweQuestProgression.Builder.of(new RunEndedQuestProgression(), getId());
    }

    /** Shares the endings filter with quest matching. */
    public RunEnding[] getEndings() {
        return endings.clone();
    }

    /** Shares the results filter with quest matching and reference validation. */
    public String[] getResults() {
        return results.clone();
    }

    /** Shares the min stage filter with quest matching. */
    public int getMinStage() {
        return minStage;
    }
}
