package com.martelstudios.openquests.livingworldquests.lwe;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import dev.noeking.livingworld.api.LweApi;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Adapts the LWE facade to stable bridge data. */
public final class LweApiSource implements LweSource {

    private final LweTranslator translator;

    /** Shares translation rules with the event bridge. */
    public LweApiSource(LweTranslator translator) {
        this.translator = translator;
    }

    /** {@inheritDoc} */
    @Override
    public boolean ready() {
        try {
            // Reading the field at runtime avoids inlining the compile-time version.
            return LweApi.class.getField("VERSION").getInt(null) == 1 && LweApi.ready();
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return false;
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<EventInfo> events() {
        return LweApi.events().stream().map(translator::event).toList();
    }

    /** {@inheritDoc} */
    @Override
    public List<RunSnapshot> runs() {
        return LweApi.runs().stream().map(translator::run).toList();
    }

    /** {@inheritDoc} */
    @Override
    public List<RunSnapshot> runs(String world) {
        return LweApi.runs(world).stream().map(translator::run).toList();
    }

    /** {@inheritDoc} */
    @Override
    public Map<String, Forecast> forecast(World world) {
        Map<String, Forecast> forecasts = new HashMap<>();
        LweApi.forecast(world).forEach((event, value) ->
            translator.forecast(value).ifPresent(forecast -> forecasts.put(event, forecast)));
        return Map.copyOf(forecasts);
    }
}
