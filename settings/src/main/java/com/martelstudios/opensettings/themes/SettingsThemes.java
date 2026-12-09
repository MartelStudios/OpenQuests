package com.martelstudios.opensettings.themes;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Which documents the settings screen draws: the server's chosen theme, else Classic, key by key.
 */
public final class SettingsThemes {

    public static final String NAMESPACE = "opensettings";
    public static final String CLASSIC = "Classic";

    /** The theme the server draws the settings screen with. */
    public static final Setting<String> THEME = Setting.server(NAMESPACE, "theme", Codec.STRING, CLASSIC);

    /** The installed themes, as the appearance page lists them. */
    public static final Options<String> THEMES = Options.of(() -> List.copyOf(SettingsTheme.getAssetMap().getAssetMap().keySet()), id -> null);

    private SettingsThemes() {}

    /**
     * @return the document to draw for {@code key} with the server's chosen theme.
     */
    @Nonnull
    public static String document(@Nonnull String key) {
        return resolve(key, SettingsTheme.getAssetMap().getAsset(OpenSettings.get().readServer(THEME)));
    }

    /**
     * @param theme the chosen theme, {@code null} when it is not installed
     * @return the theme's document for {@code key}, or Classic's when the theme is missing, was
     * written for another contract, or leaves the key out.
     */
    @Nonnull
    static String resolve(@Nonnull String key, @Nullable SettingsTheme theme) {
        if (theme != null && theme.getContract() == SettingsDocuments.CONTRACT) {
            String document = theme.getDocuments().get(key);
            if (document != null) return document;
        }
        return SettingsDocuments.CLASSIC.get(key);
    }
}
