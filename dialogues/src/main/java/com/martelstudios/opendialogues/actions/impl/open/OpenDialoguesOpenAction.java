package com.martelstudios.opendialogues.actions.impl.open;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.api.DialogueContext;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Moves the conversation on: the dialogue answered closes and the next one opens in its place,
 * a dialogue or the one a router picks, either written inline or named by id.
 */
public class OpenDialoguesOpenAction extends DialogueAction {

    public static final String TYPE = "Open";

    public static final BuilderCodec<OpenDialoguesOpenAction> CODEC = BuilderCodec.builder(OpenDialoguesOpenAction.class, OpenDialoguesOpenAction::new, DialogueAction.BASE_CODEC)
                                                                             .append(new KeyedCodec<>("Dialogue", OpenDialogueAsset.CONTAINED_CODEC), (action, dialogue) -> action.dialogue = dialogue, action -> action.dialogue)
                                                                             .documentation("Dialogue asset ID or inline asset to open directly.")
                                                                             .add()
                                                                             .append(new KeyedCodec<>("Router", OpenDialogueRouterAsset.CONTAINED_CODEC), (action, router) -> action.router = router, action -> action.router)
                                                                             .documentation("Router asset ID or inline asset to resolve for the next conversation.")
                                                                             .add()
                                                                             .validator((action, results) -> {
                                                                                 if ((action.dialogue == null) == (action.router == null)) {
                                                                                     results.fail("Exactly one of Dialogue or Router must be set");
                                                                                 }
                                                                             })
                                                                             .documentation("Replaces the current conversation with another dialogue or the result of a router.")
                                                                             .build();

    @Nullable
    private String dialogue;

    @Nullable
    private String router;

    @Override
    public void execute(@Nonnull DialogueContext context) {
        context.dialogues().close(context.player(), context.session().dialogueId());
        if (!context.dialogues().open(context.player(), OpenDialoguesTarget.of(dialogue, router), context.session().source())) {
            context.player().sendMessage(Message.raw("No dialogue from '" + (dialogue != null ? dialogue : router) + "'."));
        }
    }

    @Nonnull
    @Override
    public OpenDialoguesTarget opens() {
        return OpenDialoguesTarget.of(dialogue, router);
    }
}
