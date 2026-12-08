package com.martelstudios.openquests.core.assignments.pick;

import com.hypixel.hytale.codec.builder.BuilderCodec;

/**
 * Every eligible quest the assignment lists, as assignments always did.
 */
public class AllPick extends AssignmentPick {

    public static final String TYPE = "All";

    public static final BuilderCodec<AllPick> CODEC = BuilderCodec.builder(AllPick.class, AllPick::new, AssignmentPick.BASE_CODEC)
                                                                  .documentation("Hands out every eligible quest of the assignment.")
                                                                  .build();

    @Override
    public boolean drawsOne() {
        return false;
    }
}
