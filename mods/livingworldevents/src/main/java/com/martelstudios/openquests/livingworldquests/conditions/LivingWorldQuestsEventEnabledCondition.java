package com.martelstudios.openquests.livingworldquests.conditions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Function;

/** Keeps a character from mentioning an event the server owner switched off. */
public final class LivingWorldQuestsEventEnabledCondition extends DialogueCondition {

    public static final String TYPE = "LivingWorldQuestsEventEnabled";

    public static final BuilderCodec<LivingWorldQuestsEventEnabledCondition> CODEC =
        BuilderCodec.builder(LivingWorldQuestsEventEnabledCondition.class, LivingWorldQuestsEventEnabledCondition::new,
                DialogueCondition.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (condition, event) -> condition.event = event, condition -> condition.event)
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the event that must exist and be enabled.")
            .add()
            .documentation("Checks whether a Living World Events event exists and is enabled.")
            .build();

    @Nullable
    private String event;

    private LivingWorldQuestsEventEnabledCondition() {}

    /** The event catalog is server wide and readable from any thread. */
    @Override
    protected boolean evaluate(@Nonnull ConditionContext context) {
        return LweConditionSource.current().map(source -> LweConditionChecks.eventEnabled(source, event)).orElse(false);
    }

    /** Catches a missing event. */
    @Nullable
    @Override
    public String validate(@Nonnull Function<String, OpenDialogueAsset> dialogues) {
        return event == null ? "Event is required." : null;
    }
}
