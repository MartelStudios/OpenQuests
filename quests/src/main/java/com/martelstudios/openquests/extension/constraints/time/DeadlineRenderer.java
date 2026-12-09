package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.extension.journal.QuestConstraintRenderer;
import com.martelstudios.openquests.extension.journal.QuestCountdown;
import com.martelstudios.openquests.extension.journal.QuestPageContext;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;

/**
 * How long until the moment every quest from the asset ends, counted rather than dated: a date
 * would need the player's time zone, which the server does not know.
 */
public final class DeadlineRenderer implements QuestConstraintRenderer {

    @Nonnull
    @Override
    public Class<?> getConstraintType() {
        return OpenQuestsDeadlineConstraint.class;
    }

    @Nullable
    @Override
    public Line describe(@Nonnull QuestPageContext context, @Nonnull QuestConstraint constraint, @Nonnull OpenQuestAsset asset, @Nullable AbstractQuestProgression<?> quest) {
        if (QuestConstraintRenderer.isOver(quest)) return null;

        Instant now = Instant.now();
        Instant at = ((OpenQuestsDeadlineConstraint) constraint).getAt();
        if (!now.isBefore(at)) return null;

        return Line.counting(Message.translation("openquests.page.constraint.deadline"), new QuestCountdown(at, null));
    }
}
