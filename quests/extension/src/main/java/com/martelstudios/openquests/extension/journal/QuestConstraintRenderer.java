package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * How one constraint type tells the player about itself in the journal, as one line or none.
 * Registered the way a reward type registers its own; the asset can still put its own words on the
 * line through the constraint's {@code DescriptionKey}.
 */
public interface QuestConstraintRenderer {

    /**
     * @return the constraint class this renders. Subclasses fall back to it.
     */
    @Nonnull
    Class<?> getConstraintType();

    /**
     * @param quest the run the journal is showing, {@code null} for an asset the player has not
     * been handed yet
     * @return the line, or {@code null} for a rule that no longer concerns the player, such as the
     * time left on a quest that is over.
     */
    @Nullable
    Line describe(@Nonnull QuestPageContext context, @Nonnull QuestConstraint constraint, @Nonnull OpenQuestAsset asset, @Nullable AbstractQuestProgression<?> quest);

    /**
     * @return {@code true} for a run that ended, which is where a rule on how a quest runs stops
     * being worth a line.
     */
    static boolean isOver(@Nullable AbstractQuestProgression<?> quest) {
        return quest != null && quest.isCompleted();
    }

    /**
     * A label on the left and, when the rule has a figure to give, that figure on the right. A
     * figure counting down is given as a countdown rather than a value, and keeps running.
     *
     * @param label       what the rule asks, or for a requirement the quests waited on
     * @param value       the figure, or for a requirement what is asked of those quests
     * @param countdown   a figure counting down, drawn in place of {@code value}
     * @param requirement whether the line reads as a sentence about other quests
     * @param link        the quest the requirement's names open, {@code null} for none
     */
    record Line(@Nonnull Message label, @Nullable Message value, @Nullable QuestCountdown countdown,
                boolean requirement, @Nullable String link) {

        /**
         * A rule line, read as a label and its figure.
         */
        public Line(@Nonnull Message label, @Nullable Message value, @Nullable QuestCountdown countdown) {
            this(label, value, countdown, false, null);
        }

        public Line(@Nonnull Message label, @Nullable Message value) {
            this(label, value, null);
        }

        /**
         * @param quests the quests waited on, named
         * @param link the quest or asset id the names lead to, {@code null} for names leading nowhere
         * @param state what is asked of them, read after their names
         * @return a line read as a sentence, "Requires: the quests finished", whose names open the quest.
         */
        @Nonnull
        public static Line requiring(@Nonnull Message quests, @Nullable String link, @Nonnull Message state) {
            return new Line(quests, state, null, true, link);
        }

        /**
         * @return a line that is only a label, for a rule with no figure to give.
         */
        @Nonnull
        public static Line of(@Nonnull Message label) {
            return new Line(label, null);
        }

        /**
         * @return a line whose figure the open journal keeps counting down.
         */
        @Nonnull
        public static Line counting(@Nonnull Message label, @Nonnull QuestCountdown countdown) {
            return new Line(label, null, countdown);
        }
    }
}
