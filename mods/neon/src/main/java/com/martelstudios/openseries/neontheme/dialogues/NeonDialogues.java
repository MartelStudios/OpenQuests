package com.martelstudios.openseries.neontheme.dialogues;

import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import com.martelstudios.opendialogues.services.DialogueService;

import javax.annotation.Nonnull;

/**
 * The dialogue part of the pack: the {@code Neon} display, which dialogues name in their {@code Display}
 * field and server owners pick with {@code /odialogues display}.
 */
public final class NeonDialogues {

    /**
     * The display id.
     */
    public static final String DISPLAY_ID = "Neon";

    private NeonDialogues() {}

    /**
     * Registers the display with the running OpenDialogues. Call it only once OpenDialogues is loaded.
     */
    public static void register() {
        OpenDialoguesPlugin dialogues = OpenDialoguesPlugin.get();
        register(dialogues.getRegistry(), dialogues.getDialogueService());
    }

    /**
     * Registers the display: the OpenDialogues bottom page, drawn in the Neon documents.
     */
    public static void register(@Nonnull DialogueRegistry registry, @Nonnull DialogueService dialogues) {
        registry.registerDisplay(DISPLAY_ID, new PageDisplay(dialogues, NeonDialoguePage::new));
    }
}
