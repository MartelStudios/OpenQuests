package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastEpisodesTest {

    private final MovingClock clock = new MovingClock();
    private final ForecastEpisodes episodes = new ForecastEpisodes(clock);
    private final ForecastSpec called = new ForecastSpec("blood_moon", Set.of(ForecastKind.CALLED), null);

    @Test
    void episodeKeepsItsKeyWhileItMatches() {
        String first = episodes.keyOf("Arena", called, forecast(ForecastKind.CALLED)).orElseThrow();
        clock.advance();
        episodes.observe("Arena", forecast(ForecastKind.CALLED));

        assertEquals(first, episodes.keyOf("Arena", called, forecast(ForecastKind.CALLED)).orElseThrow());
    }

    @Test
    void observedEndGivesTheNextEpisodeANewKey() {
        String first = episodes.keyOf("Arena", called, forecast(ForecastKind.CALLED)).orElseThrow();
        clock.advance();
        episodes.observe("Arena", forecast(ForecastKind.CHANCE));

        assertNotEquals(first, episodes.keyOf("Arena", called, forecast(ForecastKind.CALLED)).orElseThrow());
    }

    @Test
    void nonMatchingForecastHasNoKey() {
        assertTrue(episodes.keyOf("Arena", called, forecast(ForecastKind.CHANCE)).isEmpty());
    }

    @Test
    void otherEventsAndWorldsKeepTheirEpisodes() {
        var any = new ForecastSpec(AnyValue.ALL, Set.of(ForecastKind.CALLED), null);
        String arena = episodes.keyOf("Arena", any, forecast(ForecastKind.CALLED)).orElseThrow();
        String other = episodes.keyOf("Other", any, forecast(ForecastKind.CALLED)).orElseThrow();
        clock.advance();
        episodes.observe("Arena", new Forecast("horde", ForecastKind.OFF, Double.NaN, ""));
        episodes.observe("Other", forecast(ForecastKind.CHANCE));

        assertEquals(arena, episodes.keyOf("Arena", any, forecast(ForecastKind.CALLED)).orElseThrow());
        assertNotEquals(other, episodes.keyOf("Other", any, forecast(ForecastKind.CALLED)).orElseThrow());
        assertNotEquals(arena, other);
    }

    private static Forecast forecast(ForecastKind kind) {
        return new Forecast("blood_moon", kind, 1, "");
    }
}
