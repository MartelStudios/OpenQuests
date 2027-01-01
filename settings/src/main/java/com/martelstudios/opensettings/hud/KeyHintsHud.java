package com.martelstudios.opensettings.hud;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.api.KeyHint;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * The keys of the server's mods, drawn like the game's own key hints and above them.
 */
final class KeyHintsHud extends CustomUIHud {

    static final String KEY = "opensettings:key_hints";

    private static final String DOCUMENT = "OpenSettings/KeyHints.ui";
    private static final String ROW = "OpenSettings/KeyHint.ui";

    private final List<KeyHint> hints;

    KeyHintsHud(@Nonnull PlayerRef player, @Nonnull List<KeyHint> hints) {
        super(player, KEY);
        this.hints = hints;
    }

    @Override
    protected void build(@Nonnull UICommandBuilder commandBuilder) {
        commandBuilder.append(DOCUMENT);
        for (int index = 0; index < hints.size(); index++) {
            KeyHint hint = hints.get(index);
            String row = "#KeyHints[" + index + "]";
            commandBuilder.append("#KeyHints", ROW)
                          .set(row + " #Name.TextSpans", Message.translation(hint.nameKey()))
                          // Set on the first draw, the client leaves the key blank
                          .appendInline(row + " #Badge", "HotkeyLabel { InputBindingKey: \"" + hint.actionId() + "\"; }");
        }
    }
}
