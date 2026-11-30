package com.martelstudios.openquests.livingworldquests;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;

import java.util.List;
import java.util.Map;

/** Supplies immutable LWE state without loading a third-party plugin. */
public record FakeLweSource(boolean ready, List<RunSnapshot> runs, List<EventInfo> events,
                            Map<String, Forecast> forecasts) implements LweSource {

    /** Keeps lifecycle tests independent of a content catalog and forecasts. */
    public FakeLweSource(List<RunSnapshot> runs) {
        this(true, runs, List.of(), Map.of());
    }

    /** Mirrors the world's partition of the live runs. */
    @Override
    public List<RunSnapshot> runs(String world) {
        return runs.stream().filter(run -> world.equals(run.world())).toList();
    }

    /** Serves the same outlooks whatever the world, which tests pass as null. */
    @Override
    public Map<String, Forecast> forecast(World world) {
        return forecasts;
    }
}
