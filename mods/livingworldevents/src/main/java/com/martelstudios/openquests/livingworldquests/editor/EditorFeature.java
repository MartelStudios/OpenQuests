package com.martelstudios.openquests.livingworldquests.editor;

import com.hypixel.hytale.builtin.asseteditor.event.AssetEditorFetchAutoCompleteDataEvent;
import com.hypixel.hytale.builtin.asseteditor.event.AssetEditorRequestDataSetEvent;
import com.hypixel.hytale.event.IEventRegistry;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;

/** Makes the event catalog available when authors edit the bridge's fields. */
public final class EditorFeature {

    private final DataSetEvents dataSets;

    /** Keeps the editor independent of LWE startup and implementation. */
    public EditorFeature(LweSource source) {
        dataSets = new DataSetEvents(source);
    }

    /** Registers the dataset responders for the codecs' editor metadata. */
    public void register(IEventRegistry events) {
        events.register(AssetEditorRequestDataSetEvent.class, DataSets.EVENTS, dataSets::events);
        events.register(AssetEditorRequestDataSetEvent.class, DataSets.RESULTS, dataSets::results);
        events.register(AssetEditorFetchAutoCompleteDataEvent.class, DataSets.BOSSES, dataSets::bosses);
    }
}
