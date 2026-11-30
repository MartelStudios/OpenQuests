package com.martelstudios.openquests.livingworldquests.constraints;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.extension.journal.QuestConstraintRenderer;
import com.martelstudios.openquests.extension.journal.QuestPageContext;

import javax.annotation.Nullable;

/** Tells the player that this quest has the run's remaining time. */
public final class DuringRunRenderer implements QuestConstraintRenderer {

    /** Selects this journal line for run-bound quests. */
    @Override
    public Class<?> getConstraintType() {
        return LivingWorldQuestsDuringRunConstraint.class;
    }

    /** Drops the deadline reminder once the quest is over. */
    @Nullable
    @Override
    public Line describe(QuestPageContext context, QuestConstraint constraint, OpenQuestAsset asset,
                         @Nullable AbstractQuestProgression<?> quest) {
        if (QuestConstraintRenderer.isOver(quest)) return null;
        return Line.of(Message.translation("livingworldquests.quest.constraint.during-run"));
    }
}
