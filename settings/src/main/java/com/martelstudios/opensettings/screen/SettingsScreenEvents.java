package com.martelstudios.opensettings.screen;

import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsPage;
import com.martelstudios.opensettings.storage.SettingsStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Turns what the client sent about one component into a draft change. Everything is checked again
 * here, as an event can name any page and carry any value.
 */
final class SettingsScreenEvents {

    private SettingsScreenEvents() {}

    @Nullable
    static String save(@Nonnull SettingsDraft draft, boolean permitted) {
        if (!permitted) return "opensettings.screen.refused";
        try {
            draft.commit();
            return null;
        } catch (IllegalArgumentException e) {
            return "opensettings.screen.refused";
        } catch (SettingsStorageException e) {
            return "opensettings.screen.failed";
        }
    }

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
            case Component.Binding binding when flag != null && binding.hint() != null -> accept(draft, binding.hint(), flag);
            case Component.Slider slider when number != null && slider.accepts((int) Math.round(number)) -> accept(draft, slider.setting(), (int) Math.round(number));
            case Component.Text field when text != null -> accept(draft, field.setting(), text);
            case Component.Dropdown<?> dropdown when text != null -> choose(draft, dropdown, text);
            default -> false;
        };
    }

    /**
     * Hands the key typed and the option chosen in an entries component to its mod.
     *
     * @param choice the dropdown's option index
     * @return whether the mod stored them.
     */
    static boolean add(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index, @Nullable String key, @Nullable String choice) {
        Component.Entries entries = entriesAt(page, hasPermission, index);
        if (entries == null || key == null || key.isBlank() || choice == null) return false;

        List<String> values = entries.choices().values();
        try {
            int chosen = Integer.parseInt(choice);
            return chosen >= 0 && chosen < values.size() && entries.add().test(key.strip(), values.get(chosen));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * @return whether the mod removed the pair under {@code key}.
     */
    static boolean remove(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index, @Nullable String key) {
        Component.Entries entries = entriesAt(page, hasPermission, index);
        return entries != null && key != null && entries.remove().test(key);
    }

    /**
     * @param offset -1 to move up, 1 to move down
     * @return whether the mod moved the pair under {@code key} one place.
     */
    static boolean move(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index, @Nullable String key, int offset) {
        Component.Entries entries = entriesAt(page, hasPermission, index);
        return entries != null && key != null && entries.move().test(key, offset);
    }

    /**
     * Stores at once the fallback chosen at the end of an entries component, like its pairs.
     *
     * @param choice the dropdown's option index
     * @param layer  whose value, {@code null} for the server layer
     * @return whether the value was stored.
     */
    static boolean fallback(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index, @Nullable String choice,
                            @Nonnull OpenSettings settings, @Nullable UUID layer) {
        Component.Entries entries = entriesAt(page, hasPermission, index);
        if (entries == null || entries.fallback() == null || choice == null) return false;

        List<String> values = entries.choices().values();
        try {
            int chosen = Integer.parseInt(choice);
            if (chosen < 0 || chosen >= values.size() || !entries.fallback().accepts(values.get(chosen))) return false;
            settings.write(layer, entries.fallback(), values.get(chosen));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * @return whose values the page edits: the server layer for an admin page, else the player's.
     */
    @Nullable
    static UUID layer(@Nonnull SettingsPage page, @Nonnull UUID player) {
        return page.editsServerDefault() ? null : player;
    }

    /**
     * @return whether the page has a value waiting for Save, unlike pairs, cards, buttons and panels, which apply at once.
     */
    static boolean drafted(@Nonnull SettingsPage page) {
        return page.components().stream().anyMatch(component -> component instanceof Component.Toggle || component instanceof Component.Slider
                || component instanceof Component.Text || component instanceof Component.Dropdown<?>
                || component instanceof Component.Binding binding && binding.hint() != null);
    }

    /**
     * @return whether Reset would change anything: the layer the page edits holds one of its values.
     */
    static boolean resettable(@Nonnull SettingsPage page, @Nonnull UUID player, @Nonnull OpenSettings settings) {
        UUID edited = layer(page, player);
        return settingsOf(page, player).stream().anyMatch(setting -> settings.isSet(edited, setting));
    }

    /**
     * @return the setting a component's checkbox edits, {@code null} for one without a checkbox.
     */
    @Nullable
    static Setting<Boolean> switchOf(@Nonnull Component component) {
        return switch (component) {
            case Component.Toggle toggle -> toggle.setting();
            case Component.Binding binding -> binding.hint();
            default -> null;
        };
    }

    /**
     * @return the settings the page's components show {@code player}, which Reset clears.
     */
    @Nonnull
    static Set<Setting<?>> settingsOf(@Nonnull SettingsPage page, @Nonnull UUID player) {
        Set<Setting<?>> settings = new LinkedHashSet<>();
        for (Component component : page.components()) {
            switch (component) {
                case Component.Toggle toggle -> settings.add(toggle.setting());
                case Component.Binding binding when binding.hint() != null -> settings.add(binding.hint());
                case Component.Slider slider -> settings.add(slider.setting());
                case Component.Text text -> settings.add(text.setting());
                case Component.Dropdown<?> dropdown -> settings.add(dropdown.setting());
                case Component.Entries entries when entries.fallback() != null -> settings.add(entries.fallback());
                case Component.Cards cards -> cards.cards().apply(player).forEach(card -> card.checks().forEach(check -> settings.add(check.setting())));
                default -> {}
            }
        }
        return settings;
    }

    @Nullable
    private static Component.Entries entriesAt(@Nonnull SettingsPage page, @Nonnull Predicate<String> hasPermission, int index) {
        if (!hasPermission.test(page.permission())) return null;

        List<Component> components = page.components();
        return index >= 0 && index < components.size() && components.get(index) instanceof Component.Entries entries ? entries : null;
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
