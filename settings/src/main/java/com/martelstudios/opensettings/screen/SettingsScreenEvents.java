package com.martelstudios.opensettings.screen;

import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsPage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Turns what the client sent about one component into a draft change. Everything is checked again
 * here, as an event can name any page and carry any value.
 */
final class SettingsScreenEvents {

    private SettingsScreenEvents() {}

    /**
     * @param hasPermission whether the player holds a permission node
     * @param index         the component's position on the page
     * @param flag          a checkbox's value
     * @param number        a slider's value
     * @param text          a text field's value, or a dropdown's option index
     * @return whether the draft took the value.
     */
    static boolean change(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index,
                          @Nullable Boolean flag, @Nullable Double number, @Nullable String text, @Nonnull SettingsDraft draft) {
        if (!hasPermission.test(page.permission())) return false;

        List<Component> components = page.components();
        if (index < 0 || index >= components.size()) return false;

        return switch (components.get(index)) {
            case Component.Toggle toggle when flag != null -> accept(draft, toggle.setting(), flag);
            case Component.Slider slider when number != null && slider.accepts((int) Math.round(number)) -> accept(draft, slider.setting(), (int) Math.round(number));
            case Component.Text field when text != null -> accept(draft, field.setting(), text);
            case Component.Dropdown<?> dropdown when text != null -> choose(draft, dropdown, text);
            default -> false;
        };
    }

    /**
     * @return whose values the page edits: the server layer for an admin page, else the player's.
     */
    @Nullable
    static UUID layer(@Nonnull SettingsPage page, @Nonnull UUID player) {
        return page.editsServerDefault() ? null : player;
    }

    /**
     * @return whether Reset would change anything: the layer the page edits holds one of its values.
     */
    static boolean resettable(@Nonnull SettingsPage page, @Nonnull UUID player, @Nonnull OpenSettings settings) {
        UUID edited = layer(page, player);
        return page.components().stream().map(SettingsScreenEvents::settingOf).anyMatch(setting -> setting != null && settings.isSet(edited, setting));
    }

    /**
     * @return the setting a component edits, {@code null} for one that edits none.
     */
    @Nullable
    static Setting<?> settingOf(@Nonnull Component component) {
        return switch (component) {
            case Component.Toggle toggle -> toggle.setting();
            case Component.Slider slider -> slider.setting();
            case Component.Text text -> text.setting();
            case Component.Dropdown<?> dropdown -> dropdown.setting();
            default -> null;
        };
    }

    private static <T> boolean choose(@Nonnull SettingsDraft draft, @Nonnull Component.Dropdown<T> dropdown, @Nonnull String text) {
        Options<T> options = dropdown.options();
        List<T> values = options.values();
        try {
            int chosen = Integer.parseInt(text);
            return chosen >= 0 && chosen < values.size() && accept(draft, dropdown.setting(), values.get(chosen));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static <T> boolean accept(@Nonnull SettingsDraft draft, @Nonnull Setting<T> setting, @Nonnull T value) {
        if (!setting.accepts(value)) return false;
        draft.set(setting, value);
        return true;
    }
}
