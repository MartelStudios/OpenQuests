package com.martelstudios.openquests.extension.hud;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;

/**
 * The look of a plain line. A renderer is free to ignore all of this and append its own document,
 * but a quest that only has a title to show gets it from here.
 */
public final class QuestHudRows {
    /** @deprecated a theme may replace it: ask {@link QuestHudContext#document} for {@link HudDocuments#ROW}. */
    @Deprecated
    public static final String ROW_DOCUMENT = "OpenQuests/Hud/QuestTrackerRow.ui";

    // The values of @ColorGoldHighlight, @ColorButtonText and @ColorDisabled, which the documents
    // import from Common.ui. Repeated here because the completed switch happens at runtime, and a
    // .ui named expression only exists at parse time.
    public static final String COLOR_TITLE = "#E8A93B";
    public static final String COLOR_PROGRESS = "#bfcdd5";
    public static final String COLOR_COMPLETE = "#797b7c";

    private QuestHudRows() {}

    /**
     * Draws a quest through its renderer, or as a plain title line if its type registered none: an
     * unknown type is worth less on screen than nothing at all.
     */
    public static void render(@Nonnull QuestHudContext context, @Nonnull AbstractQuestProgression<?> quest) {
        QuestHudRenderer renderer = QuestHudService.resolve(quest);

        if (renderer == null) appendRow(context, quest);
        else renderer.render(context, quest);
    }

    /**
     * Appends a title line, using any document that carries the same {@code #Title}, {@code
     * #Progress} and icon names. A quest that ended greys out either way; which mark it takes is
     * what says whether it was worth anything.
     *
     * @param state how it stands, or {@code null} for one that ended with nobody able to say how,
     *              which greys out and takes no mark.
     * @return the selector of the line, for whatever the caller wants to add to it.
     */
    @Nonnull
    public static String appendRow(@Nonnull QuestHudContext context, @Nonnull String documentPath, @Nonnull Message title, @Nullable QuestState state) {
        String rowSelector = context.appendRow(documentPath);
        boolean completed = state != QuestState.IN_PROGRESS;

        context.getBuilder()
               .set(rowSelector + "#Title.TextSpans", title)
               .set(rowSelector + "#Title.Style.TextColor", completed ? COLOR_COMPLETE : COLOR_TITLE)
               .set(rowSelector + "#Progress.Style.TextColor", completed ? COLOR_COMPLETE : COLOR_PROGRESS)
               .set(rowSelector + "#IconDefault.Visible", !completed)
               .set(rowSelector + "#IconComplete.Visible", state == QuestState.SUCCESSFUL)
               .set(rowSelector + "#IconFailed.Visible", state == QuestState.FAILED || state == QuestState.ABANDONED);

        return rowSelector;
    }

    @Nonnull
    public static String appendRow(@Nonnull QuestHudContext context, @Nonnull Message title, @Nullable QuestState state) {
        return appendRow(context, context.document(HudDocuments.ROW), title, state);
    }

    @Nonnull
    public static String appendRow(@Nonnull QuestHudContext context, @Nonnull AbstractQuestProgression<?> quest) {
        String rowSelector = appendRow(context, context.document(HudDocuments.ROW), quest.getTitle(), quest.getStateFor(context.getViewer()));
        appendDescription(context, rowSelector, quest);
        appendTimer(context, rowSelector, quest);

        return rowSelector;
    }

    /**
     * Adds a bar and a clock under a quest running against a deadline, and asks for the panel to be
     * drawn again before they read wrong. Left to the caller like the description, and drawn only
     * while the viewer is still running the quest.
     */
    public static void appendTimer(@Nonnull QuestHudContext context, @Nonnull String rowSelector, @Nonnull AbstractQuestProgression<?> quest) {
        if (quest.getStateFor(context.getViewer()) != QuestState.IN_PROGRESS) return;

        QuestTimer timer = QuestTimer.of(quest);
        if (timer == null) return;

        Instant now = Instant.now();

        context.getBuilder()
               .set(rowSelector + "#Timer.Visible", true)
               .set(rowSelector + "#TimerBar.Value", timer.fractionLeft(now))
               .set(rowSelector + "#TimerText.TextSpans", timer.format(now));

        context.refreshWithin(timer.refreshMillis(now));
    }

    /**
     * Adds the short description under the title, when the quest has one: the HUD says what
     * to do, the journal tells the story. Left to the caller, since a type drawing its own document
     * decides where the line goes.
     */
    public static void appendDescription(@Nonnull QuestHudContext context, @Nonnull String rowSelector, @Nonnull AbstractQuestProgression<?> quest) {
        Message summary = quest.getShortDescription();
        if (summary.getMessageId() == null && (summary.getRawText() == null || summary.getRawText().isEmpty())) return;

        context.getBuilder()
               .set(rowSelector + "#Description.TextSpans", summary)
               .set(rowSelector + "#Description.Visible", true);
    }
}
