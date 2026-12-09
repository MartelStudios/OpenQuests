package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.AssetArgumentType;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * {@code /otheme journal|hud [theme]}: shows or changes the theme the server draws a screen with.
 * The choice is saved at once.
 */
public class ThemeCommand extends AbstractCommandCollection {

    /**
     * @param onHudChanged redraws the trackers already on screen after the HUD theme changed
     */
    public ThemeCommand(@Nonnull QuestThemes themes, @Nonnull Runnable onHudChanged) {
        super("otheme", "openquests.commands.theme.desc");
        addAliases("theme");
        setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);

        QuestThemeSettings settings = themes.getSettings();
        addSubCommand(new ScreenCommand<>("journal", "openquests.commands.theme.journal.desc",
                new AssetArgumentType<OpenQuestJournalTheme, DefaultAssetMap<String, OpenQuestJournalTheme>>("openquests.commands.argtype.journal_theme.name", OpenQuestJournalTheme.class, "openquests.commands.argtype.journal_theme.usage"),
                settings::getJournal, themes::availableJournalThemes, settings::setJournal));
        addSubCommand(new ScreenCommand<>("hud", "openquests.commands.theme.hud.desc",
                new AssetArgumentType<OpenQuestHudTheme, DefaultAssetMap<String, OpenQuestHudTheme>>("openquests.commands.argtype.hud_theme.name", OpenQuestHudTheme.class, "openquests.commands.argtype.hud_theme.usage"),
                settings::getHud, themes::availableHudThemes, id -> {
                    settings.setHud(id);
                    onHudChanged.run();
                }));
    }

    private static final class ScreenCommand<T extends OpenQuestTheme<T>> extends CommandBase {

        private final OptionalArg<T> themeArg;
        private final Supplier<String> current;
        private final Supplier<List<String>> available;
        private final Consumer<String> choose;

        ScreenCommand(@Nonnull String name, @Nonnull String description, @Nonnull AssetArgumentType<T, DefaultAssetMap<String, T>> type,
                      @Nonnull Supplier<String> current, @Nonnull Supplier<List<String>> available, @Nonnull Consumer<String> choose) {
            super(name, description);
            setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);
            this.themeArg = withOptionalArg("theme", "openquests.commands.theme.theme.desc", type);
            this.current = current;
            this.available = available;
            this.choose = choose;
        }

        @Override
        protected void executeSync(@Nonnull CommandContext context) {
            List<String> themes = available.get();

            if (!themeArg.provided(context)) {
                context.sendMessage(Message.translation("openquests.theme.current")
                                           .param("theme", current.get())
                                           .param("themes", String.join(", ", themes)));
                return;
            }

            String id = themeArg.get(context).getId();
            if (!themes.contains(id)) {
                context.sendMessage(Message.translation("openquests.theme.unavailable").param("theme", id).param("themes", String.join(", ", themes)));
                return;
            }

            choose.accept(id);
            context.sendMessage(Message.translation("openquests.theme.changed").param("theme", id));
        }
    }
}
