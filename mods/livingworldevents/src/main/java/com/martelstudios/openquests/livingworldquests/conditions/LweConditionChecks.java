package com.martelstudios.openquests.livingworldquests.conditions;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.spec.EventSpec;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;
import com.martelstudios.openquests.livingworldquests.spec.StepSpec;

import javax.annotation.Nullable;

/** What the dialogue conditions decide, kept apart from OpenDialogues so it is tested without a server. */
public final class LweConditionChecks {

    private LweConditionChecks() {}

    /** Holds when a live run of that world matches; an unready API holds nothing. */
    public static boolean runActive(LweSource source, String world, @Nullable String event, @Nullable RunStep step,
                                    @Nullable String boss, @Nullable Integer minValue) {
        if (!source.ready()) return false;

        var eventSpec = new EventSpec(event);
        var stepSpec = step == null ? null : new StepSpec(step, boss, minValue, null);
        return source.runs(world).stream().anyMatch(run -> eventSpec.test(run) && (stepSpec == null || stepSpec.heldBy(run)));
    }

    /** Holds when an outlook of that world matches; called on the world's thread, as LWE requires. */
    public static boolean forecast(LweSource source, World world, ForecastSpec spec) {
        return source.ready() && source.forecast(world).values().stream().anyMatch(spec);
    }

    /** Holds when LWE knows the event and has it switched on. */
    public static boolean eventEnabled(LweSource source, @Nullable String event) {
        return event != null && source.ready()
            && source.events().stream().anyMatch(info -> info.enabled() && info.id().equalsIgnoreCase(event));
    }
}
