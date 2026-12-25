package com.martelstudios.openmenu;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.api.TabAction;
import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import java.util.function.Predicate;

final class SettingsTab {
    private SettingsTab() {}

    static void register(@Nonnull OpenMenu registry) {
        register(registry, player -> permitted(player, "osettings", "MartelStudios:OpenSettings"),
                player -> !OpenSettings.get().visibleGroups(player).isEmpty(),
                player -> OpenSettings.get().open(player));
    }

    static void register(@Nonnull OpenMenu registry, @Nonnull Predicate<PlayerRef> settingsAllowed,
                         @Nonnull Predicate<PlayerRef> hasGroups, @Nonnull TabAction settings) {
        registry.register(new TabSpec("opensettings:settings", "openmenu.tab.settings", 20, null, "Icons/ItemsGenerated/Tool_Hammer_Iron.png"),
                settingsAllowed.and(hasGroups), settings);
    }

    private static boolean permitted(@Nonnull PlayerRef player, @Nonnull String name, @Nonnull String owner) {
        var command = CommandManager.get().getCommandRegistration().get(name);
        return command != null && command.getOwner() instanceof PluginBase plugin && plugin.isEnabled()
                && owner.equals(plugin.getIdentifier().toString()) && command.hasPermission(player);
    }
}
