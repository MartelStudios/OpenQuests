package com.martelstudios.openquests.livingworldquests.run;

/** Carries the outlook used by integrations on the world thread. */
public record Forecast(String eventId, ForecastKind kind, double chance, String line) {}
