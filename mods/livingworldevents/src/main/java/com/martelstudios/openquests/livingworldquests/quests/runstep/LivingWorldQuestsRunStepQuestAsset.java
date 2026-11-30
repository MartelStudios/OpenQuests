package com.martelstudios.openquests.livingworldquests.quests.runstep;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunStep;

/** Lets authors ask players to reach a milestone during a run. */
public final class LivingWorldQuestsRunStepQuestAsset extends LivingWorldQuestsQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsRunStepQuestAsset> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRunStepQuestAsset.class, LivingWorldQuestsRunStepQuestAsset::new, LivingWorldQuestsQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Step", new EnumCodec<>(RunStep.class), true), (asset, value) -> asset.step = value, asset -> asset.step)
            .addValidator(Validators.nonNull())
            .documentation("Milestone that must hold for this quest to count.")
            .add()
            .append(new KeyedCodec<>("Boss", Codec.STRING), (asset, value) -> asset.boss = value, asset -> asset.boss)
            .metadata(DataSets.BOSS_AUTOCOMPLETE)
            .documentation("Boss ID for BossMade or BossDead, with ALL accepting any named boss and omission counting the first boss.")
            .add()
            .append(new KeyedCodec<>("MinValue", Codec.INTEGER), (asset, value) -> asset.minValue = value, asset -> asset.minValue)
            .documentation("Inclusive numeric value required for the step, unset by default.")
            .add()
            .append(new KeyedCodec<>("Value", Codec.STRING), (asset, value) -> asset.value = value, asset -> asset.value)
            .documentation("Exact step value to match, unset by default.")
            .add()
            .validator((asset, results) -> {
                if (asset.minValue != null && asset.value != null) results.fail("Choose either MinValue or Value.");
                if (asset.boss != null && asset.step != RunStep.BOSS_MADE && asset.step != RunStep.BOSS_DEAD) {
                    results.fail("The Boss field requires BossMade or BossDead.");
                }
            })
            .documentation("Defines an objective to reach a milestone during a run.")
            .build();

    private RunStep step;
    private String boss;
    private Integer minValue;
    private String value;

    private LivingWorldQuestsRunStepQuestAsset() {}

    /** Creates an instance that shares the asset's filters by default. */
    @Override
    public LweQuestProgression.Builder<RunStepQuestProgression, ?> builder() {
        return LweQuestProgression.Builder.of(new RunStepQuestProgression(), getId());
    }

    /** Shares the step filter with quest matching. */
    public RunStep getStep() {
        return step;
    }

    /** Shares the boss filter with quest matching. */
    public String getBoss() {
        return boss;
    }

    /** Shares the min value filter with quest matching. */
    public Integer getMinValue() {
        return minValue;
    }

    /** Shares the value filter with quest matching. */
    public String getValue() {
        return value;
    }
}
