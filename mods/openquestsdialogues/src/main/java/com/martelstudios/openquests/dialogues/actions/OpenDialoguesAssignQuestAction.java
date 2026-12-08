package com.martelstudios.openquests.dialogues.actions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.api.DialogueContext;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.utils.V5Fields;
import com.martelstudios.openquests.dialogues.givers.CharacterGiver;

import javax.annotation.Nonnull;

/**
 * Hands the player quests through an {@code OnDemand} assignment, which decides whether they get
 * one: its policy, chance and the quests' constraints. A quest handed out by an NPC carries that
 * NPC as its {@link CharacterGiver}.
 */
public class OpenDialoguesAssignQuestAction extends DialogueAction {

    public static final String TYPE = "AssignQuest";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static final BuilderCodec<OpenDialoguesAssignQuestAction> CODEC = BuilderCodec.builder(OpenDialoguesAssignQuestAction.class, OpenDialoguesAssignQuestAction::new, DialogueAction.BASE_CODEC)
                                                                                  .append(new KeyedCodec<>("Quest", Codec.STRING), (action, quest) -> action.v5Quest = quest, action -> action.v5Quest)
                                                                                  .addValidator(V5Fields.movedInV6("AssignQuest.Quest is now Assignment (an OnDemand assignment)"))
                                                                                  .documentation("Removed in v6: write Assignment.")
                                                                                  .add()
                                                                                  .append(new KeyedCodec<>("Assignment", OpenQuestAssignment.CONTAINED_CODEC), (action, assignment) -> action.assignment = assignment, action -> action.assignment)
                                                                                  .addValidator(Validators.nonNull())
                                                                                  .documentation("OnDemand assignment handing the quests out, by id or written inline.")
                                                                                  .add()
                                                                                  .documentation("Assigns quests to the player when they select this response.")
                                                                                  .build();

    private String assignment;

    private String v5Quest;

    @Override
    public void execute(@Nonnull DialogueContext context) {
        OpenQuestAssignment asset = OpenQuestAssignment.getAsset(assignment);
        Occasion use = Occasion.usedBy(context.player());
        if (asset == null || use == null) {
            LOGGER.atWarning().log("Assignment '%s' is not loaded or %s is between worlds: nothing assigned.", assignment, context.player().getUsername());
            return;
        }
        OpenQuestsServices.installed().getQuestAssignmentService().assignOnDemand(asset, use.givenBy(CharacterGiver.of(context.session().source())));
    }

    /**
     * @return the id of the assignment, generated for one written inline.
     */
    @Nonnull
    public String getAssignment() {
        return assignment;
    }
}
