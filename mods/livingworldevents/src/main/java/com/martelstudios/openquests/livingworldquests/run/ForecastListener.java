package com.martelstudios.openquests.livingworldquests.run;

/** Keeps forecasts separate from run lifecycle subscriptions. */
@FunctionalInterface
public interface ForecastListener {

    /** Reacts on the event thread while the translated data is current. */
    void onForecastChange(ForecastChange moment);
}
