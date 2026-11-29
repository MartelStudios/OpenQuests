package com.martelstudios.opendialogues.routers.impl.weighted;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.routers.DialogueSelector;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.opendialogues.routers.TargetResolver;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws one of the entries whose condition holds, the heavier the likelier, anew for each dialogue
 * a character shows the player, so a preview draws the same. An
 * entry leading nowhere is set aside and the draw runs again among the rest.
 */
public class OpenDialoguesWeightedSelector extends DialogueSelector {

    public static final String TYPE = "Weighted";

    public static final BuilderCodec<OpenDialoguesWeightedSelector> CODEC = BuilderCodec.builder(OpenDialoguesWeightedSelector.class, OpenDialoguesWeightedSelector::new, DialogueSelector.BASE_CODEC)
                                                                           .append(new KeyedCodec<>("Entries", new ArrayCodec<>(OpenDialoguesWeightedEntry.CODEC, OpenDialoguesWeightedEntry[]::new)), (selector, entries) -> selector.entries = entries, selector -> selector.entries)
                                                                           .documentation("Candidates for the weighted draw, empty by default.")
                                                                           .add()
                                                                           .documentation("Randomly chooses a target from eligible entries using their relative weights.")
                                                                           .build();

    /**
     * A target with its weight, eligible when its condition holds or when it has none.
     */
    public static class OpenDialoguesWeightedEntry {

        public static final BuilderCodec<OpenDialoguesWeightedEntry> CODEC = BuilderCodec.builder(OpenDialoguesWeightedEntry.class, OpenDialoguesWeightedEntry::new)
                                                                    .append(new KeyedCodec<>("Weight", Codec.INTEGER), (entry, weight) -> entry.weight = weight, entry -> entry.weight)
                                                                    .documentation("Relative chance of choosing this candidate, defaulting to 1.")
                                                                    .add()
                                                                    .append(new KeyedCodec<>("When", DialogueCondition.CODEC), (entry, when) -> entry.when = when, entry -> entry.when)
                                                                    .documentation("Condition that must hold to include this candidate, with no restriction by default.")
                                                                    .add()
                                                                    .append(new KeyedCodec<>("Then", OpenDialoguesTarget.CODEC, true), (entry, then) -> entry.then = then, entry -> entry.then)
                                                                    .documentation("Dialogue or router to resolve if this candidate is drawn.")
                                                                    .add()
                                                                    .validator((entry, results) -> {
                                                                        if (entry.weight <= 0) results.fail("Weight must be above 0");
                                                                    })
                                                                    .documentation("Defines one candidate for a weighted dialogue draw.")
                                                                    .build();

        protected int weight = 1;

        @Nullable
        protected DialogueCondition when;

        protected OpenDialoguesTarget then;

        protected OpenDialoguesWeightedEntry() {}
    }

    protected OpenDialoguesWeightedEntry[] entries = new OpenDialoguesWeightedEntry[0];

    protected OpenDialoguesWeightedSelector() {}

    @Nullable
    @Override
    public OpenDialogueAsset select(@Nonnull ConditionContext context, @Nonnull TargetResolver resolver) {
        List<OpenDialoguesWeightedEntry> eligible = new ArrayList<>(entries.length);
        int total = 0;
        for (OpenDialoguesWeightedEntry entry : entries) {
            if (entry.when == null || entry.when.test(context)) {
                eligible.add(entry);
                total += entry.weight;
            }
        }

        while (!eligible.isEmpty()) {
            OpenDialoguesWeightedEntry drawn = draw(eligible, resolver.random().nextInt(total));
            OpenDialogueAsset dialogue = resolver.resolve(drawn.then);
            if (dialogue != null) return dialogue;

            eligible.remove(drawn);
            total -= drawn.weight;
        }
        return null;
    }

    @Nonnull
    private static OpenDialoguesWeightedEntry draw(@Nonnull List<OpenDialoguesWeightedEntry> eligible, int roll) {
        for (OpenDialoguesWeightedEntry entry : eligible) {
            roll -= entry.weight;
            if (roll < 0) return entry;
        }
        return eligible.getLast();
    }

    @Nonnull
    @Override
    public List<OpenDialoguesTarget> targets() {
        List<OpenDialoguesTarget> targets = new ArrayList<>(entries.length);
        for (OpenDialoguesWeightedEntry entry : entries) targets.add(entry.then);
        return targets;
    }

    @Nonnull
    @Override
    public List<DialogueCondition> conditions() {
        List<DialogueCondition> conditions = new ArrayList<>(entries.length);
        for (OpenDialoguesWeightedEntry entry : entries) {
            if (entry.when != null) conditions.add(entry.when);
        }
        return conditions;
    }
}
