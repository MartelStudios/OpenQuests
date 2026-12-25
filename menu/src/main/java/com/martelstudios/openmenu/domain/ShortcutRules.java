package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * A server's rules in priority order: the first one matching a command decides, before Hytale checks
 * the player's own permissions.
 */
public record ShortcutRules(@Nonnull List<ShortcutRule> entries) {

    /** No rule: player permissions alone decide. */
    public static final ShortcutRules NONE = new ShortcutRules(List.of());
    /** Refuses every shortcut. */
    public static final ShortcutRules DENY_ALL = new ShortcutRules(List.of(new ShortcutRule(ShortcutRule.ANY, false)));

    /**
     * Copies the rules.
     */
    public ShortcutRules {
        entries = List.copyOf(entries);
    }

    /**
     * Puts {@code rule} first, in place of the one on the same command.
     */
    @Nonnull
    public ShortcutRules with(@Nonnull ShortcutRule rule) {
        List<ShortcutRule> next = new ArrayList<>(without(rule.command()).entries);
        next.addFirst(rule);
        return new ShortcutRules(next);
    }

    /**
     * Drops the rule on {@code command}, if any.
     */
    @Nonnull
    public ShortcutRules without(@Nonnull String command) {
        return new ShortcutRules(entries.stream().filter(rule -> !rule.command().equals(command)).toList());
    }

    /**
     * Swaps the rule on {@code command} with the one {@code offset} places away; the same rules when there is none.
     */
    @Nonnull
    public ShortcutRules moved(@Nonnull String command, int offset) {
        int source = entries.stream().map(ShortcutRule::command).toList().indexOf(command);
        int target = source + offset;
        if (source < 0 || target < 0 || target >= entries.size()) return this;

        List<ShortcutRule> next = new ArrayList<>(entries);
        Collections.swap(next, source, target);
        return new ShortcutRules(next);
    }

    /**
     * An allowance matches the exact command; a denial also covers its aliases, and all its arguments
     * unless it names some.
     *
     * @param canonical the name of the command registered under a name or an alias, {@code null} when there is none
     */
    public boolean permits(@Nonnull String command, @Nonnull UnaryOperator<String> canonical) {
        String root = command.split(" ", 2)[0];
        String name = canonical.apply(root);
        if (name == null || !ShortcutRule.isCommand(name)) return false;

        for (ShortcutRule rule : entries) {
            String key = rule.command();
            if (key.equals(ShortcutRule.ANY) || key.equals(command)) return rule.allow();
            if (rule.allow()) continue;

            String[] parts = key.split(" ", 2);
            if (parts.length == 2 && !command.substring(root.length()).equals(" " + parts[1])) continue;
            if (name.equalsIgnoreCase(parts[0]) || root.equalsIgnoreCase(parts[0]) || name.equalsIgnoreCase(canonical.apply(parts[0]))) return false;
        }
        return true;
    }
}
