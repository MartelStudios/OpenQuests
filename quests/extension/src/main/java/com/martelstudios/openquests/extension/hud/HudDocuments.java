package com.martelstudios.openquests.extension.hud;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The documents the Classic tracker draws, by the key a theme replaces them under.
 */
public final class HudDocuments {

    public static final String HUD = "Hud";
    public static final String ROW = "Row";
    public static final String GROUP = "Group";
    public static final String SEPARATOR = "Separator";

    /** Named values only: the colours a line takes as its quest runs and ends. */
    public static final String COMMON = "Common";

    /**
     * Today's documents, which a server choosing no theme keeps drawing.
     */
    public static final Map<String, String> CLASSIC = Map.of(
            HUD, "OpenQuests/Hud/QuestTrackerHud.ui",
            ROW, "OpenQuests/Hud/QuestTrackerRow.ui",
            GROUP, "OpenQuests/Hud/QuestTrackerGroup.ui",
            SEPARATOR, "OpenQuests/Hud/QuestTrackerSeparator.ui",
            COMMON, "OpenQuests/Hud/QuestTrackerCommon.ui");

    /**
     * Every named value the Classic tracker reads from the {@link #COMMON} document. A theme replacing
     * {@code Common} defines each of them: the client cannot fall back on Classic for one name.
     */
    public static final Set<String> COMMON_NAMES = union(QuestHudRows.COMMON_NAMES, QuestTrackerHud.COMMON_NAMES);

    private static Set<String> union(Set<String> first, Set<String> second) {
        Set<String> names = new HashSet<>(first);
        names.addAll(second);
        return Set.copyOf(names);
    }

    private HudDocuments() {}
}
