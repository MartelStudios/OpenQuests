package com.martelstudios.openquests.livingworldquests.run;

import javax.annotation.Nullable;

/** Preserves the previous outlook when one was known. */
public record ForecastChange(String world, Forecast forecast, @Nullable Forecast previous) {}
