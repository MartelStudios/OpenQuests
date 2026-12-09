package com.martelstudios.openquests.core.assignments.policy;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.core.models.AssignmentRecord;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Whether an occasion hands a holder the quest again. The source says where occasions come from,
 * the scope who they are for; this only weighs what was handed before against what is still running.
 */
public class OpenQuestsAssignmentPolicy {

    public static final BuilderCodec<OpenQuestsAssignmentPolicy> CODEC = BuilderCodec.builder(OpenQuestsAssignmentPolicy.class, OpenQuestsAssignmentPolicy::new)
                                                                           .append(new KeyedCodec<>("PerOccasion", new EnumCodec<>(PerOccasion.class)), (policy, perOccasion) -> { if (perOccasion != null) policy.perOccasion = perOccasion; }, policy -> policy.perOccasion)
                                                                           .documentation("How often one instant occasion hands the quest out, Once by default; a lasting one is handed out once.")
                                                                           .add()
                                                                           .append(new KeyedCodec<>("WhileRunning", new EnumCodec<>(WhileRunning.class)), (policy, whileRunning) -> { if (whileRunning != null) policy.whileRunning = whileRunning; }, policy -> policy.whileRunning)
                                                                           .documentation("What an occasion does while the previous quest chain still runs: Stack (default), Wait or Replace.")
                                                                           .add()
                                                                           .append(new KeyedCodec<>("Max", Codec.INTEGER), (policy, max) -> policy.max = max, policy -> policy.max == 0 ? null : Integer.valueOf(policy.max))
                                                                           .documentation("Maximum handouts of each quest per holder from this assignment, unlimited by default.")
                                                                           .add()
                                                                           .documentation("Defines whether and how often an assignment hands out another quest.")
                                                                           .build();

    @Nonnull
    private PerOccasion perOccasion = PerOccasion.ONCE;

    // Null when unwritten, which a continuation needs to tell from a written Stack
    @Nullable
    private WhileRunning whileRunning;

    /**
     * How many times a holder may be handed the quest by this assignment, {@code 0} for no limit.
     */
    private int max;

    /**
     * The default policy: once per occasion, stacking, no cap.
     */
    public OpenQuestsAssignmentPolicy() {}

    /**
     * Builds a policy in code, as a plugin or a test does without an asset.
     */
    public OpenQuestsAssignmentPolicy(@Nonnull PerOccasion perOccasion, @Nonnull WhileRunning whileRunning, int max) {
        this.perOccasion = perOccasion;
        this.whileRunning = whileRunning;
        this.max = max;
    }

    /**
     * Weighs the cap first, then whether this occasion was handed out already, and only then the
     * running line, which costs a pass over the holder's quests.
     */
    @Nonnull
    public Decision decide(@Nonnull AssignmentHistory history) {
        return isCapped(history.getRecord()) ? Decision.SKIP : decideOccasion(history);
    }

    /**
     * @param record what the holder was handed of one quest, {@code null} for nothing yet
     * @return whether {@code Max} keeps that quest from being handed out again.
     */
    public boolean isCapped(@Nullable AssignmentRecord record) {
        return max > 0 && record != null && record.getCount() >= max;
    }

    /**
     * Whether a draw for this occasion is spent already: a lasting occasion is drawn once, and
     * {@code Once} draws an instant one once. Reads the history's record only, never the line.
     */
    public boolean isOccasionSpent(@Nonnull AssignmentHistory history) {
        return (history.isLasting() || perOccasion == PerOccasion.ONCE) && history.isHandedAlready();
    }

    /**
     * The decision without the cap, for a history read at the assignment level, where the cap
     * still counts per quest.
     */
    @Nonnull
    public Decision decideOccasion(@Nonnull AssignmentHistory history) {
        if ((history.isLasting() || perOccasion == PerOccasion.ONCE) && history.isSeen()) return Decision.SKIP;

        return switch (getWhileRunning()) {
            case STACK -> Decision.HAND_OUT;
            case WAIT -> history.isLineRunning() ? Decision.SKIP : Decision.HAND_OUT;
            case REPLACE -> history.isLineRunning() ? Decision.REPLACE : Decision.HAND_OUT;
        };
    }

    /**
     * @return how often one instant occasion hands the quest out.
     */
    @Nonnull
    public PerOccasion getPerOccasion() {
        return perOccasion;
    }

    /**
     * @return what an occasion does while an earlier line still runs.
     */
    @Nonnull
    public WhileRunning getWhileRunning() {
        return whileRunning == null ? WhileRunning.STACK : whileRunning;
    }

    /**
     * @return whether the asset or the code said what to do while a line runs, Stack included.
     */
    public boolean isWhileRunningWritten() {
        return whileRunning != null;
    }

    /**
     * @return how many times a holder may be handed the quest, {@code 0} for no limit.
     */
    public int getMax() {
        return max;
    }

    /**
     * @return what is wrong with this policy, {@code null} when nothing is.
     */
    @Nullable
    public String findInconsistency() {
        return max < 0 ? "Max cannot be negative" : null;
    }
}
