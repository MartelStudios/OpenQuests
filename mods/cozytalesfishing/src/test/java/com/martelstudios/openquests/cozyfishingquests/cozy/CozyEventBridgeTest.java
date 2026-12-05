package com.martelstudios.openquests.cozyfishingquests.cozy;

import com.hexvane.cozytalefishing.event.FishingCatchEvent;
import com.martelstudios.openquests.cozyfishingquests.fishing.CatchKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CozyEventBridgeTest {

    @Test
    void everyModKindMapsToTheSameKind() {
        for (FishingCatchEvent.Kind kind : FishingCatchEvent.Kind.values()) {
            assertEquals(kind.name(), CozyEventBridge.kindOf(kind).name());
        }
        assertEquals(FishingCatchEvent.Kind.values().length, CatchKind.values().length);
    }
}
