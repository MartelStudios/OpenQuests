package com.martelstudios.opendialogues.settings;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;

/**
 * The settings OpenDialogues keeps in OpenSettings, and the pages it shows them on. Labels follow the
 * OpenSettings convention, {@code opendialogues.settings.<key>}.
 */
public final class DialogueSettings {

    public static final String NAMESPACE = "opendialogues";

    public static final Setting<String> DEFAULT_DISPLAY = Setting.server(NAMESPACE, "display.default", Codec.STRING, PageDisplay.ID);
    public static final Setting<Boolean> DEATH_MESSAGES = Setting.player(NAMESPACE, "messages.death", Codec.BOOLEAN, true);

    private DialogueSettings() {}

    /**
     * Shows OpenDialogues in the settings screen: the server's default display and each player's messages.
     *
     * @param displays the registered display ids, read when the page opens.
     */
    public static void declare(@Nonnull OpenSettings settings, @Nonnull Options<String> displays) {
        var group = settings.group(NAMESPACE, "opendialogues.settings.group", 10, null);

        group.page("display", "opendialogues.settings.page.display", 0, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .help("opendialogues.settings.display.help")
             .dropdown(DEFAULT_DISPLAY, displays);

        group.page("messages", "opendialogues.settings.page.messages", 1, HytalePermissionsProvider.GROUP_ADVENTURER)
             .toggle(DEATH_MESSAGES)
             .help("opendialogues.settings.messages.death.help");
    }
}
