package com.martelstudios.openquests.extension.constraints.death;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.constraints.QuestConstraint;

/**
 * Fails the quest the moment one of its players dies. A shared quest fails for everyone holding
 * it: the group was meant to get through together.
 */
public class OpenQuestsFailOnDeathConstraint extends QuestConstraint {

    public static final BuilderCodec<OpenQuestsFailOnDeathConstraint> CODEC = BuilderCodec.builder(OpenQuestsFailOnDeathConstraint.class, OpenQuestsFailOnDeathConstraint::new, QuestConstraint.BASE_CODEC)
                                                                                .documentation("Fails the quest when one of its holders dies.")
                                                                                .build();

    protected OpenQuestsFailOnDeathConstraint() {}
}
