package com.martelstudios.openquests.core.assignments.pick;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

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
     * @param eligible the quests that may be handed out, in the order the assignment lists them
     * @return the quests handed out, drawing from {@code draw} only when the pick needs chance.
     */
    @Nonnull
    public abstract List<String> choose(@Nonnull List<String> eligible, @Nonnull AssignmentDraw draw);

    /**
     * @return whether the policy is weighed once for the whole assignment rather than per quest,
     * since its quests compete for one hand-out.
     */
    public abstract boolean decidesPerAssignment();

    /**
     * @param questAssetIds the quests the assignment lists
     * @return what is wrong with this pick, {@code null} when nothing is.
     */
    @Nullable
    public String findInconsistency(@Nonnull String[] questAssetIds) {
        return null;
    }
}
