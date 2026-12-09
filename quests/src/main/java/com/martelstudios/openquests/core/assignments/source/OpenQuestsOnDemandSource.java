package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.universe.world.World;

import javax.annotation.Nonnull;

/**
 * When something asks for it: an item used, a dialogue answer, a reward paid. No event of its own
 * brings an occasion, so no arrival catches anyone up on it.
 */
public class OpenQuestsOnDemandSource extends AssignmentSource {

    public static final String TYPE = "OnDemand";

    public static final BuilderCodec<OpenQuestsOnDemandSource> CODEC = BuilderCodec.builder(OpenQuestsOnDemandSource.class, OpenQuestsOnDemandSource::new, AssignmentSource.BASE_CODEC)
                                                                          .documentation("Offers quests when an item, a dialogue answer or a reward asks for this assignment.")
                                                                          .build();

    /** A use is over once it is made. */
    @Override
    public boolean instant() {
        return true;
    }

    /** An item or an answer is used where the player stands, the world a world scope shares the quest in. */
    @Override
    public boolean placed() {
        return true;
    }

    /** Anything can be used in any world, so a group naming no worlds gathers them all. */
    @Override
    public boolean happensIn(@Nonnull World world) {
        return true;
    }
}
