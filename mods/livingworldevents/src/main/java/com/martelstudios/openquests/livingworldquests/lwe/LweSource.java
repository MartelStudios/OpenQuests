package com.martelstudios.openquests.livingworldquests.lwe;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;

import java.util.List;
import java.util.Map;

/** Lets features read LWE state without depending on the implementation of its API. */
public interface LweSource {

    /** Guards callers when the expected contract is unavailable. */
    boolean ready();

    /** Supplies the catalog that validates and labels authored event IDs. */
    List<EventInfo> events();

    /** Recovers run identity across restarts, including runs that emit no start event. */
    List<RunSnapshot> runs();

    /** Limits a player's lookup to one world. */
    List<RunSnapshot> runs(String world);

    /** Reads outlooks on the world's thread, as required by LWE. */
    Map<String, Forecast> forecast(World world);
}
