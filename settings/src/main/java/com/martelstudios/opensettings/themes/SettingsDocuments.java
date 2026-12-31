package com.martelstudios.opensettings.themes;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The documents the settings screen draws, by the key a theme replaces them under, and the
 * element ids each one must keep: the screen sets and listens to those.
 */
public final class SettingsDocuments {

    /** Version of these keys and ids; a theme written for another one is not used. */
    public static final int CONTRACT = 1;

    /** The page: {@code #Groups} side list, {@code #PageTitle}, {@code #Components}, {@code #Save}, {@code #Cancel}, {@code #Reset}. */
    public static final String FRAME = "Frame";
    /** A group appended into {@code #Groups}, a button folding it: {@code #Fold}, {@code #Icon}, {@code #Name}. */
    public static final String GROUP_ENTRY = "GroupEntry";
    /** A page link appended into {@code #Groups} under its unfolded group, the text button itself. */
    public static final String PAGE_ENTRY = "PageEntry";
    /** A label, the element itself. */
    public static final String TITLE = "Title";
    /** A label, the element itself. */
    public static final String HELP = "Help";
    /** {@code #Text}, a short label, and {@code #Sample}, the value it introduces. */
    public static final String EXAMPLE = "Example";
    /** {@code #Label}, {@code #CheckBox}. */
    public static final String TOGGLE = "Toggle";
    /**
     * {@code #Label}, {@code #Input} a button holding the {@code #Value} label, and {@code #Options}, hidden, where
     * the screen lists {@link #CHOICE} documents while the player picks. The component grows with them.
     */
    public static final String DROPDOWN = "Dropdown";
    /** {@code #Label}, {@code #Input}, a slider number field. */
    public static final String SLIDER = "Slider";
    /** {@code #Label}, {@code #Input}, a text field. */
    public static final String TEXT = "Text";
    /** {@code #Button}, a text button. */
    public static final String BUTTON = "Button";
    /** {@code #Name} and {@code #Key} labels: an input action, and what to read when it is unknown. A known one hides {@code #Key} and gets the badge of its key appended. */
    public static final String BINDING = "Binding";
    /**
     * {@code #Key} a text field, {@code #Choice} a picker button holding {@code #Value}, {@code #Add} a button,
     * {@code #ChoiceOptions} under the add row, {@code #Rows}, and {@code #FallbackRow} holding the
     * {@code #FallbackLabel} label and the {@code #Fallback} picker button, with {@code #FallbackOptions} under it.
     * The option lists are hidden until their picker opens. The screen sets its height for padding 16, an add
     * row of 44, rows of 42, a fallback row of 44 and {@link #CHOICE_HEIGHT} per option of an open picker.
     */
    public static final String ENTRIES = "Entries";
    /** A pair appended into {@code #Rows}: {@code #Key}, {@code #Note} (hidden unless set) and {@code #Choice} labels, {@code #Raise}, {@code #Lower} and {@code #Remove} buttons. */
    public static final String ENTRY_ROW = "EntryRow";
    /**
     * One option of an open picker, a button holding the {@code #Label} and {@code #Chosen} labels: the screen
     * shows {@code #Chosen} on the chosen option, which it also disables, and {@code #Label} on the others.
     */
    public static final String CHOICE = "Choice";

    /** Where {@link #CARD} documents go, the element itself. */
    public static final String CARDS = "Cards";
    /** A card: {@code #Image} an asset image, hidden unless set, {@code #Name} a label, {@code #Checks} where {@link #CARD_CHECK} documents go. */
    public static final String CARD = "Card";
    /** A check of a card, a button: {@code #Check}, hidden unless checked, {@code #Label}. Disabled when it cannot be unchecked. */
    public static final String CARD_CHECK = "CardCheck";

    /** Height of a {@link #CHOICE} document, margins included, which an Entries list grows by. */
    public static final int CHOICE_HEIGHT = 32;

    public static final List<String> KEYS = List.of(FRAME, GROUP_ENTRY, PAGE_ENTRY, TITLE, HELP, EXAMPLE, TOGGLE, DROPDOWN, SLIDER, TEXT, BUTTON, BINDING, ENTRIES, ENTRY_ROW, CHOICE, CARDS, CARD, CARD_CHECK);

    /** The documents drawn when no theme replaces them. */
    public static final Map<String, String> CLASSIC = KEYS.stream().collect(Collectors.toUnmodifiableMap(Function.identity(), key -> "OpenSettings/Classic/" + key + ".ui"));

    private SettingsDocuments() {}
}
