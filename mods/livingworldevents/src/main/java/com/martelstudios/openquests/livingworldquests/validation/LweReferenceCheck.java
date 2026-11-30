package com.martelstudios.openquests.livingworldquests.validation;

import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

final class LweReferenceCheck {

    private final List<EventInfo> catalog;

    LweReferenceCheck(List<EventInfo> catalog) {
        this.catalog = List.copyOf(catalog);
    }

    List<String> problems(@Nullable String eventId, Collection<String> results) {
        var eligible = catalog.stream().filter(event -> AnyValue.matches(eventId, event.id())).toList();
        if (eligible.isEmpty() && !AnyValue.isAny(eventId)) {
            return List.of("unknown event ID '" + eventId + "'");
        }

        var problems = new ArrayList<String>();
        String eventName = AnyValue.isAny(eventId) ? "any catalog event" : "event '" + eventId + "'";
        for (String result : results) {
            if (AnyValue.isAny(result)) continue;

            boolean known = eligible.stream().flatMap(event -> event.results().stream()).anyMatch(result::equalsIgnoreCase);
            if (!known) problems.add("result '" + result + "' is unavailable for " + eventName);
        }
        return problems;
    }
}
