package com.martelstudios.openquests.dialogues.conditions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.dialogues.quests.deliver.Deliveries;
import com.martelstudios.openquests.dialogues.quests.deliver.DeliveryTake;

import javax.annotation.Nonnull;

/**
 * Holds when the player carries all, some, any or none of what their running delivery of an asset
 * still misses, counted as a delivery would take it.
 */
public class OpenDialoguesDeliveryCondition extends DialogueCondition {

    public static final String TYPE = "Delivery";

    /**
     * How much of what a delivery still misses the player carries.
     */
    public enum Carried {
        All, Some, None, Any;

        /**
         * @param found what {@link #classify} gave, never {@code Any}.
         * @return whether this wanted amount accepts it: {@code Any} accepts all or some.
         */
        public boolean accepts(@Nonnull Carried found) {
            return this == Any ? found != None : this == found;
        }
    }

    public static final BuilderCodec<OpenDialoguesDeliveryCondition> CODEC = BuilderCodec.builder(OpenDialoguesDeliveryCondition.class, OpenDialoguesDeliveryCondition::new, DialogueCondition.BASE_CODEC)
                                                                                         .append(new KeyedCodec<>("Quest", Codec.STRING), (condition, quest) -> condition.quest = quest, condition -> condition.quest)
                                                                                         .addValidator(Validators.nonNull())
                                                                                         .documentation("Asset ID of the delivery quest to check.")
                                                                                         .add()
                                                                                         .append(new KeyedCodec<>("Carried", new EnumCodec<>(Carried.class)), (condition, carried) -> condition.carried = carried, condition -> condition.carried)
                                                                                         .documentation("All, Some, Any (all or some) or None of the still missing items, All by default.")
                                                                                         .add()
                                                                                         .documentation("Holds when the player carries all, some or none of what a running delivery still misses.")
                                                                                         .build();

    protected String quest;

    @Nonnull
    protected Carried carried = Carried.All;

    protected OpenDialoguesDeliveryCondition() {}

    /**
     * Does not hold off the player's world thread, nor without a running quest of that asset.
     */
    @Override
    protected boolean evaluate(@Nonnull ConditionContext context) {
        if (context.player() == null || !context.canReadEntity()) return false;
        int[][] plan = Deliveries.plan(OpenQuestsServices.installed().getQuestProgressionService(), context.store(), context.entity(), context.player().getUuid(), quest);
        return plan != null && carried.accepts(classify(plan[0], plan[1]));
    }

    /**
     * @param covered how many of each item a delivery would take now.
     * @param missing how many of each item the quest still misses.
     */
    @Nonnull
    public static Carried classify(@Nonnull int[] covered, @Nonnull int[] missing) {
        int total = 0;
        for (int amount : covered) total += amount;
        if (total == 0) return Carried.None;
        return DeliveryTake.whole(covered, missing) ? Carried.All : Carried.Some;
    }
}
