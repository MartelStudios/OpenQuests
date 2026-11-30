package com.martelstudios.openquests.livingworldquests.lwe;

import com.hypixel.hytale.event.IEventRegistry;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import dev.noeking.livingworld.api.LweForecastChangedEvent;
import dev.noeking.livingworld.api.LwePlayerActionEvent;
import dev.noeking.livingworld.api.LweRewardsPaidEvent;
import dev.noeking.livingworld.api.LweRunEndedEvent;
import dev.noeking.livingworld.api.LweRunJoinedEvent;
import dev.noeking.livingworld.api.LweRunStartedEvent;
import dev.noeking.livingworld.api.LweRunStepEvent;

/** Contains the third-party event registrations so subscribers only see bridge data. */
public final class LweEventBridge {

    private final LweTranslator translator;
    private final RunEvents events;

    /** Reuses the source's translations and the plugin's shared dispatcher. */
    public LweEventBridge(LweTranslator translator, RunEvents events) {
        this.translator = translator;
        this.events = events;
    }

    /** Receives all event IDs with one Hytale registration per event type. */
    public void register(IEventRegistry registry) {
        registry.registerGlobal(LweRunStartedEvent.class, event -> events.started(translator.run(event.run())));
        registry.registerGlobal(LweRunJoinedEvent.class, event -> events.joined(translator.join(event)));
        registry.registerGlobal(LweRunStepEvent.class, event -> translator.step(event).ifPresent(events::step));
        registry.registerGlobal(LweRunEndedEvent.class, event -> events.ended(translator.outcome(event)));
        registry.registerGlobal(LwePlayerActionEvent.class, event -> translator.action(event).ifPresent(events::action));
        registry.registerGlobal(LweRewardsPaidEvent.class, event -> events.rewarded(translator.reward(event)));
        registry.registerGlobal(LweForecastChangedEvent.class, event -> translator.forecastChange(event).ifPresent(events::forecastChanged));
    }
}
