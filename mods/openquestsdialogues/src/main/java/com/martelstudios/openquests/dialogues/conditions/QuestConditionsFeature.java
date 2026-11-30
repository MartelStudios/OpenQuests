package com.martelstudios.openquests.dialogues.conditions;

import com.martelstudios.opendialogues.OpenDialoguesPlugin;

/**
 * Dialogue conditions judging the player's quests.
 */
public final class QuestConditionsFeature {

    private QuestConditionsFeature() {}

    /**
     * Registers the conditions with OpenDialogues, which sets up before this plugin.
     */
    public static void register() {
        OpenDialoguesPlugin.get().getRegistry().registerCondition(OpenDialoguesRequiresQuestCondition.TYPE, OpenDialoguesRequiresQuestCondition.class, OpenDialoguesRequiresQuestCondition.CODEC);
        OpenDialoguesPlugin.get().getRegistry().registerCondition(OpenDialoguesQuestCooldownCondition.TYPE, OpenDialoguesQuestCooldownCondition.class, OpenDialoguesQuestCooldownCondition.CODEC);
        OpenDialoguesPlugin.get().getRegistry().registerCondition(OpenDialoguesDeliveryCondition.TYPE, OpenDialoguesDeliveryCondition.class, OpenDialoguesDeliveryCondition.CODEC);
    }
}
