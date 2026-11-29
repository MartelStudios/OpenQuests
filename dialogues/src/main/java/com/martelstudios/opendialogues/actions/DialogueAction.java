package com.martelstudios.opendialogues.actions;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.lookup.CodecMapCodec;
import com.martelstudios.opendialogues.api.DialogueContext;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * What an answer does once picked. Each kind registers under a {@code "Type"} tag through
 * {@link DialogueRegistry#registerAction}, so another mod can add its own.
 */
public abstract class DialogueAction {

    /**
     * Polymorphic dispatcher over every registered kind.
     */
    public static final CodecMapCodec<DialogueAction> CODEC = new CodecMapCodec<>("Type");

    /**
     * Serializes the fields shared by every kind; concrete codecs chain from this.
     */
    public static final BuilderCodec<DialogueAction> BASE_CODEC = BuilderCodec.abstractBuilder(DialogueAction.class)
                                                                              .documentation("Runs an operation when the player selects an answer.")
                                                                              .build();

    /**
     * Runs the action for the player who picked the answer.
     */
    public abstract void execute(@Nonnull DialogueContext context);

    /**
     * Lets a preview of the conversation follow this action without knowing its kind.
     *
     * @return the dialogue or router it opens in place of the one answered, {@code null} for none.
     */
    @Nullable
    public OpenDialoguesTarget opens() {
        return null;
    }
}
