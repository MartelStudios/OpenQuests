package com.martelstudios.openquests.livingworldquests.editor;

import com.hypixel.hytale.codec.schema.metadata.ui.UIEditor;

/** Links authored filters to the choices that the editor requests from the bridge. */
public final class DataSets {

    static final String EVENTS = "livingworldquests:events";
    static final String RESULTS = "livingworldquests:results";
    static final String BOSSES = "livingworldquests:bosses";

    public static final UIEditor EVENT_DROPDOWN = new UIEditor(new UIEditor.Dropdown(EVENTS));
    public static final UIEditor RESULT_DROPDOWN = new UIEditor(new UIEditor.Dropdown(RESULTS));
    public static final UIEditor BOSS_AUTOCOMPLETE = new UIEditor(new UIEditor.TextField(BOSSES));

    private DataSets() {}
}
