package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.command.commands.utility.UIGalleryCommand;
import com.hypixel.hytale.server.core.command.commands.utility.help.HelpCommand;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.command.system.pages.CommandListPage;
import com.hypixel.hytale.server.core.command.system.pages.UIGalleryPage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.Executor;

/** The last shortcut started from one launcher, confined to its world thread. */
final class ShortcutLaunch {
    private long sequence;
    private boolean replacing;

    long start() {
        return ++sequence;
    }

    void replacing(@Nonnull Executor world) {
        if (sequence == 0) return;
        replacing = true;
        // A later completion must not claim whichever page happens to be open then.
        world.execute(() -> replacing = false);
    }

    boolean complete(long attempt, @Nonnull Class<?> command, @Nullable Class<?> page) {
        if (!replacing || attempt != sequence) return false;
        replacing = false;
        if (page == null || page == MenuPage.class) return false;
        if (command == HelpCommand.class) return page == CommandListPage.class;
        if (command == UIGalleryCommand.class) return page == UIGalleryPage.class;
        return sameMod(command, page);
    }

    private static boolean sameMod(@Nonnull Class<?> command, @Nonnull Class<?> page) {
        var loader = command.getClassLoader();
        if (loader == null || loader != page.getClassLoader()) return false;
        if (loader != CommandManager.class.getClassLoader()) return true;
        // Mods on the classpath of a development server share the game's loader: only their jar tells them apart
        var source = source(command);
        return source != null && source.equals(source(page)) && !source.equals(source(CommandManager.class));
    }

    @Nullable
    private static String source(@Nonnull Class<?> type) {
        var code = type.getProtectionDomain().getCodeSource();
        return code == null || code.getLocation() == null ? null : code.getLocation().toExternalForm();
    }
}
