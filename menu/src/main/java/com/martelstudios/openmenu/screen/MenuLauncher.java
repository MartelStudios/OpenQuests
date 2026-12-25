package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.domain.CommandPolicy.Failure;
import com.martelstudios.openmenu.storage.SettingsPreferences;
import com.martelstudios.openmenu.themes.MenuThemes;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.PageExitGuard;
import com.martelstudios.opensettings.storage.SettingsStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Predicate;

/** Opens the menu's screens on the player's current world thread. */
public final class MenuLauncher {
    private final OpenMenu registry;
    private final CommandPolicy policy;
    private final PageReturns returns;
    private final MenuMemory memory = new MenuMemory();

    /** Opens menus of these tabs, coming back to them through {@code returns}. */
    public MenuLauncher(@Nonnull OpenMenu registry, @Nonnull CommandPolicy policy, @Nonnull PageReturns returns) {
        this.registry = registry;
        this.policy = policy;
        this.returns = returns;
    }

    /** Puts the player back on the last screen they saw, or on the menu when there is none they may still open. */
    public void resume(@Nonnull PlayerRef player) {
        onWorld(player, () -> {
            String last = memory.last(player);
            // A tab drawing its bar is remembered again; one that lost it must not hide the menu for good
            memory.remember(player, MenuMemory.MENU);
            resume(last, tab -> registry.activate(player, tab), () -> show(player));
        });
    }

    static void resume(@Nullable String last, @Nonnull Predicate<String> tab, @Nonnull Runnable menu) {
        if (last == null || MenuMemory.MENU.equals(last) || !tab.test(last)) menu.run();
    }

    /** Shows the menu whatever screen came last. */
    void open(@Nonnull PlayerRef player) {
        onWorld(player, () -> show(player));
    }

    private void show(@Nonnull PlayerRef player) {
        var ref = player.getReference();
        var store = ref.getStore();
        try {
            var page = new MenuPage(player, this, registry, policy, new SettingsPreferences(OpenSettings.get()), MenuThemes.launcher());
            store.getComponent(ref, Player.getComponentType()).getPageManager().openCustomPage(ref, store, page);
            memory.remember(player, MenuMemory.MENU);
        } catch (SettingsStorageException failure) {
            player.sendMessage(Message.translation("openmenu.screen.failed"));
        }
    }

    // Runs nothing for a player who left, or whose open page refuses to be replaced
    private static void onWorld(@Nonnull PlayerRef player, @Nonnull Runnable action) {
        var ref = player.getReference();
        if (ref == null || !ref.isValid()) return;
        var store = ref.getStore();
        if (!store.isInThread()) {
            store.getExternalData().getWorld().execute(() -> {
                if (ref.isValid() && ref.equals(player.getReference())) onWorld(player, action);
            });
            return;
        }
        var component = store.getComponent(ref, Player.getComponentType());
        if (component != null && mayLeave(component.getPageManager().getCustomPage())) action.run();
    }

    /** Leaves the open screen for another destination. */
    @Nonnull
    MenuNavigation navigation(@Nonnull PlayerRef player) {
        return new MenuNavigation(player, this, registry, returns, memory);
    }

    /** Records that {@code tab} is drawing its bar for this player. */
    void entered(@Nonnull PlayerRef player, @Nonnull String tab) {
        memory.remember(player, tab);
    }

    static boolean permitted(@Nonnull PlayerRef player, @Nonnull String command) {
        return accessFailure(player, command) == null;
    }

    @Nullable
    static Failure accessFailure(@Nonnull PlayerRef player, @Nonnull String command) {
        String[] parts = command.split(" ");
        var target = CommandManager.get().resolveCommand(parts[0]);
        if (target == null) return Failure.UNKNOWN;
        if (!target.hasPermission(player)) return Failure.PERMISSION;
        int i = 1;
        for (; i < parts.length && !parts[i].startsWith("--"); i++) {
            var child = target.getSubCommand(parts[i]);
            if (child == null) break;
            if (!child.hasPermission(player)) return Failure.PERMISSION;
            target = child;
        }
        int firstOption = i;
        while (firstOption < parts.length && !parts[firstOption].startsWith("--")) firstOption++;
        int arguments = firstOption - i;
        var variant = target.getVariantByArgCount(arguments);
        if (variant != null) return variant.hasPermission(player) ? null : Failure.PERMISSION;
        if (arguments > 0 && target instanceof AbstractCommandCollection) return Failure.UNKNOWN;
        if (firstOption == parts.length && target.getRequiredArguments().stream()
                .mapToInt(arg -> arg.getArgumentType().getNumberOfParameters()).sum() > arguments) {
            return Failure.ARGUMENTS;
        }
        return null;
    }

    static boolean mayLeave(@Nullable Object current) {
        return !(current instanceof PageExitGuard guard) || guard.mayLeave();
    }
}
