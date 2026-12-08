package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;
import com.hypixel.hytale.server.core.universe.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Where an assignment's occasions come from: a connection, a world entered, a schedule, a plugin
 * event. Who receives the quest is the scope's to say, and whether it is handed out again the
 * policy's.
 */
public abstract class AssignmentSource {

    /**
     * Polymorphic dispatcher: each kind registers under a {@code "Type"} tag, so a plugin can add
     * its own.
     */
    public static final CodecMapCodec<AssignmentSource> CODEC = new CodecMapCodec<>("Type");

    /**
     * Serializes the fields shared by every kind; concrete codecs chain from this.
     */
    public static final BuilderCodec<AssignmentSource> BASE_CODEC = BuilderCodec.abstractBuilder(AssignmentSource.class)
                                                                                .documentation("Defines where an assignment's occasions to offer quests come from.")
                                                                                .build();

    /**
     * An instant occasion is over as it happens, so it is never settled; a lasting one, a period
     * or an event, is handed out once however often its holder is reached during it.
     *
     * @return whether its occasions are over as they happen.
     */
    public abstract boolean instant();

    /**
     * @return whether its occasions happen in a world, which a world scope naming no worlds of
     * its own takes as the one to share the quest in.
     */
    public boolean placed() {
        return false;
    }

    /**
     * @return whether its occasions happen in that world, which is how a scope naming no worlds
     * of its own knows the ones it gathers.
     */
    public boolean happensIn(@Nonnull World world) {
        return false;
    }

    /**
     * @return what is wrong with this source, {@code null} when nothing is, so the assignment is
     * refused as it loads rather than doing nothing in game.
     */
    @Nullable
    public String findInconsistency() {
        return null;
    }
}
