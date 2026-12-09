package com.martelstudios.opendialogues.settings;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.opendialogues.displays.DisplayRule;
import com.martelstudios.opendialogues.displays.DisplayRules;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * The settings OpenDialogues keeps in OpenSettings, and the pages it shows them on. Labels follow the
 * OpenSettings convention, {@code opendialogues.settings.<key>}.
 */
public final class DialogueSettings {

    public static final String NAMESPACE = "opendialogues";

    private static final String FORMAT = "opendialogues.settings.display.format";
    private static final String EXAMPLE = "opendialogues.settings.display.example";

    public static final Setting<String> DEFAULT_DISPLAY = Setting.server(NAMESPACE, "display.default", Codec.STRING, PageDisplay.ID);
    public static final Setting<Boolean> DEATH_MESSAGES = Setting.player(NAMESPACE, "messages.death", Codec.BOOLEAN, true);

    private DialogueSettings() {}

    /**
     * Shows OpenDialogues in the settings screen: the server's display rules ending on the default
     * display, and each player's messages.
     *
     * @param displays the registered display ids, read when the page opens.
     * @param rules    the config {@code /odialogues display} edits too, saved on each change.
     */
    public static void declare(@Nonnull OpenSettings settings, @Nonnull Options<String> displays, @Nonnull Config<DisplayRules> rules) {
        var group = settings.group(NAMESPACE, "opendialogues.settings.group", 10, null);

        group.page("display", "opendialogues.settings.page.display", 0, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
             .help("opendialogues.settings.display.rules.help")
             .title("opendialogues.settings.display.target.dialogue.title")
             .help("opendialogues.settings.display.target.dialogue")
             .example(FORMAT, "dialogue:<id>")
             .example(EXAMPLE, "dialogue:village_greeting")
             .title("opendialogues.settings.display.target.tag.title")
             .help("opendialogues.settings.display.target.tag")
             .example(FORMAT, "tag:<tag>")
             .example(EXAMPLE, "tag:merchant")
             .title("opendialogues.settings.display.target.pack.title")
             .help("opendialogues.settings.display.target.pack")
             .example(FORMAT, "pack:<pack>")
             .example(EXAMPLE, "pack:my_adventure")
             .title("opendialogues.settings.display.target.all.title")
             .help("opendialogues.settings.display.target.all")
             .example(FORMAT, "*")
             .title("opendialogues.settings.display.rules")
             .help("opendialogues.settings.display.rules.order")
             .entries(() -> rows(rules.get().getRules()),
                      displays,
                      // A new rule lands on top, right under the row that added it
                      (target, display) -> {
                          if (!DisplayRule.isTarget(target)) return false;
                          rules.get().set(target, display, 1);
                          rules.save();
                          return true;
                      },
                      target -> saved(rules, rules.get().remove(target)),
                      (target, offset) -> saved(rules, rules.get().move(target, offset)),
                      DEFAULT_DISPLAY);

        group.page("messages", "opendialogues.settings.page.messages", 1, HytalePermissionsProvider.GROUP_ADVENTURER)
             .toggle(DEATH_MESSAGES)
             .help("opendialogues.settings.messages.death.help");
    }

    /**
     * @return the rules as the list shows them, each one under a {@code *} rule marked as never applying.
     */
    @Nonnull
    static List<Component.Entries.Row> rows(@Nonnull List<DisplayRule> rules) {
        List<Component.Entries.Row> rows = new ArrayList<>();
        boolean shadowed = false;
        for (DisplayRule rule : rules) {
            rows.add(new Component.Entries.Row(rule.getTarget(), rule.getDisplay(), shadowed ? "opendialogues.settings.display.shadowed" : null));
            shadowed |= rule.getTarget().equals(DisplayRule.ALL);
        }
        return rows;
    }

    private static boolean saved(@Nonnull Config<DisplayRules> rules, boolean changed) {
        if (changed) rules.save();
        return changed;
    }
}
