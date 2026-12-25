package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Server restrictions for personal menu shortcuts. */
public final class CommandPolicy {
    private static final Pattern COMMAND = Pattern.compile("[a-zA-Z0-9_.:-]++(?: [a-zA-Z0-9_.:-]++)*+");
    private final Predicate<String> allowed;

    /** Reasons a shortcut cannot be saved or run. */
    public enum Failure { FORMAT, ARGUMENTS, UNKNOWN, PERMISSION, RULE }

    /** A normalized command on success or the first failed check. */
    public record Decision(@Nullable String command, @Nullable Failure failure) {}

    /** Snapshots valid entries, ignoring malformed commands and recursive menu calls. */
    public CommandPolicy(@Nonnull Collection<String> allowed) {
        var entries = allowed.stream().map(CommandPolicy::parse)
                .flatMap(Optional::stream).collect(Collectors.toUnmodifiableSet());
        this.allowed = entries::contains;
    }

    /** Evaluates live restrictions after checking syntax. */
    public CommandPolicy(@Nonnull Predicate<String> allowed) {
        this.allowed = allowed;
    }

    /** Adds a restriction without relaxing existing limits. */
    @Nonnull
    public CommandPolicy restrict(@Nonnull Predicate<String> check) {
        return new CommandPolicy(allowed.and(check));
    }

    /** Checks input at creation or activation and returns the slashless player command. */
    @Nonnull
    public Optional<String> resolve(@Nullable String input) {
        return Optional.ofNullable(check(input, command -> null).command());
    }

    /** Checks syntax, live player access and server restrictions without executing the command. */
    @Nonnull
    public Decision check(@Nullable String input, @Nonnull Function<String, Failure> access) {
        var parsed = parse(input);
        if (parsed.isEmpty()) return new Decision(null, Failure.FORMAT);
        String command = parsed.get();
        Failure failure = access.apply(command);
        if (failure != null) return new Decision(null, failure);
        if (!allowed.test(command)) return new Decision(null, Failure.RULE);
        return new Decision(command, null);
    }

    @Nonnull
    private static Optional<String> parse(@Nullable String input) {
        if (input == null || input.length() > 256) return Optional.empty();
        String command = input.startsWith("/") ? input.substring(1) : input;
        if (!COMMAND.matcher(command).matches()) return Optional.empty();
        String root = command.split(" ", 2)[0];
        String name = root.substring(root.lastIndexOf(':') + 1);
        if (name.equalsIgnoreCase("omenu") || name.equalsIgnoreCase("menu")) return Optional.empty();
        return Optional.of(command);
    }
}
