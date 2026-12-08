package com.martelstudios.openquests.extension.quests.quantity;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.hud.QuestHudContext;
import com.martelstudios.openquests.extension.hud.QuestHudRenderer;
import com.martelstudios.openquests.extension.hud.QuestHudRows;
import com.hypixel.hytale.server.core.Message;

import javax.annotation.Nonnull;
import java.time.Duration;
import java.time.Instant;

/**
 * A plain line plus the counter. Registered on the base type, so every quest that counts something
 * shares it.
 */
public final class QuantityQuestHudRenderer implements QuestHudRenderer {

    @Nonnull
    @Override
    public Class<?> getQuestType() {
        return QuantityQuestProgression.class;
    }

    @Override
    public void render(@Nonnull QuestHudContext context, @Nonnull AbstractQuestProgression<?> quest) {
        var quantityQuest = (QuantityQuestProgression<?>) quest;
        String rowSelector = QuestHudRows.appendRow(context, quest);

        // Struck through with the title once done, as a ticked line of a list
        Message count = Message.raw(quantityQuest.getCurrentQuantity() + "/" + quantityQuest.getTargetQuantity())
                               .strikethrough(quest.getStateFor(context.getViewer()) == QuestState.SUCCESSFUL);
        context.getBuilder().set(rowSelector + "#Progress.TextSpans", count);

        // Drawn again as the combo window closes, so the count is seen dropping
        Instant comboEndsAt = quantityQuest.getComboEndsAt();
        long untilEnd = comboEndsAt == null ? 0 : Duration.between(Instant.now(), comboEndsAt).toMillis();
        if (untilEnd > 0) context.refreshWithin(untilEnd);
    }
}
