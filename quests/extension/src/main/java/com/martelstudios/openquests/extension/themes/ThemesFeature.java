package com.martelstudios.openquests.extension.themes;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.extension.hud.QuestHudRefresh;

import javax.annotation.Nonnull;

/**
 * The journal and HUD themes packs can declare, and the server's choice among them.
 */
public final class ThemesFeature {

    private ThemesFeature() {}

    /**
     * Registers the theme stores and reads the server's choice. Called before the journal and the
     * HUD, which register their displays on what it returns.
     */
    @Nonnull
    public static QuestThemes register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        plugin.getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestJournalTheme.class, new DefaultAssetMap<>())
                                                           .setPath("OpenQuests/JournalThemes/")
                                                           .setCodec(OpenQuestJournalTheme.CODEC)
                                                           .setKeyFunction(OpenQuestJournalTheme::getId)
                                                           .build());
        plugin.getAssetRegistry().register(HytaleAssetStore.builder(OpenQuestHudTheme.class, new DefaultAssetMap<>())
                                                           .setPath("OpenQuests/HudThemes/")
                                                           .setCodec(OpenQuestHudTheme.CODEC)
                                                           .setKeyFunction(OpenQuestHudTheme::getId)
                                                           .build());

        QuestThemeSettings settings = new QuestThemeSettings();
        settings.load(plugin.getDataDirectory());
        QuestThemes themes = new QuestThemes(settings);
        Players players = services.getPlatform().players();
        plugin.getCommandRegistry().registerCommand(new ThemeCommand(themes, () -> players.online().forEach(QuestHudRefresh::mark)));
        return themes;
    }
}
