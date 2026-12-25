package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;

/**
 * A server's decision on one command, or on every command for {@code *}.
 *
 * @param command the command without its slash
 * @param allow   whether players may use it as a shortcut
 */
public record ShortcutRule(@Nonnull String command, boolean allow) {

    static final String ANY = "*";

    private static final CommandPolicy SYNTAX = new CommandPolicy(command -> true);
    private static final String ALLOW = "allow ";
    private static final String DENY = "deny ";

    /**
     * Refuses commands no shortcut could hold.
     */
    public ShortcutRule {
        if (!command.equals(ANY) && (command.startsWith("/") || !isCommand(command))) throw new IllegalArgumentException("Invalid shortcut rule");
    }

    static boolean isCommand(@Nonnull String command) {
        return SYNTAX.resolve(command).isPresent();
    }

    /**
     * @return the stored form {@link #decode} reads back.
     */
    @Nonnull
    public String encode() {
        return (allow ? ALLOW : DENY) + command;
    }

    /**
     * @throws IllegalArgumentException for an unknown decision or an invalid command.
     */
    @Nonnull
    public static ShortcutRule decode(@Nonnull String entry) {
        if (entry.startsWith(ALLOW)) return new ShortcutRule(entry.substring(ALLOW.length()), true);
        if (entry.startsWith(DENY)) return new ShortcutRule(entry.substring(DENY.length()), false);
        throw new IllegalArgumentException("Missing shortcut decision");
    }
}
