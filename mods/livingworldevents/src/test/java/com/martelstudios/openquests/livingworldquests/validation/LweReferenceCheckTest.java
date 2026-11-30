package com.martelstudios.openquests.livingworldquests.validation;

import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LweReferenceCheckTest {

    private final LweReferenceCheck check = new LweReferenceCheck(List.of(
        new EventInfo("drill", "Drill Defense", "local", true, List.of("won", "lost")),
        new EventInfo("hunt", "Treasure Hunt", "rare", false, List.of("caught"))));

    @Test
    void validReferencesIgnoreCaseIncludingDisabledEvents() {
        assertTrue(check.problems("DRILL", List.of("Won", "LOST")).isEmpty());
        assertTrue(check.problems("HUNT", List.of("Caught")).isEmpty());
    }

    @Test
    void wildcardEventAcceptsResultsAcrossTheCatalog() {
        assertTrue(check.problems("ALL", List.of("won", "caught")).isEmpty());
        assertTrue(check.problems(null, List.of("ALL")).isEmpty());
    }

    @Test
    void invalidResultsAreListedForTheSelectedEvent() {
        assertEquals(List.of("result 'caught' is unavailable for event 'drill'",
            "result 'unknown' is unavailable for event 'drill'"), check.problems("drill", List.of("caught", "won", "unknown")));
    }

    @Test
    void unknownEventReportsTheEventOnce() {
        assertEquals(List.of("unknown event ID 'new_event'"), check.problems("new_event", List.of("caught")));
    }
}
