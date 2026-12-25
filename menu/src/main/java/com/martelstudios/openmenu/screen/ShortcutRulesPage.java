package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.martelstudios.openmenu.domain.ShortcutRule;
import com.martelstudios.openmenu.storage.StoredShortcutRules;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.SettingsGroup;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * The settings page where world editors order the shortcut rules.
 */
public final class ShortcutRulesPage {

    private static final String ALLOW = "allow";
    private static final String DENY = "deny";

    private ShortcutRulesPage() {}

    /**
     * Adds the page to the menu's settings.
     */
    public static void register(@Nonnull SettingsGroup group, @Nonnull StoredShortcutRules rules) {
        group.page("commands", "openmenu.settings.commands", 2, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .help("openmenu.settings.rules")
             .entries(() -> rules.read().entries().stream()
                                 .map(rule -> new Component.Entries.Row(rule.command(), rule.allow() ? ALLOW : DENY, null)).toList(),
                      Options.of(() -> List.of(ALLOW, DENY), id -> "openmenu.settings." + id),
                      (command, decision) -> add(rules, command, decision),
                      command -> rules.update(current -> current.without(command)),
                      (command, offset) -> rules.update(current -> current.moved(command, offset)), null);
    }

    private static boolean add(@Nonnull StoredShortcutRules rules, @Nonnull String command, @Nonnull String decision) {
        if (!decision.equals(ALLOW) && !decision.equals(DENY)) return false;
        // Entering the first rule again changes nothing but is no mistake
        rules.update(current -> current.with(new ShortcutRule(command, decision.equals(ALLOW))));
        return true;
    }
}
