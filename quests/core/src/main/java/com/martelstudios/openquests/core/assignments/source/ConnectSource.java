package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.builder.BuilderCodec;

/**
 * As a player connects, wherever they arrive.
 */
public class ConnectSource extends AssignmentSource {

    public static final String TYPE = "Connect";

    public static final BuilderCodec<ConnectSource> CODEC = BuilderCodec.builder(ConnectSource.class, ConnectSource::new, AssignmentSource.BASE_CODEC)
                                                                         .documentation("Offers quests when a player connects to the server.")
                                                                         .build();

    /** A connection is over once the player is in. */
    @Override
    public boolean instant() {
        return true;
    }
}
