package com.martelstudios.openquests.core.assignments.pick;

import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Every eligible quest the assignment lists, as assignments always did.
 */
public class OpenQuestsAllPick extends AssignmentPick {

    public static final String TYPE = "All";

    public static final BuilderCodec<OpenQuestsAllPick> CODEC = BuilderCodec.builder(OpenQuestsAllPick.class, OpenQuestsAllPick::new, AssignmentPick.BASE_CODEC)
                                                                  .documentation("Hands out every eligible quest of the assignment.")
                                                                  .build();

    @Nonnull
    @Override
    public List<String> choose(@Nonnull List<String> eligible, @Nonnull AssignmentDraw draw) {
        return eligible;
    }

    @Override
    public boolean decidesPerAssignment() {
        return false;
    }
}
