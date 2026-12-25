package com.martelstudios.openquests.extension;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.api.TabAction;
import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openquests.extension.journal.commands.JournalCommand;

import javax.annotation.Nonnull;
import java.util.function.Predicate;

final class JournalTab {
    private JournalTab() {}

    @Nonnull
    static Runnable register(@Nonnull JournalCommand command) {
        return register(OpenMenu.get(),
                player -> CommandManager.get().getCommandRegistration().get(JournalCommand.NAME) == command
                        && command.hasPermission(player), JournalCommand::open);
    }

    @Nonnull
    static Runnable register(@Nonnull OpenMenu menu, @Nonnull Predicate<PlayerRef> allowed, @Nonnull TabAction open) {
        return menu.register(new TabSpec("openquests:journal", "openquests.menu.journal", 10, null, "Icons/ItemsGenerated/Recipe_Book_Magic_Air.png"), allowed, open)::close;
    }
}
