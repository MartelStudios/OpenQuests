package com.martelstudios.openquests.core.assignments.pick;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Which of an assignment's quests a holder is handed on one occasion: all of them, or one drawn.
 */
public abstract class AssignmentPick {

    /**
     * Polymorphic dispatcher: each kind registers under a {@code "Type"} tag.
     */
    public static final CodecMapCodec<AssignmentPick> CODEC = new CodecMapCodec<>("Type");

    /**
     * Serializes the fields shared by every kind; concrete codecs chain from this.
     */
    public static final BuilderCodec<AssignmentPick> BASE_CODEC = BuilderCodec.abstractBuilder(AssignmentPick.class)
                                                                              .documentation("Defines which of an assignment's quests are handed out on one occasion.")
                                                                              .build();

    /**
     * @return whether one quest is drawn rather than every eligible one handed out.
     */
    public abstract boolean drawsOne();

    /**
     * @return the weight of that quest in a draw, {@code 1} unless written otherwise.
     */
    public double weightOf(@Nonnull String questAssetId) {
        return 1;
    }

    /**
     * @param questAssetIds the quests the assignment lists
     * @return what is wrong with this pick, {@code null} when nothing is.
     */
    @Nullable
    public String findInconsistency(@Nonnull String[] questAssetIds) {
        return null;
    }
}
