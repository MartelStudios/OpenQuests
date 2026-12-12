package com.martelstudios.opendialogues.conditions.impl.time;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.opendialogues.time.Period;

import javax.annotation.Nonnull;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Holds inside a period of days, such as a winter festival every December, so a character can talk
 * about the season only while it lasts.
 */
public class OpenDialoguesPeriodCondition extends DialogueCondition {

    public static final String TYPE = "Period";

    public static final BuilderCodec<OpenDialoguesPeriodCondition> CODEC = BuilderCodec.builder(OpenDialoguesPeriodCondition.class, OpenDialoguesPeriodCondition::new, DialogueCondition.BASE_CODEC)
                                                                          .append(new KeyedCodec<>("Period", Period.CODEC, true), (condition, period) -> condition.period = period, condition -> condition.period)
                                                                          .addValidator(Validators.nonNull())
                                                                          .documentation("Days the condition holds, in the server time zone.")
                                                                          .add()
                                                                          .documentation("Holds inside a period of days, once or repeated every week, month or year.")
                                                                          .build();

    private Period period;

    protected OpenDialoguesPeriodCondition() {}

    @Override
    protected boolean evaluate(@Nonnull ConditionContext context) {
        return period.contains(Instant.now(), ZoneId.systemDefault());
    }

    /**
     * @return whether the condition holds at that moment in that zone, {@code Not} applied.
     */
    boolean holdsAt(@Nonnull Instant now, @Nonnull ZoneId zone) {
        return period.contains(now, zone) != not;
    }
}
