package com.martelstudios.openquests.livingworldquests.editor;

import com.hypixel.hytale.builtin.asseteditor.event.AssetEditorFetchAutoCompleteDataEvent;
import com.hypixel.hytale.builtin.asseteditor.event.AssetEditorRequestDataSetEvent;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot.StepKey;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

final class DataSetEvents {

    private final LweSource source;

    DataSetEvents(LweSource source) {
        this.source = source;
    }

    void events(AssetEditorRequestDataSetEvent event) {
        answer(event, catalog().map(EventInfo::id));
    }

    void results(AssetEditorRequestDataSetEvent event) {
        answer(event, catalog().flatMap(info -> info.results().stream()));
    }

    // Suggest observed boss IDs while allowing authors to enter IDs for future runs.
    void bosses(AssetEditorFetchAutoCompleteDataEvent event) {
        Stream<String> bossIds = source.ready()
            ? source.runs().stream().flatMap(run -> run.steps().keySet().stream())
                .map(StepKey::bossId).filter(Objects::nonNull)
            : Stream.empty();

        String query = event.getQuery().toLowerCase(Locale.ROOT);
        event.setResults(withWildcard(bossIds).filter(id -> id.toLowerCase(Locale.ROOT).contains(query))
            .toArray(String[]::new));
    }

    private Stream<EventInfo> catalog() {
        return source.ready() ? source.events().stream() : Stream.empty();
    }

    private static void answer(AssetEditorRequestDataSetEvent event, Stream<String> ids) {
        event.setResults(withWildcard(ids).toArray(String[]::new));
    }

    private static Stream<String> withWildcard(Stream<String> ids) {
        return Stream.concat(Stream.of(AnyValue.ALL), ids.filter(id -> !AnyValue.isAny(id)).distinct().sorted());
    }
}
