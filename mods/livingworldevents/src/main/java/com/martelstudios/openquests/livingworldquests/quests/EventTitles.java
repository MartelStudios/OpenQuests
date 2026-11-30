package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.event.IEventRegistry;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Makes display names available to freshly decoded quest assets without a static catalog. */
public final class EventTitles {

    private final LweSource source;

    /** Shares the same catalog used by the bridge's other features. */
    public EventTitles(LweSource source) {
        this.source = source;
    }

    /** Rebinds names when the editor or pack reloads its quest assets. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void register(IEventRegistry registry) {
        registry.register((Class) LoadedAssetsEvent.class, OpenQuestAsset.class, event -> refresh());
    }

    /** Covers assets that loaded before the API became available. */
    public void refresh() {
        if (!source.ready()) return;

        var names = new HashMap<String, String>();
        source.events().forEach(event -> names.put(event.id().toLowerCase(Locale.ROOT), event.name()));
        Map<String, String> catalog = Map.copyOf(names);
        for (var asset : OpenQuestAsset.getAssetMap().getAssetMap().values()) {
            if (asset instanceof LivingWorldQuestsQuestAsset quest) quest.bindEventNames(catalog);
        }
    }
}
