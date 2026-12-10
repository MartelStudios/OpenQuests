package com.martelstudios.openquests.extension.settings;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.openquests.extension.themes.ThemeCatalog;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The settings OpenQuests keeps in OpenSettings, and the pages it shows them on. Labels follow the
 * OpenSettings convention, {@code openquests.settings.<key>}.
 */
public final class QuestSettings {

    public static final String NAMESPACE = "openquests";

    public static final Setting<Boolean> HUD_VISIBLE = Setting.player(NAMESPACE, "hud.visible", Codec.BOOLEAN, HudSettings.BUILT_IN.getVisible());
    public static final Setting<HudSettings.Side> HUD_SIDE = Setting.player(NAMESPACE, "hud.side", new EnumCodec<>(HudSettings.Side.class), HudSettings.BUILT_IN.getSide());
    public static final Setting<Integer> HUD_OFFSET = Setting.player(NAMESPACE, "hud.offset", Codec.INTEGER, HudSettings.BUILT_IN.getOffset());
    public static final Setting<Integer> HUD_TOP = Setting.player(NAMESPACE, "hud.top", Codec.INTEGER, HudSettings.BUILT_IN.getTop());

    public static final Setting<String> JOURNAL_THEME = Setting.server(NAMESPACE, "theme.journal", Codec.STRING, ThemeCatalog.DEFAULT);
    public static final Setting<String> HUD_THEME = Setting.server(NAMESPACE, "theme.hud", Codec.STRING, ThemeCatalog.DEFAULT);

    public static final Setting<Boolean> MAP_BUTTON = Setting.server(NAMESPACE, "map.button", Codec.BOOLEAN, true);

    /** Every HUD setting, which a change to redraws the tracker. */
    public static final List<Setting<?>> HUD = List.of(HUD_VISIBLE, HUD_SIDE, HUD_OFFSET, HUD_TOP);

    /** Far enough for any screen OpenQuests is played on, as UI pixels. */
    private static final int HUD_RANGE = 1000;

    private QuestSettings() {}

    /**
     * Shows OpenQuests in the settings screen: the player's HUD, the server's HUD defaults, themes and map.
     */
    public static void declare(@Nonnull OpenSettings settings, @Nonnull Options<String> journalThemes, @Nonnull Options<String> hudThemes) {
        Options<HudSettings.Side> sides = Options.of(HudSettings.Side.class, side -> "openquests.settings.hud.side." + side.name().toLowerCase(Locale.ROOT));
        var group = settings.group(NAMESPACE, "openquests.settings.group", 0, null);

        group.page("hud", "openquests.settings.page.hud", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
             .toggle(HUD_VISIBLE)
             .dropdown(HUD_SIDE, sides)
             .slider(HUD_TOP, 0, HUD_RANGE, 1)
             .slider(HUD_OFFSET, 0, HUD_RANGE, 1);

        group.page("hud-defaults", "openquests.settings.page.hud-defaults", 1, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .help("openquests.settings.hud-defaults.help")
             .toggle(HUD_VISIBLE)
             .dropdown(HUD_SIDE, sides)
             .slider(HUD_TOP, 0, HUD_RANGE, 1)
             .slider(HUD_OFFSET, 0, HUD_RANGE, 1);

        group.page("themes", "openquests.settings.page.themes", 2, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .dropdown(JOURNAL_THEME, journalThemes)
             .dropdown(HUD_THEME, hudThemes);

        group.page("map", "openquests.settings.page.map", 3, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .help("openquests.settings.map.help")
             .toggle(MAP_BUTTON);
    }

    /**
     * @param player whose tracker, {@code null} for what a player who chose nothing gets.
     * @return the tracker's layout, every field set.
     */
    @Nonnull
    public static HudSettings hud(@Nonnull OpenSettings settings, @Nullable UUID player) {
        if (player == null) {
            return new HudSettings(settings.readServer(HUD_VISIBLE), settings.readServer(HUD_SIDE), settings.readServer(HUD_OFFSET), settings.readServer(HUD_TOP));
        }
        return new HudSettings(settings.read(player, HUD_VISIBLE), settings.read(player, HUD_SIDE), settings.read(player, HUD_OFFSET), settings.read(player, HUD_TOP));
    }

    /**
     * Writes the fields {@code choice} sets, leaving the others as they were.
     *
     * @param player whose layer, {@code null} for the server defaults.
     */
    public static void choose(@Nonnull OpenSettings settings, @Nullable UUID player, @Nonnull HudSettings choice) {
        if (choice.getVisible() != null) settings.write(player, HUD_VISIBLE, choice.getVisible());
        if (choice.getSide() != null) settings.write(player, HUD_SIDE, choice.getSide());
        if (choice.getOffset() != null) settings.write(player, HUD_OFFSET, choice.getOffset());
        if (choice.getTop() != null) settings.write(player, HUD_TOP, choice.getTop());
    }

    /**
     * Clears every HUD field of a layer, handing it back to the layer below.
     *
     * @param player whose layer, {@code null} for the server defaults.
     */
    public static void reset(@Nonnull OpenSettings settings, @Nullable UUID player) {
        for (Setting<?> setting : HUD) settings.clear(player, setting);
    }
}
