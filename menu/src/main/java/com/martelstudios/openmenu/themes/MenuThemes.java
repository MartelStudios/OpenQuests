package com.martelstudios.openmenu.themes;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which documents the menu draws: those of a theme, else Classic, key by key.
 */
public final class MenuThemes {

    /** The theme the server draws the menu page with; a bar or an organizer follows the screen holding it. */
    public static final Setting<String> THEME = Setting.server("openmenu", "theme", Codec.STRING, "Classic");

    /** The installed themes, as the settings screen lists them. */
    public static final Options<String> THEMES = Options.of(() -> List.copyOf(MenuTheme.getAssetMap().getAssetMap().keySet()), id -> null);

    private MenuThemes() {}

    /**
     * @return the documents of the menu page with the server's chosen theme, by key.
     */
    @Nonnull
    public static Map<String, String> launcher() {
        return documents(OpenSettings.get().readServer(THEME));
    }

    /**
     * @return the menu's documents matching a screen drawn with theme {@code id}, by key.
     */
    @Nonnull
    public static Map<String, String> documents(@Nonnull String id) {
        return resolve(MenuTheme.getAssetMap().getAsset(id));
    }

    /**
     * @param theme {@code null} when it is not installed
     * @return its documents over Classic's, or Classic's alone when it is missing or was written for another contract.
     */
    @Nonnull
    static Map<String, String> resolve(@Nullable MenuTheme theme) {
        if (theme == null || theme.getContract() != MenuDocuments.CONTRACT) return MenuDocuments.CLASSIC;
        Map<String, String> documents = new HashMap<>(MenuDocuments.CLASSIC);
        documents.putAll(theme.getDocuments());
        return Map.copyOf(documents);
    }
}
