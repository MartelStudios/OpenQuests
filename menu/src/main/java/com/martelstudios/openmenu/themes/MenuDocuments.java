package com.martelstudios.openmenu.themes;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The documents the menu draws, by the key a theme replaces them under, and the element ids each one
 * must keep: the menu sets and listens to those.
 */
public final class MenuDocuments {

    /** Version of these keys and ids; a theme written for another one is not used. */
    public static final int CONTRACT = 1;

    /**
     * The menu page: {@code #MenuTabs}, where {@link #TILE}s go, {@code #MenuCommands}, hidden without shortcuts, holding
     * {@code #MenuShortcuts}, where {@link #SHORTCUT}s go, the {@code #MenuStatus} label and {@code #CloseButton}.
     */
    public static final String LAUNCHER = "Launcher";
    /** A tab of the menu page, the button itself: {@code #MenuIcon}, hidden, {@code #MenuMark}, shown without an icon, and {@code #MenuName}. */
    public static final String TILE = "Tile";
    /** A shortcut of the menu page, the text button itself. */
    public static final String SHORTCUT = "Shortcut";
    /**
     * The loop of tabs: the {@code #MenuCurrent} label, the text buttons {@code #MenuFarLeft}, {@code #MenuLeft}, {@code #MenuRight}
     * and {@code #MenuFarRight}, hidden when there is no such tab, and the {@code #MenuAll} button. Placed by absolute anchors,
     * so that hiding a neighbour never moves the open tab.
     */
    public static final String BAR = "Bar";
    /**
     * The organizer inside the settings screen, without an overlay: the {@code #MenuFeedback} label, {@code #MenuRows},
     * where the settings theme's {@code EntryRow}s go, and {@code #MenuEditor} holding the {@code #MenuTitle} and
     * {@code #MenuCommand} fields and the {@code #MenuAdd} button.
     */
    public static final String ORGANIZE = "Organize";

    /** Appended to each {@code EntryRow} of the organizer: the {@code #MenuHide} button, holding {@code #MenuShown} and {@code #MenuHidden}, one shown at a time. */
    public static final String EYE = "Eye";

    public static final List<String> KEYS = List.of(LAUNCHER, TILE, SHORTCUT, BAR, ORGANIZE, EYE);

    /** The documents drawn when no theme replaces them. */
    public static final Map<String, String> CLASSIC = KEYS.stream().collect(Collectors.toUnmodifiableMap(Function.identity(), key -> "OpenMenu/Classic/" + key + ".ui"));

    private MenuDocuments() {}
}
