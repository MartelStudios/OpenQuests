package com.martelstudios.openquests.livingworldquests.run;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunEventsTest {

    private final RunSnapshot run = new RunSnapshot("world", "test", "Test", 42, "running", 0,
        null, List.of(), Map.of(), null);

    @Test
    void dispatchesToEverySubscriber() {
        var events = new RunEvents();
        var seen = new ArrayList<RunSnapshot>();
        events.subscribe(recording(seen));
        events.subscribe(recording(seen));

        events.started(run);

        assertEquals(List.of(run, run), seen);
    }

    @Test
    void listenerThatThrowsDoesNotStopOthers() {
        var events = new RunEvents();
        var seen = new ArrayList<RunSnapshot>();
        events.subscribe(new RunLifecycleListener() {
            /** Simulates a failing feature on the event thread. */
            @Override
            public void onStarted(RunSnapshot run) {
                throw new IllegalStateException("Test listener failure");
            }
        });
        events.subscribe(recording(seen));

        events.started(run);
        events.started(run);

        assertEquals(List.of(run, run), seen);
    }

    private RunLifecycleListener recording(List<RunSnapshot> seen) {
        return new RunLifecycleListener() {
            /** Records dispatch without a Hytale event bus. */
            @Override
            public void onStarted(RunSnapshot run) {
                seen.add(run);
            }
        };
    }
}
