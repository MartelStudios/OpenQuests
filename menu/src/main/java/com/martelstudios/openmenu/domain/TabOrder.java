package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Immutable order snapshots keyed by stable tab and personal shortcut IDs. */
public final class TabOrder {
    private TabOrder() {}

    /** Keeps unavailable IDs in place and appends unseen IDs in default order. */
    @Nonnull
    public static List<String> reconcile(@Nonnull List<String> saved, @Nonnull List<String> defaults) {
        var order = new LinkedHashSet<>(saved);
        order.addAll(defaults);
        return List.copyOf(order);
    }

    /** Returns the current player's visible subsequence in display order. */
    @Nonnull
    public static List<String> visible(@Nonnull List<String> order, @Nonnull Set<String> allowed) {
        return order.stream().filter(allowed::contains).toList();
    }

    /** Swaps a visible ID with its previous (-1) or next (+1) visible neighbor, if present. */
    @Nonnull
    public static List<String> move(@Nonnull List<String> order, @Nonnull Set<String> allowed, @Nonnull String id, int delta) {
        if (delta != -1 && delta != 1) throw new IllegalArgumentException("Expected a single step");
        int source = order.indexOf(id);
        if (source < 0 || !allowed.contains(id)) return List.copyOf(order);
        for (int target = source + delta; target >= 0 && target < order.size(); target += delta) {
            if (allowed.contains(order.get(target))) {
                var result = new ArrayList<>(order);
                Collections.swap(result, source, target);
                return List.copyOf(result);
            }
        }
        return List.copyOf(order);
    }
}
