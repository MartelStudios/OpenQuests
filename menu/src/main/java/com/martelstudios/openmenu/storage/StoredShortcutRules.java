package com.martelstudios.openmenu.storage;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.openmenu.domain.ShortcutRule;
import com.martelstudios.openmenu.domain.ShortcutRules;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.function.UnaryOperator;

/**
 * Keeps the server's shortcut rules in one OpenSettings server value.
 */
public final class StoredShortcutRules {

    private static final Setting<String[]> RULES = Setting.server("openmenu", "rules.v1", Codec.STRING_ARRAY, new String[0]);

    private final OpenSettings settings;

    /**
     * Uses the running OpenSettings service.
     */
    public StoredShortcutRules(@Nonnull OpenSettings settings) {
        this.settings = settings;
    }

    /**
     * @return the stored rules, or a refusal of everything when one of them cannot be read.
     */
    @Nonnull
    public ShortcutRules read() {
        try {
            return new ShortcutRules(Arrays.stream(settings.readServer(RULES)).map(ShortcutRule::decode).toList());
        } catch (IllegalArgumentException | NullPointerException invalidRule) {
            // Keeps the editor usable without silently dropping a restriction
            return ShortcutRules.DENY_ALL;
        }
    }

    /**
     * Stores what {@code change} makes of the current rules.
     *
     * @return whether it changed them.
     */
    public synchronized boolean update(@Nonnull UnaryOperator<ShortcutRules> change) {
        ShortcutRules current = read();
        ShortcutRules next = change.apply(current);
        if (next.equals(current)) return false;
        settings.write(null, RULES, next.entries().stream().map(ShortcutRule::encode).toArray(String[]::new));
        return true;
    }
}
