package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.HeldQuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Duration;

/**
 * Turns a counted quest into a combo: the target is to be reached within a window opened by the
 * first action counted, and a window closing short restarts the count. The quest itself never fails.
 */
public class OpenQuestsWithinConstraint extends QuestConstraint {

    public static final BuilderCodec<OpenQuestsWithinConstraint> CODEC = BuilderCodec.builder(OpenQuestsWithinConstraint.class, OpenQuestsWithinConstraint::new, QuestConstraint.BASE_CODEC)
                                                                           .append(new KeyedCodec<>("Seconds", Codec.Units.DURATION_SECONDS, true), (constraint, window) -> constraint.window = window, constraint -> constraint.window)
                                                                           .addValidator(Validators.nonNull())
                                                                           .addValidator(Validators.greaterThan(Duration.ZERO))
                                                                           .documentation("Seconds from the first counted action before an unfinished combo resets.")
                                                                           .add()
                                                                           .documentation("Requires counted actions to reach the target within one combo window.")
                                                                           .build();

    protected Duration window;

    protected OpenQuestsWithinConstraint() {}

    /**
     * @return how long a combo lasts from its first action.
     */
    @Nonnull
    public Duration getWindow() {
        return window;
    }

    /**
     * Only a quest counting actions has a pace to judge; one counting what the player holds is refused.
     */
    @Nullable
    @Override
    public String validate(@Nonnull OpenQuestAsset asset) {
        if (asset instanceof QuantityQuestAsset && !(asset instanceof HeldQuantityQuestAsset)) return null;
        return "Within only fits a quest counting actions, not " + asset.getClass().getSimpleName();
    }
}
