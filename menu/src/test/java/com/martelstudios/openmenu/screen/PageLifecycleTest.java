package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPage;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEvent;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEventType;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.entity.entities.player.pages.PageManager;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PageLifecycleTest {
    @Test
    void replacementAndUnidentifiedDismissBothNotifyTheCurrentOwner() {
        var pages = new PageManager() {
            /** Suppresses network writes while exercising the server lifecycle. */
            @Override
            public void updateLegacyCustomPage(CustomPage page) {}
        };
        var first = new Destination();
        var replacement = new Destination();
        pages.openCustomPage(null, null, first);
        pages.openCustomPage(null, null, replacement);
        assertEquals(1, first.dismissals);
        assertSame(replacement, pages.getCustomPage());

        var event = new CustomPageEvent();
        event.type = CustomPageEventType.Dismiss;
        pages.handleLegacyCustomPageEvent(null, null, event);
        assertEquals(1, replacement.dismissals);
        assertNull(pages.getCustomPage());
    }

    private static final class Destination extends CustomUIPage {
        private int dismissals;

        Destination() {
            super(null, CustomPageLifetime.CanDismiss);
        }

        /** Requires no world state or UI assets. */
        @Override
        public void build(Ref<EntityStore> ref, UICommandBuilder ui, UIEventBuilder events, Store<EntityStore> store) {}

        /** Records the callback available to the page owner. */
        @Override
        public void onDismiss(Ref<EntityStore> ref, Store<EntityStore> store) {
            dismissals++;
        }
    }
}
