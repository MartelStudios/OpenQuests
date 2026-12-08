package com.martelstudios.openquests.extension.hud;

import java.util.Map;

/**
 * The documents the Classic tracker draws, by the key a theme replaces them under.
 */
public final class HudDocuments {

    public static final String HUD = "Hud";
    public static final String ROW = "Row";
    public static final String GROUP = "Group";
    public static final String SEPARATOR = "Separator";

    /**
     * Today's documents, which a server choosing no theme keeps drawing.
     */
    public static final Map<String, String> CLASSIC = Map.of(
            HUD, "OpenQuests/Hud/QuestTrackerHud.ui",
            ROW, "OpenQuests/Hud/QuestTrackerRow.ui",
            GROUP, "OpenQuests/Hud/QuestTrackerGroup.ui",
            SEPARATOR, "OpenQuests/Hud/QuestTrackerSeparator.ui");

    private HudDocuments() {}
}
