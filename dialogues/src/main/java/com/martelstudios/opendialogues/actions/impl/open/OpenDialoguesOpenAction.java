package com.martelstudios.opendialogues.actions.impl.open;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.api.DialogueContext;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;

import javax.annotation.Nonnull;

/**
 * Moves the conversation on: the dialogue answered closes and the next one opens in its place,
 * a dialogue or the one a router picks, either written inline or named by id.
 */
public class OpenDialoguesOpenAction extends DialogueAction {

    public static final String TYPE = "Open";

    public static final BuilderCodec<OpenDialoguesOpenAction> CODEC = BuilderCodec.builder(OpenDialoguesOpenAction.class, OpenDialoguesOpenAction::new, DialogueAction.BASE_CODEC)
                                                                             .append(new KeyedCodec<>("Target", OpenDialoguesTarget.CODEC, true), (action, target) -> action.target = target, action -> action.target)
                                                                             .addValidator(Validators.nonNull())
                                                                             .documentation("Dialogue to open, or router whose pick opens, for the next conversation.")
                                                                             .add()
                                                                             .documentation("Replaces the current conversation with another dialogue or the result of a router.")
                                                                             .build();

    private OpenDialoguesTarget target;

    @Override
    public void execute(@Nonnull DialogueContext context) {
        context.dialogues().close(context.player(), context.session().dialogueId());
        if (!context.dialogues().open(context.player(), target, context.session().source())) {
            context.player().sendMessage(Message.raw("No dialogue from '" + (target.getDialogue() != null ? target.getDialogue() : target.getRouter()) + "'."));
        }
    }

    @Nonnull
    @Override
    public OpenDialoguesTarget opens() {
        return target;
    }
}
