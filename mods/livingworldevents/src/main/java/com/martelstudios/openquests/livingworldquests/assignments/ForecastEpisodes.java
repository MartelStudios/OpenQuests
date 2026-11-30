package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;

import javax.annotation.Nullable;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the occasion key of a forecast trigger: one key per span during which a trigger's forecast
 * keeps matching, so a span hands out once per holder and a later span hands out again.
 */
public final class ForecastEpisodes {

    private static final String PREFIX = "lwe-forecast:";

    // Kept in memory only: after a restart a still matching forecast starts a new episode and hands out again.
    private final Map<Episode, Instant> started = new ConcurrentHashMap<>();
    private final Clock clock;

    /** Takes the clock so tests can tell episodes apart. */
    public ForecastEpisodes(Clock clock) {
        this.clock = clock;
    }

    /** Ends the episodes of that event the new outlook no longer matches, even with nobody online. */
    public void observe(String world, Forecast current) {
        started.keySet().removeIf(episode -> episode.world().equals(world)
            && episode.eventId().equals(current.eventId()) && !episode.spec().test(current));
    }

    /** Starts the episode on its first sighting, so later arrivals share the key of earlier ones. */
    public Optional<String> keyOf(String world, ForecastSpec spec, Forecast current) {
        if (!spec.test(current)) return Optional.empty();

        var start = started.computeIfAbsent(new Episode(world, current.eventId(), spec), ignored -> clock.instant());
        return Optional.of(PREFIX + world + ":" + current.eventId() + ":" + start.toEpochMilli());
    }

    private record Episode(String world, String eventId, ForecastSpec spec) {}
}
