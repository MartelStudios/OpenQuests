package com.martelstudios.openquests.livingworldquests.conditions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Function;

/** Lets a character react to a Living World Events run going on in the player's world. */
public final class LivingWorldQuestsRunActiveCondition extends DialogueCondition {

    public static final String TYPE = "LivingWorldQuestsRunActive";

    public static final BuilderCodec<LivingWorldQuestsRunActiveCondition> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRunActiveCondition.class, LivingWorldQuestsRunActiveCondition::new,
                DialogueCondition.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (condition, event) -> condition.event = event, condition -> condition.event)
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the event whose run must be going on, defaulting to ALL.")
            .add()
            .append(new KeyedCodec<>("Step", new EnumCodec<>(RunStep.class)), (condition, step) -> condition.step = step, condition -> condition.step)
            .documentation("Milestone the run must have reached, unset by default.")
            .add()
            .append(new KeyedCodec<>("Boss", Codec.STRING), (condition, boss) -> condition.boss = boss, condition -> condition.boss)
            .metadata(DataSets.BOSS_AUTOCOMPLETE)
            .documentation("Boss ID for BossMade or BossDead, with ALL accepting any named boss and omission meaning the first boss.")
            .add()
            .append(new KeyedCodec<>("MinValue", Codec.INTEGER), (condition, min) -> condition.minValue = min, condition -> condition.minValue)
            .documentation("Inclusive minimum value for a numeric milestone, unset by default.")
            .add()
            .documentation("Checks whether a Living World Events run is going on in the player's world.")
            .build();

    private String event = AnyValue.ALL;
    @Nullable
    private RunStep step;
    @Nullable
    private String boss;
    @Nullable
    private Integer minValue;

    private LivingWorldQuestsRunActiveCondition() {}

    /** Runs are readable from any thread, so only the player's world is needed. */
    @Override
    protected boolean evaluate(@Nonnull ConditionContext context) {
        if (context.store() == null) return false;

        String world = context.store().getExternalData().getWorld().getName();
        return LweConditionSource.current()
            .map(source -> LweConditionChecks.runActive(source, world, event, step, boss, minValue))
            .orElse(false);
    }

    /** Catches filters that need a milestone to mean anything. */
    @Nullable
    @Override
    public String validate(@Nonnull Function<String, OpenDialogueAsset> dialogues) {
        if (minValue != null && step == null) return "MinValue requires a Step.";
        if (boss != null && step != RunStep.BOSS_MADE && step != RunStep.BOSS_DEAD) return "Boss requires BossMade or BossDead.";
        return null;
    }
}
