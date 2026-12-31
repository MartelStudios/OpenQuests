package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.api.SettingsPanel;
import com.martelstudios.opensettings.screen.SettingsScreen.ScreenEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * The buttons a mod's panel bound on the current draw, under tokens the client cannot guess or replay.
 */
final class PanelButtons {

    /**
     * @param refusal the property a refusal is written to, {@code null} for the chat
     */
    record Button(@Nullable String refusal, @Nonnull BiFunction<String, String, Optional<String>> action) {}

    private final Map<String, Button> buttons = new HashMap<>();

    @Nullable
    private Button reset;

    void clear() {
        buttons.clear();
        reset = null;
    }

    void draw(@Nonnull SettingsPanel panel, @Nonnull PlayerRef player, @Nonnull String container, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        panel.render(player, ui, container, binder(events));
    }

    /**
     * @return binds what the current draw shows, until {@link #clear()}.
     */
    @Nonnull
    SettingsPanel.Buttons binder(@Nonnull UIEventBuilder events) {
        return new SettingsPanel.Buttons() {
            @Override
            public void bind(@Nonnull String selector, @Nullable String first, @Nullable String second, @Nullable String label,
                             @Nonnull BiFunction<String, String, Optional<String>> action) {
                String token = UUID.randomUUID().toString();
                buttons.put(token, new Button(label == null ? null : label + ".TextSpans", action));
                EventData data = EventData.of(ScreenEvent.KEY_ACTION, ScreenEvent.PANEL).append(ScreenEvent.KEY_TARGET, token);
                if (first != null) data.append(ScreenEvent.KEY_TEXT, first);
                if (second != null) data.append(ScreenEvent.KEY_DETAIL, second);
                events.addEventBinding(CustomUIEventBindingType.Activating, selector, data, false);
            }

            @Override
            public void bindReset(@Nonnull Supplier<Optional<String>> action) {
                reset = new Button("#Reset.Text", (first, second) -> action.get());
            }
        };
    }

    /**
     * @return what the page's Reset runs, {@code null} when the panel has nothing to reset.
     */
    @Nullable
    Button reset() {
        return reset;
    }

    /**
     * @return the button {@code token} was bound to, {@code null} for one of an older draw.
     */
    @Nullable
    Button find(@Nullable String token) {
        return token == null ? null : buttons.get(token);
    }
}
