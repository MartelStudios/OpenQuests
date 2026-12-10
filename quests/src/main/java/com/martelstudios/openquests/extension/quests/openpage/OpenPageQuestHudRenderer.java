package com.martelstudios.openquests.extension.quests.openpage;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.hud.QuestHudContext;
import com.martelstudios.openquests.extension.hud.QuestHudRenderer;
import com.martelstudios.openquests.extension.hud.QuestHudRows;

import javax.annotation.Nonnull;

/**
 * A plain line, plus the key that opens the interface when the asset names one.
 */
public final class OpenPageQuestHudRenderer implements QuestHudRenderer {

    // Its own document: a theme's row lacking the element would disconnect whoever is sent it
    private static final String KEY_DOCUMENT = "OpenQuests/Hud/QuestTrackerKey.ui";

    @Nonnull
    @Override
    public Class<?> getQuestType() {
        return OpenPageQuestProgression.class;
    }

    @Override
    public void render(@Nonnull QuestHudContext context, @Nonnull AbstractQuestProgression<?> quest) {
        String rowSelector = QuestHudRows.appendRow(context, quest);

        String inputAction = ((OpenPageQuestProgression) quest).getAsset().getInputAction();
        if (inputAction == null || quest.getStateFor(context.getViewer()) != QuestState.IN_PROGRESS) return;

        context.getBuilder()
               // The key takes the count's place, at the end of the line
               .set(rowSelector + "#Progress.Visible", false)
               .append(rowSelector + "#Header", KEY_DOCUMENT)
               .set(rowSelector + "#KeyLabel.InputBindingKey", inputAction);
    }
}
