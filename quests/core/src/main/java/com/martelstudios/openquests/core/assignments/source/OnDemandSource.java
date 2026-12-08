package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.builder.BuilderCodec;

/**
 * When something asks for it: an item used, a dialogue answer, a reward paid. No event of its own
 * brings an occasion, so no arrival catches anyone up on it.
 */
public class OnDemandSource extends AssignmentSource {

    public static final String TYPE = "OnDemand";

    public static final BuilderCodec<OnDemandSource> CODEC = BuilderCodec.builder(OnDemandSource.class, OnDemandSource::new, AssignmentSource.BASE_CODEC)
                                                                          .documentation("Offers quests when an item, a dialogue answer or a reward asks for this assignment.")
                                                                          .build();

    /** A use is over once it is made. */
    @Override
    public boolean instant() {
        return true;
    }
}
