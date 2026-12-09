package com.martelstudios.openquests.extension.constraints.repeat;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.services.QuestPlayerStateService;
import com.martelstudios.openquests.extension.journal.QuestConstraintRenderer;
import com.martelstudios.openquests.extension.journal.QuestCountdown;
import com.martelstudios.openquests.extension.journal.QuestPageContext;
import com.martelstudios.openquests.extension.journal.QuestPageRows;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;

/**
 * How often the quest can be taken and, while the player is waiting, how long is left. Still drawn
 * on a quest that is over: that is when the wait matters.
 */
public final class CooldownRenderer implements QuestConstraintRenderer {

    private final QuestPlayerStateService playerState;

    public CooldownRenderer(@Nonnull QuestPlayerStateService playerState) {
        this.playerState = playerState;
    }

    @Nonnull
    @Override
    public Class<?> getConstraintType() {
        return OpenQuestsCooldownConstraint.class;
    }

    @Nullable
    @Override
    public Line describe(@Nonnull QuestPageContext context, @Nonnull QuestConstraint constraint, @Nonnull OpenQuestAsset asset, @Nullable AbstractQuestProgression<?> quest) {
        OpenQuestsCooldownConstraint cooldown = (OpenQuestsCooldownConstraint) constraint;
        Message label = Message.translation("openquests.page.constraint.cooldown").param("duration", QuestPageRows.formatDuration(cooldown.getDuration()));

        Instant now = Instant.now();
        Instant availableAt = cooldown.getAvailableAt(playerState.getTally(context.getViewer(), asset.getId()));
        if (availableAt == null || !now.isBefore(availableAt)) return Line.of(label);

        return Line.counting(label, new QuestCountdown(availableAt, "openquests.page.constraint.cooldown.wait"));
    }
}
