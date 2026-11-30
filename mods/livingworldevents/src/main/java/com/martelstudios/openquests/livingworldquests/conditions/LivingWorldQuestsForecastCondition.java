package com.martelstudios.openquests.livingworldquests.conditions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;
import java.util.function.Function;

/** Lets a character talk about what Living World Events foresees in the player's world. */
public final class LivingWorldQuestsForecastCondition extends DialogueCondition {

    public static final String TYPE = "LivingWorldQuestsForecast";

    public static final BuilderCodec<LivingWorldQuestsForecastCondition> CODEC =
        BuilderCodec.builder(LivingWorldQuestsForecastCondition.class, LivingWorldQuestsForecastCondition::new,
                DialogueCondition.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (condition, event) -> condition.event = event, condition -> condition.event)
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the event whose forecast is checked.")
            .add()
            .append(new KeyedCodec<>("Kinds", new ArrayCodec<>(new EnumCodec<>(ForecastKind.class), ForecastKind[]::new)),
                (condition, kinds) -> condition.kinds = kinds, condition -> condition.kinds)
            .documentation("Forecast kinds that hold, with an empty list accepting any kind.")
            .add()
            .append(new KeyedCodec<>("MinChance", Codec.DOUBLE), (condition, min) -> condition.minChance = min, condition -> condition.minChance)
            .documentation("Inclusive minimum chance from 0 to 1, which only Chance, Called and Overdue forecasts carry, unset by default.")
            .add()
            .documentation("Checks the Living World Events forecast of an event in the player's world.")
            .build();

    @Nullable
    private String event;
    private ForecastKind[] kinds = new ForecastKind[0];
    @Nullable
    private Double minChance;

    private LivingWorldQuestsForecastCondition() {}

    /** Fails off the player's world thread, where LWE cannot read forecasts. */
    @Override
    protected boolean evaluate(@Nonnull ConditionContext context) {
        if (!context.canReadEntity()) return false;

        var world = context.store().getExternalData().getWorld();
        var spec = new ForecastSpec(event, Set.of(kinds), minChance);
        return LweConditionSource.current().map(source -> LweConditionChecks.forecast(source, world, spec)).orElse(false);
    }

    /** Catches a missing event and a chance outside LWE's range. */
    @Nullable
    @Override
    public String validate(@Nonnull Function<String, OpenDialogueAsset> dialogues) {
        if (event == null) return "Event is required.";
        if (minChance != null && (minChance < 0 || minChance > 1)) return "MinChance must be between 0 and 1.";
        return null;
    }
}
