package com.martelstudios.openquests.core.assignments.pick;

import javax.annotation.Nonnull;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * The draws of one holder on one occasion of an assignment, known in advance: the same inputs give
 * the same chance and the same quest, so a preview draws what the hand-out will. Reads nothing and
 * writes nothing; the caller bumps the draw count.
 */
public final class AssignmentDraw {

    private static final long FNV_OFFSET = 0xcbf29ce484222325L;
    private static final long FNV_PRIME = 0x100000001b3L;

    @Nonnull
    private final SplittableRandom random;

    private AssignmentDraw(long seed) {
        this.random = new SplittableRandom(seed);
    }

    /**
     * Hashed with FNV-1a over the UTF-8 of each part rather than {@code hashCode}, so a seed is the
     * same after a restart and on every server sharing the holder.
     *
     * @param draws how many draws that holder had of the assignment, so the next one draws anew
     */
    @Nonnull
    public static AssignmentDraw seeded(@Nonnull String assignmentId, @Nonnull String holderKey, @Nonnull String occasionKey, int draws) {
        long hash = FNV_OFFSET;
        for (String part : new String[]{assignmentId, holderKey, occasionKey, Integer.toString(draws)}) {
            for (byte b : part.getBytes(StandardCharsets.UTF_8)) hash = (hash ^ (b & 0xff)) * FNV_PRIME;
            // A separator keeps ("ab", "c") apart from ("a", "bc")
            hash = (hash ^ 0xff) * FNV_PRIME;
        }
        return new AssignmentDraw(hash);
    }

    /**
     * Always takes one value, even for a sure chance, so the pick after it does not depend on it.
     *
     * @return whether the chance comes up.
     */
    public boolean hits(double chance) {
        return random.nextDouble() < chance;
    }

    /**
     * @param eligible the quests that may be handed out, in the order the assignment lists them
     * @return the quest drawn by weight, nothing when there is none or the pick hands out every one.
     */
    @Nonnull
    public Optional<String> pick(@Nonnull List<String> eligible, @Nonnull AssignmentPick pick) {
        if (eligible.isEmpty() || !pick.drawsOne()) return Optional.empty();

        double total = 0;
        for (String questAssetId : eligible) total += pick.weightOf(questAssetId);

        double roll = random.nextDouble() * total;
        for (String questAssetId : eligible) {
            roll -= pick.weightOf(questAssetId);
            if (roll < 0) return Optional.of(questAssetId);
        }
        // Rounding may leave a sliver past the last weight
        return Optional.of(eligible.get(eligible.size() - 1));
    }
}
