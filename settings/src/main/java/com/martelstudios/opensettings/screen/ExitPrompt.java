package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.opensettings.api.SettingsDraft;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * Asks what becomes of unsaved changes before the settings screen is left.
 */
final class ExitPrompt {

    enum Choice {
        SAVE("save"), DISCARD("discard"), STAY("stay");

        private final String key;

        Choice(@Nonnull String key) {
            this.key = key;
        }
    }

    private static final String DIALOG = "#ConfirmExit";

    @Nullable
    private String pending;

    /**
     * Adds the hidden question to the screen, dropping one left unanswered.
     */
    void draw(@Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        pending = null;
        ui.append("OpenSettings/ConfirmExit.ui")
          .set("#ExitQuestion.Text", Message.translation("opensettings.screen.confirmExit"));
        for (Choice choice : Choice.values()) {
            String selector = "#Exit" + choice.name();
            ui.set(selector + ".Text", Message.translation("opensettings.screen." + choice.key));
            events.addEventBinding(CustomUIEventBindingType.Activating, selector,
                                   EventData.of(SettingsScreen.ScreenEvent.KEY_ACTION, choice.name()), false);
        }
    }

    /**
     * Shows the question, keeping {@code request} until the player answers.
     */
    void ask(@Nonnull String request, @Nonnull UICommandBuilder ui) {
        pending = request;
        ui.set(DIALOG + ".Visible", true);
    }

    void hide(@Nonnull UICommandBuilder ui) {
        ui.set(DIALOG + ".Visible", false);
    }

    boolean isPending() {
        return pending != null;
    }

    void close() {
        pending = null;
    }

    /**
     * @return the choice {@code action} names, {@code null} for any other action of the screen.
     */
    @Nullable
    static Choice choice(@Nonnull String action) {
        for (Choice choice : Choice.values()) if (choice.name().equals(action)) return choice;
        return null;
    }

    /**
     * Settles the draft and forgets the question.
     *
     * @return the request to carry out, {@code null} when the player stays or the save failed.
     */
    @Nullable
    String answer(@Nonnull Choice choice, @Nonnull SettingsDraft draft, @Nonnull Predicate<SettingsDraft> save) {
        String request = pending;
        pending = null;
        return switch (choice) {
            case SAVE -> save.test(draft) ? request : null;
            case DISCARD -> {
                draft.discard();
                yield request;
            }
            case STAY -> null;
        };
    }
}
