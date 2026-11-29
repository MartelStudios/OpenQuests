package com.martelstudios.openquests.dialogues.actions;

import com.hypixel.hytale.assetstore.codec.ContainedAssetCodec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.api.DialogueContext;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.dialogues.givers.CharacterGiver;

import javax.annotation.Nonnull;

/**
 * Hands the player a new quest from an asset, unless its constraints refuse them. It does not
 * check whether they already hold one: preventing a second grant is the constraints' business.
 * A quest handed out by an NPC carries that NPC as its {@link CharacterGiver}.
 */
public class OpenDialoguesAssignQuestAction extends DialogueAction {

    public static final String TYPE = "AssignQuest";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static final BuilderCodec<OpenDialoguesAssignQuestAction> CODEC = BuilderCodec.builder(OpenDialoguesAssignQuestAction.class, OpenDialoguesAssignQuestAction::new, DialogueAction.BASE_CODEC)
                                                                                  .append(new KeyedCodec<>("Quest", new ContainedAssetCodec<>(OpenQuestAsset.class, OpenQuestAsset.CODEC)), (action, quest) -> action.quest = quest, action -> action.quest)
                                                                                  .addValidator(Validators.nonNull())
                                                                                  .documentation("Quest asset ID or inline asset to assign to the player.")
                                                                                  .add()
                                                                                  .documentation("Assigns a quest to the player when they select this response.")
                                                                                  .build();

    private String quest;

    @Override
    public void execute(@Nonnull DialogueContext context) {
        OpenQuestAsset asset = OpenQuestAsset.getAsset(quest);
        if (asset == null) {
            LOGGER.atWarning().log("Quest '%s' is not loaded, not assigned to %s.", quest, context.player().getUsername());
            return;
        }
        QuestProgressionService progression = OpenQuestsServices.installed().getQuestProgressionService();
        CharacterGiver giver = CharacterGiver.of(context.session().source());
        if (giver == null) progression.assignQuest(asset, context.player().getUuid());
        else progression.assignQuest(asset.builder().giver(giver).build(), context.player().getUuid());
    }

    /**
     * @return the id of the quest asset handed out, for a preview judging whether the player may take it.
     */
    @Nonnull
    public String getQuest() {
        return quest;
    }
}
