package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/** Takes one player out of an OpenMenu screen, and has them brought back from the pages that draw no menu bar. */
record MenuNavigation(@Nonnull PlayerRef player, @Nonnull MenuLauncher launcher, @Nonnull OpenMenu registry, @Nonnull PageReturns returns, @Nonnull MenuMemory memory) {

    /** Opens a tab, false when the player may not. */
    boolean visit(@Nonnull String tab) {
        var source = shown();
        String screen = memory.last(player);
        if (!registry.activate(player, tab)) return false;

        var page = shown();
        if (page == null) returns.followMap(player);
        else if (page != source) follow(page, screen);
        return true;
    }

    // A page drawing the bar has just replaced the remembered screen: it is one itself, left by closing it
    private void follow(@Nonnull CustomUIPage page, @Nullable String screen) {
        if (Objects.equals(screen, memory.last(player))) returns.follow(player, page);
    }

    void menu() {
        launcher.open(player);
    }

    /** Runs a shortcut from the menu page, false when it was not dispatched. */
    boolean dispatch(@Nonnull String command) {
        if (!MenuLauncher.permitted(player, command) || !(shown() instanceof MenuPage source)) return false;
        var manager = CommandManager.get();
        var target = manager.resolveCommand(command.split(" ", 2)[0]);
        if (target == null) return false;

        var ref = player.getReference();
        String screen = memory.last(player);
        var launch = source.shortcutLaunch();
        long attempt = launch.start();
        manager.handleCommand(player, command).thenRun(() -> {
            if (!ref.isValid() || !ref.equals(player.getReference()) || !ref.getStore().isInThread()) return;
            var page = shown();
            if (page != null && page != source && launch.complete(attempt, target.getClass(), page.getClass())) follow(page, screen);
        });
        return true;
    }

    @Nullable
    private CustomUIPage shown() {
        var ref = player.getReference();
        if (ref == null || !ref.isValid()) return null;
        var component = ref.getStore().getComponent(ref, Player.getComponentType());
        return component == null ? null : component.getPageManager().getCustomPage();
    }
}
