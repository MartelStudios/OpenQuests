package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

/** The tabs as a ring turned so that the open one comes to the middle. */
public final class TabLoop {

    /** How many tabs show at once, the open one in the middle. */
    public static final int SLOTS = 5;

    private static final int MIDDLE = SLOTS / 2;
    // The nearest neighbours fill first, the next tab before the previous one
    private static final int[] OFFSETS = {0, 1, -1, 2, -2};

    private TabLoop() {}

    /**
     * @param open one of {@code tabs}
     * @return {@link #SLOTS} tabs from left to right, {@code null} where too few are left to show each once.
     */
    @Nonnull
    public static List<String> around(@Nonnull List<String> tabs, @Nonnull String open) {
        int middle = tabs.indexOf(open);
        if (middle < 0) throw new IllegalArgumentException("Not a tab: " + open);

        String[] slots = new String[SLOTS];
        for (int i = 0; i < Math.min(SLOTS, tabs.size()); i++) {
            slots[MIDDLE + OFFSETS[i]] = tabs.get(Math.floorMod(middle + OFFSETS[i], tabs.size()));
        }
        return Arrays.asList(slots);
    }
}
