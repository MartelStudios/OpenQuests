package com.martelstudios.openquests.livingworldquests.spec;

import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.function.Predicate;

/** Shares outlook matching between assignment triggers and dialogue conditions. */
public record ForecastSpec(@Nullable String eventId, Set<ForecastKind> kinds, @Nullable Double minChance)
    implements Predicate<Forecast> {

    /** Freezes the selection so the spec can identify a forecast episode. */
    public ForecastSpec {
        kinds = Set.copyOf(kinds);
    }

    /** A missing outlook never matches, and LWE's NaN chance fails any minimum. */
    @Override
    public boolean test(@Nullable Forecast forecast) {
        return forecast != null && AnyValue.matches(eventId, forecast.eventId())
            && (kinds.isEmpty() || kinds.contains(forecast.kind()))
            && (minChance == null || forecast.chance() >= minChance);
    }
}
