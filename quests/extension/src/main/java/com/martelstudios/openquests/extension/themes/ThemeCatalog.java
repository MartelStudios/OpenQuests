package com.martelstudios.openquests.extension.themes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The themes of one screen that can be drawn: those whose display is registered and whose contract
 * matches it. Anything else resolves to {@link #DEFAULT}, so a removed pack never breaks a screen.
 */
public final class ThemeCatalog {

    /**
     * The theme and display every screen falls back to.
     */
    public static final String DEFAULT = "Classic";

    /**
     * What a display offers its themes: the keys it draws, their built-in documents and their version.
     */
    public record DisplayContract(@Nonnull String id, int contract, @Nonnull Map<String, String> documents) {}

    // Shared across catalogs: one is built per draw, and a broken theme should be reported once.
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private final Map<String, DisplayContract> displays;
    private final Function<String, ThemeDeclaration> lookup;
    private final Supplier<? extends Collection<ThemeDeclaration>> all;
    private final Consumer<String> warn;
    private final Set<String> reported;

    /**
     * @param displays the registered displays of the screen, by id
     * @param lookup the declared theme of an id, or {@code null}
     * @param all every declared theme of the screen
     * @param warn where a broken or missing theme is reported, once per message
     */
    public ThemeCatalog(@Nonnull Map<String, DisplayContract> displays, @Nonnull Function<String, ThemeDeclaration> lookup,
                        @Nonnull Supplier<? extends Collection<ThemeDeclaration>> all, @Nonnull Consumer<String> warn) {
        this(displays, lookup, all, warn, ConcurrentHashMap.newKeySet());
    }

    /**
     * Same, reporting each problem once for the whole server rather than once per catalog.
     */
    public static ThemeCatalog shared(@Nonnull Map<String, DisplayContract> displays, @Nonnull Function<String, ThemeDeclaration> lookup,
                                      @Nonnull Supplier<? extends Collection<ThemeDeclaration>> all, @Nonnull Consumer<String> warn) {
        return new ThemeCatalog(displays, lookup, all, warn, REPORTED);
    }

    private ThemeCatalog(Map<String, DisplayContract> displays, Function<String, ThemeDeclaration> lookup,
                         Supplier<? extends Collection<ThemeDeclaration>> all, Consumer<String> warn, Set<String> reported) {
        this.displays = displays;
        this.lookup = lookup;
        this.all = all;
        this.warn = warn;
        this.reported = reported;
    }

    /**
     * @return the ids of the themes that can be drawn, sorted.
     */
    @Nonnull
    public List<String> available() {
        return all.get().stream().filter(theme -> problem(theme) == null).map(ThemeDeclaration::id).sorted().toList();
    }

    /**
     * @return the requested theme, or {@link #DEFAULT} with a warning when it cannot be drawn.
     */
    @Nonnull
    public Theme resolve(@Nonnull String requested) {
        ThemeDeclaration declaration = lookup.apply(requested);
        String problem = declaration == null ? "Theme " + requested + " does not exist" : problem(declaration);
        if (problem == null) return build(declaration, displays.get(declaration.display()));

        if (!requested.equals(DEFAULT)) report(problem + ", drawing " + DEFAULT + " instead");
        ThemeDeclaration classic = lookup.apply(DEFAULT);
        DisplayContract display = displays.get(DEFAULT);
        if (classic != null && problem(classic) == null) return build(classic, displays.get(classic.display()));
        return new Theme(DEFAULT, Map.of(), display == null ? Map.of() : display.documents());
    }

    @Nullable
    private String problem(@Nonnull ThemeDeclaration theme) {
        DisplayContract display = displays.get(theme.display());
        if (display == null) return "Theme " + theme.id() + " dresses display " + theme.display() + ", which is not registered";
        if (display.contract() != theme.contract()) {
            return "Theme " + theme.id() + " was written for contract " + theme.contract() + " of display " + display.id() + ", which is at " + display.contract();
        }
        return null;
    }

    @Nonnull
    private Theme build(@Nonnull ThemeDeclaration theme, @Nonnull DisplayContract display) {
        Map<String, String> documents = new HashMap<>();
        theme.documents().forEach((key, path) -> {
            if (display.documents().containsKey(key)) documents.put(key, path);
            else report("Theme " + theme.id() + " names document " + key + ", which display " + display.id() + " does not draw");
        });
        return new Theme(theme.id(), Map.copyOf(documents), display.documents());
    }

    private void report(@Nonnull String message) {
        if (reported.add(message)) warn.accept(message);
    }
}
