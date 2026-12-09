package com.martelstudios.openseries.neonmisttheme.dialogues;

import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.displays.AnswerTints;
import com.martelstudios.opendialogues.displays.impl.page.DialogueCustomPage;
import com.martelstudios.opendialogues.services.DialogueService;
import com.martelstudios.opendialogues.sessions.DialogueSession;

import javax.annotation.Nonnull;

/**
 * A {@link DialogueCustomPage} over a blue mist, its answers without background and lit by an amber band on hover.
 */
public class NeonMistDialoguePage extends DialogueCustomPage {

    private static final String PAGE_DOCUMENT = "NeonMist/Dialogues/NeonMistPage.ui";
    private static final String ANSWER_DOCUMENT = "NeonMist/Dialogues/NeonMistAnswer.ui";

    /**
     * Draws one dialogue in the pack's two documents, which keep the element ids of the OpenDialogues default page.
     */
    public NeonMistDialoguePage(@Nonnull PlayerRef playerRef, @Nonnull DialogueSession session, @Nonnull DialogueService dialogues) {
        super(playerRef, session, dialogues, PAGE_DOCUMENT, ANSWER_DOCUMENT);
    }

    /**
     * The answers have no background to tint: the colour goes to their window mark and leans their hover band.
     */
    @Override
    protected void tint(@Nonnull UICommandBuilder commandBuilder, @Nonnull String answer, @Nonnull Color color) {
        commandBuilder.set(answer + " #BulletCore.Background.Color", AnswerTints.base(color));
        commandBuilder.set(answer + ".Style.Hovered.Background.Color", AnswerTints.band(color));
        commandBuilder.set(answer + ".Style.Pressed.Background.Color", AnswerTints.pressedBand(color));
    }
}
