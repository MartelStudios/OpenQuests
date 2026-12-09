package com.martelstudios.openseries.neontheme.dialogues;

import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opendialogues.displays.AnswerTints;
import com.martelstudios.opendialogues.displays.impl.page.DialogueCustomPage;
import com.martelstudios.opendialogues.services.DialogueService;
import com.martelstudios.opendialogues.sessions.DialogueSession;

import javax.annotation.Nonnull;

/**
 * A {@link DialogueCustomPage} over a blue mist, its answers without background and lit by a blue band on hover.
 */
public class NeonDialoguePage extends DialogueCustomPage {

    private static final String PAGE_DOCUMENT = "Neon/Dialogues/NeonPage.ui";
    private static final String ANSWER_DOCUMENT = "Neon/Dialogues/NeonAnswer.ui";

    /**
     * Draws one dialogue in the pack's two documents, which keep the element ids of the OpenDialogues default page.
     */
    public NeonDialoguePage(@Nonnull PlayerRef playerRef, @Nonnull DialogueSession session, @Nonnull DialogueService dialogues) {
        super(playerRef, session, dialogues, PAGE_DOCUMENT, ANSWER_DOCUMENT);
    }

    /**
     * The answers have no background to tint: the colour goes to their window mark and leans their hover band.
     */
    @Override
    protected void tint(@Nonnull UICommandBuilder commandBuilder, @Nonnull String answer, @Nonnull Color color) {
        commandBuilder.set(answer + " #BulletCore.Background.Color", AnswerTints.base(color));
        commandBuilder.set(answer + ".Style.Hovered.Background.Color", band(color, 100));
        commandBuilder.set(answer + ".Style.Pressed.Background.Color", band(color, 133));
    }

    /**
     * {@code AnswerTints.band} leaning from this theme's blue, where OpenDialogues leans from gold.
     */
    @Nonnull
    static String band(@Nonnull Color color, int percent) {
        return String.format("#%02x%02x%02x", lean(0x14, color.red, percent), lean(0x50, color.green, percent), lean(0x6b, color.blue, percent));
    }

    private static int lean(int blue, byte channel, int percent) {
        return Math.min(255, (blue + Byte.toUnsignedInt(channel) * 3 / 5) / 2 * percent / 100);
    }
}
