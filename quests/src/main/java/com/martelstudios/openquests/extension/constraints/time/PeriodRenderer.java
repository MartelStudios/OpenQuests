package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.time.Period;
import com.martelstudios.openquests.extension.journal.QuestConstraintRenderer;
import com.martelstudios.openquests.extension.journal.QuestCountdown;
import com.martelstudios.openquests.extension.journal.QuestPageContext;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * How long the current occurrence of the period still runs, counted like a deadline.
 */
public final class PeriodRenderer implements QuestConstraintRenderer {

    @Nonnull
    @Override
    public Class<?> getConstraintType() {
        return OpenQuestsPeriodConstraint.class;
    }

    @Nullable
    @Override
    public Line describe(@Nonnull QuestPageContext context, @Nonnull QuestConstraint constraint, @Nonnull OpenQuestAsset asset, @Nullable AbstractQuestProgression<?> quest) {
        if (QuestConstraintRenderer.isOver(quest)) return null;

        OpenQuestsPeriodConstraint period = (OpenQuestsPeriodConstraint) constraint;
        Period.Occurrence occurrence = period.getPeriod().occurrenceAt(period.getClock().instant(), period.getClock().getZone());
        if (occurrence == null) return null;

        return Line.counting(Message.translation("openquests.page.constraint.period"), new QuestCountdown(occurrence.end(), null));
    }
}
