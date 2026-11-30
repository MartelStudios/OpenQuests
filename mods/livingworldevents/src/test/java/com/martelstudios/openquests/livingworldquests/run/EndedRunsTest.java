package com.martelstudios.openquests.livingworldquests.run;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EndedRunsTest {

    private final UUID player = UUID.randomUUID();
    private final RunOutcome outcome = new RunOutcome(new RunSnapshot("Arena", "blood_moon", "Blood Moon", 42, "ending", 12,
        null, List.of(player), Map.of(), "won"), Optional.of(RunEnding.SUCCESS), "SUCCESS", "won", 4);

    @Test
    void recordSurvivesARestart(@TempDir Path directory) {
        var file = directory.resolve("ended-runs.json");
        new EndedRuns(file, Clock.systemUTC()).record(outcome);

        var restarted = new EndedRuns(file, Clock.systemUTC());
        restarted.load();
        var read = restarted.find(outcome.run().identity()).orElseThrow();

        assertEquals(List.of(player), read.run().participants());
        assertEquals("blood_moon", read.run().eventId());
        assertEquals(Optional.of(RunEnding.SUCCESS), read.ending());
        assertEquals("won", read.result());
        assertEquals(4, read.stage());
    }

    @Test
    void recordExpiresAfterRetention() {
        var start = Instant.parse("2026-11-01T00:00:00Z");
        var ended = new EndedRuns(null, Clock.fixed(start, ZoneOffset.UTC));
        ended.record(outcome);

        var later = new EndedRuns(null, Clock.fixed(start.plus(EndedRuns.RETENTION).plusSeconds(1), ZoneOffset.UTC));
        assertTrue(ended.find(outcome.run().identity()).isPresent());
        assertTrue(later.find(outcome.run().identity()).isEmpty());
    }
}
