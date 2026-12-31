package com.martelstudios.opensettings.themes;

import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingScope;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsGroup;
import com.martelstudios.opensettings.api.SettingsPage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The installed themes against the settings they name. Nothing is remembered here: a box is checked
 * when its setting holds the theme's value, whoever wrote it.
 */
public final class ThemeCards {

    /** A server setting some mod shows, and the values it offers there. */
    private record Target(@Nonnull Setting<String> setting, @Nonnull Options<String> options, @Nonnull SettingsGroup group) {}

    private final SettingsRegistry registry;
    private final OpenSettings settings;
    private final Supplier<Collection<SettingsTheme>> themes;

    /**
     * @param themes read on every call, so a pack reloaded while the server runs is shown
     */
    public ThemeCards(@Nonnull SettingsRegistry registry, @Nonnull OpenSettings settings, @Nonnull Supplier<Collection<SettingsTheme>> themes) {
        this.registry = registry;
        this.settings = settings;
        this.themes = themes;
    }

    /**
     * @return Classic, then the themes dressing at least one installed mod, by name.
     */
    @Nonnull
    public List<ThemeCard> list() {
        Map<String, Target> targets = targets();
        Map<Target, String> defaults = new LinkedHashMap<>();
        List<ThemeCard> cards = new ArrayList<>();
        String classicImage = null;

        for (SettingsTheme theme : themes.get().stream().sorted(Comparator.comparing(SettingsTheme::getId)).toList()) {
            if (theme.getId().equals(SettingsThemes.CLASSIC)) {
                classicImage = theme.getImage();
                continue;
            }
            Map<Target, String> values = new LinkedHashMap<>();
            theme.getApplies().forEach((id, value) -> {
                Target target = targets.get(id);
                // A mod too old for the theme does not offer it
                if (target != null && target.options().values().contains(value)) values.put(target, value);
            });
            if (values.isEmpty()) continue;

            values.keySet().forEach(target -> defaults.put(target, target.setting().defaultValue()));
            cards.add(card(theme.getId(), theme.getImage(), values));
        }
        cards.addFirst(card(SettingsThemes.CLASSIC, classicImage, defaults));
        return List.copyOf(cards);
    }

    /**
     * Gives the settings of {@code boxes} the theme's values at once, or hands back to their default
     * those still holding them.
     */
    public void apply(@Nonnull List<ThemeCard.Box> boxes, boolean checked) {
        SettingsDraft draft = settings.draft(null);
        for (ThemeCard.Box box : boxes) {
            if (holds(box.setting(), box.value()) == checked) continue;
            if (checked && !box.value().equals(box.setting().defaultValue())) draft.set(box.setting(), box.value());
            else draft.reset(box.setting());
        }
        draft.commit();
    }

    @Nonnull
    private ThemeCard card(@Nonnull String theme, @Nullable String image, @Nonnull Map<Target, String> values) {
        Map<String, Long> perMod = values.keySet().stream().collect(Collectors.groupingBy(target -> target.setting().namespace(), Collectors.counting()));
        List<ThemeCard.Box> boxes = values.entrySet().stream().map(entry -> {
            Setting<String> setting = entry.getKey().setting();
            // The mod's name says enough until it has several settings on the card
            String label = perMod.get(setting.namespace()) == 1 ? entry.getKey().group().nameKey() : setting.labelKey();
            return new ThemeCard.Box(setting, entry.getValue(), label, holds(setting, entry.getValue()));
        }).toList();
        return new ThemeCard(theme, image, boxes);
    }

    private boolean holds(@Nonnull Setting<String> setting, @Nonnull String value) {
        return settings.readServer(setting).equals(value);
    }

    @Nonnull
    private Map<String, Target> targets() {
        Map<String, Target> targets = new LinkedHashMap<>();
        for (SettingsGroup group : registry.visibleGroups(node -> true)) {
            for (SettingsPage page : group.pagesFor(node -> true)) {
                for (Component component : page.components()) {
                    Target target = switch (component) {
                        case Component.Dropdown<?> dropdown -> target(dropdown.setting(), dropdown.options(), group);
                        case Component.Entries entries when entries.fallback() != null -> target(entries.fallback(), entries.choices(), group);
                        default -> null;
                    };
                    if (target != null) targets.putIfAbsent(target.setting().id(), target);
                }
            }
        }
        return targets;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static Target target(@Nonnull Setting<?> setting, @Nonnull Options<?> options, @Nonnull SettingsGroup group) {
        if (setting.scope() != SettingScope.SERVER || !(setting.defaultValue() instanceof String)) return null;
        return new Target((Setting<String>) setting, (Options<String>) options, group);
    }
}
