package com.martelstudios.opendialogues.displays;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.settings.DialogueSettings;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Which display draws which dialogue, as the server owner set it over what dialogues ask for.
 * Saved as the plugin's config, so {@code /odialogues display} and a hand edit both work.
 */
public class DisplayRules {

    public static final BuilderCodec<DisplayRules> CODEC = BuilderCodec.builder(DisplayRules.class, DisplayRules::new)
                                                                       .append(new KeyedCodec<>("Default", Codec.STRING), (rules, display) -> rules.legacyDefault = display, rules -> rules.legacyDefault)
                                                                       .documentation("Read from OpenDialogues 3 configs only: the default display now lives in OpenSettings.")
                                                                       .add()
                                                                       .append(new KeyedCodec<>("Rules", new ArrayCodec<>(DisplayRule.CODEC, DisplayRule[]::new)), (rules, list) -> rules.rules = list, rules -> rules.rules)
                                                                       .documentation("Ordered display overrides, the first one matching a dialogue winning; empty by default.")
                                                                       .add()
                                                                       .append(new KeyedCodec<>("Version", Codec.INTEGER), (rules, version) -> rules.version = version, rules -> rules.version)
                                                                       .documentation("Format of the rule list; 2 since the first matching rule wins.")
                                                                       .add()
                                                                       .documentation("Configures the server's fallback display and per-dialogue overrides.")
                                                                       .build();

    /**
     * A display to try, and what put it on the list.
     */
    public record Choice(@Nonnull String source, @Nonnull String display) {}

    // Only until DialogueSettingsMigration moves it into OpenSettings, then never written back
    @Nullable
    private volatile String legacyDefault;

    /** The list format where the first matching rule wins, whatever its kind of target. */
    static final int INDEX_ORDER = 2;

    // Absent from configs written before INDEX_ORDER, which keep this value
    private int version = 1;

    // Replaced whole on each change, so a dialogue opening on a world thread reads a consistent list.
    private volatile DisplayRule[] rules = new DisplayRule[0];

    /**
     * @return the displays to try for that dialogue, the first one registered winning: the rules
     * matching it in list order, its own {@code Display}, the default.
     */
    @Nonnull
    public List<Choice> choices(@Nonnull OpenDialogueAsset dialogue) {
        List<Choice> choices = matching(dialogue.getId(), dialogue.getTags(), dialogue.getPack());
        if (dialogue.getDisplay() != null) {
            choices.add(new Choice("Display field", dialogue.getDisplay()));
        }
        choices.add(new Choice("default", getDefault()));
        return choices;
    }

    /**
     * @return the rules matching a dialogue, in list order.
     */
    @Nonnull
    List<Choice> matching(@Nullable String id, @Nonnull Set<String> tags, @Nullable String pack) {
        List<Choice> choices = new ArrayList<>();
        for (DisplayRule rule : rules) {
            String target = rule.getTarget();
            if (target.equals(DisplayRule.ALL)
                || target.equals(DisplayRule.DIALOGUE + id)
                || target.startsWith(DisplayRule.TAG) && tags.contains(target.substring(DisplayRule.TAG.length()))
                || pack != null && target.equals(DisplayRule.PACK + pack)) {
                choices.add(new Choice(target, rule.getDisplay()));
            }
        }
        return choices;
    }

    /**
     * @return the display drawing dialogues that name none and that no rule targets.
     */
    @Nonnull
    public String getDefault() {
        return OpenSettings.get().readServer(DialogueSettings.DEFAULT_DISPLAY);
    }

    /**
     * Saves the default display in OpenSettings, where the settings screen edits it too.
     */
    public void setDefault(@Nonnull String display) {
        OpenSettings.get().write(null, DialogueSettings.DEFAULT_DISPLAY, display);
    }

    /**
     * @return the {@code Default} an OpenDialogues 3 config held, {@code null} once taken.
     */
    @Nullable
    public String takeLegacyDefault() {
        String taken = legacyDefault;
        legacyDefault = null;
        return taken;
    }

    /**
     * Sorts a list written before {@link #INDEX_ORDER} into the order its rules used to be tried in:
     * dialogue rules, tag and pack rules as listed, then {@code *}. Dialogues keep their display.
     *
     * @return whether the list was of the old format, so the caller saves it.
     */
    public synchronized boolean orderByIndex() {
        if (version >= INDEX_ORDER) return false;

        List<DisplayRule> list = new ArrayList<>(Arrays.asList(rules));
        list.sort(Comparator.comparingInt(rule -> rule.getTarget().startsWith(DisplayRule.DIALOGUE) ? 0 : rule.getTarget().equals(DisplayRule.ALL) ? 2 : 1));
        rules = list.toArray(DisplayRule[]::new);
        version = INDEX_ORDER;
        return true;
    }

    /**
     * @return the rules, in the order they are tried.
     */
    @Nonnull
    public List<DisplayRule> getRules() {
        return List.of(rules);
    }

    /**
     * Sets the display for a target, replacing its rule in place, or adding one on top.
     *
     * @param position where to move the rule, from 1, or {@code null} to leave it where it is.
     */
    public synchronized void set(@Nonnull String target, @Nonnull String display, @Nullable Integer position) {
        List<DisplayRule> list = new ArrayList<>(Arrays.asList(rules));
        int index = indexOf(list, target);
        if (index >= 0) {
            list.remove(index);
        }
        int at = position != null ? Math.clamp(position - 1, 0, list.size()) : Math.max(index, 0);
        list.add(at, new DisplayRule(target, display));
        rules = list.toArray(DisplayRule[]::new);
    }

    /**
     * @return whether a rule targeted it.
     */
    public synchronized boolean remove(@Nonnull String target) {
        List<DisplayRule> list = new ArrayList<>(Arrays.asList(rules));
        int index = indexOf(list, target);
        if (index < 0) {
            return false;
        }
        list.remove(index);
        rules = list.toArray(DisplayRule[]::new);
        return true;
    }

    /**
     * Moves the rule on a target one place, swapping it with its neighbour.
     *
     * @param offset -1 to try it earlier, 1 to try it later
     * @return whether it moved: {@code false} when no rule targets it or it already ends the list that way.
     */
    public synchronized boolean move(@Nonnull String target, int offset) {
        List<DisplayRule> list = new ArrayList<>(Arrays.asList(rules));
        int index = indexOf(list, target);
        int to = index + Integer.signum(offset);
        if (index < 0 || to < 0 || to >= list.size()) {
            return false;
        }
        list.add(to, list.remove(index));
        rules = list.toArray(DisplayRule[]::new);
        return true;
    }

    private static int indexOf(@Nonnull List<DisplayRule> list, @Nonnull String target) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getTarget().equals(target)) {
                return i;
            }
        }
        return -1;
    }
}
