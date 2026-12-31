package com.martelstudios.opensettings.themes;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.Component.Cards.Card;
import com.martelstudios.opensettings.api.Component.Cards.Check;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingScope;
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
 * Makes a card of each installed theme, with a check per setting it dresses on this server.
 */
public final class ThemeCards {

    /**
     * A server setting a theme can dress.
     *
     * @param ownerKey the translation key of the mod's name
     */
    private record Target(@Nonnull Setting<String> setting, @Nonnull Options<String> options, @Nonnull String ownerKey) {}

    private final SettingsRegistry registry;
    private final Supplier<Collection<SettingsTheme>> themes;

    /**
     * @param themes read on every call, so a pack reloaded while the server runs is shown
     */
    public ThemeCards(@Nonnull SettingsRegistry registry, @Nonnull Supplier<Collection<SettingsTheme>> themes) {
        this.registry = registry;
        this.themes = themes;
    }

    /**
     * @return Classic, then the themes dressing something installed, by name.
     */
    @Nonnull
    public List<Card> list() {
        Map<String, Target> targets = targets();
        Map<Target, String> defaults = new LinkedHashMap<>();
        List<Card> cards = new ArrayList<>();
        String classicImage = null;

        for (SettingsTheme theme : themes.get().stream().sorted(Comparator.comparing(SettingsTheme::getId)).toList()) {
            if (theme.getId().equals(SettingsThemes.CLASSIC)) {
                classicImage = theme.getImage();
                continue;
            }
            Map<Target, String> values = valuesOf(theme, targets);
            if (values.isEmpty()) continue;

            values.keySet().forEach(target -> defaults.put(target, target.setting().defaultValue()));
            cards.add(card(theme.getId(), theme.getImage(), values));
        }
        cards.addFirst(card(SettingsThemes.CLASSIC, classicImage, defaults));
        return List.copyOf(cards);
    }

    @Nonnull
    private static Map<Target, String> valuesOf(@Nonnull SettingsTheme theme, @Nonnull Map<String, Target> targets) {
        Map<Target, String> values = new LinkedHashMap<>();
        theme.getApplies().forEach((id, value) -> {
            Target target = targets.get(id);
            // A mod too old for the theme does not offer it
            if (target != null && target.options().values().contains(value)) values.put(target, value);
        });
        return values;
    }

    @Nonnull
    private static Card card(@Nonnull String theme, @Nullable String image, @Nonnull Map<Target, String> values) {
        Map<String, Long> perMod = values.keySet().stream().collect(Collectors.groupingBy(target -> target.setting().namespace(), Collectors.counting()));
        List<Check<?>> checks = new ArrayList<>();
        values.forEach((target, value) -> {
            Setting<String> setting = target.setting();
            // The mod's name says enough until it has several settings on the card
            String label = perMod.get(setting.namespace()) == 1 ? target.ownerKey() : setting.labelKey();
            checks.add(Check.of(Message.translation(label), setting, value));
        });
        return new Card(Message.raw(theme), image, checks, true);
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
        // The settings screen's own look has no page to be found on: the cards are where it is chosen
        Options<String> screens = Options.of(() -> themes.get().stream().map(SettingsTheme::getId).toList(), id -> null);
        targets.put(SettingsThemes.THEME.id(), new Target(SettingsThemes.THEME, screens, "opensettings.settings.screen"));
        return targets;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static Target target(@Nonnull Setting<?> setting, @Nonnull Options<?> options, @Nonnull SettingsGroup group) {
        if (setting.scope() != SettingScope.SERVER || !(setting.defaultValue() instanceof String)) return null;
        return new Target((Setting<String>) setting, (Options<String>) options, group.nameKey());
    }
}
