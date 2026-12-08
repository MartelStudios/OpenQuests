package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;

/**
 * Whoever an assignment hands a quest to: one player, or a world, a group of worlds or the server
 * shared by many. The assignment decides the same way for all; only where the records live and how
 * a quest reaches them differ.
 */
public interface AssignmentHolder {

    /**
     * @return the holder's key, the same as its index: {@code player:<uuid>},
     * {@code world:<uuid>}, {@code universe}.
     */
    @Nonnull
    String getKey();

    /**
     * @return what that assignment already handed this holder of that quest, {@code null} if
     * nothing yet.
     */
    @Nullable
    AssignmentRecord getRecord(@Nonnull String assignmentId, @Nonnull String questAssetId);

    /**
     * @return the quests this holder takes part in, those that ended included.
     */
    @Nonnull
    Collection<AbstractQuestProgression<?>> getQuests();

    /**
     * @return whether the quest is still running as far as this holder goes: a player who gave it
     * up is done with it, whatever the others do.
     */
    boolean isRunning(@Nonnull AbstractQuestProgression<?> quest);

    /**
     * Hands a new quest out and writes the record down, both or neither.
     *
     * @param expected the record read before deciding, which must still be the one stored
     * @return {@code false} if the quest was refused or another server handed this occasion out first.
     */
    boolean handOut(@Nonnull AbstractQuestProgression<?> quest, @Nonnull String assignmentId, @Nonnull String questAssetId, @Nullable AssignmentRecord expected, @Nonnull AssignmentRecord next);

    /**
     * Writes a record with no quest handed out, as a draw does, conditionally like a hand-out.
     *
     * @param expected the record read before deciding, which must still be the one stored
     * @return {@code false} if another server wrote it first.
     */
    boolean writeRecord(@Nonnull String assignmentId, @Nonnull String questAssetId, @Nullable AssignmentRecord expected, @Nonnull AssignmentRecord next);

    /**
     * Asked before a draw, so one that may not be carried out is not drawn: a shared holder lays no
     * constraint on creating a quest, only on joining it.
     *
     * @return whether a new quest from that asset may be handed to this holder now.
     */
    default boolean isEligible(@Nonnull OpenQuestAsset asset) {
        return true;
    }

    /**
     * Reads again what a refused hand-out may have been refused over: another server writing first.
     *
     * @return whether anything was read again, so that deciding once more may come out otherwise.
     * A player refused by their constraints stays refused.
     */
    boolean refresh();
}
