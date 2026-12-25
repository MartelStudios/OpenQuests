package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

final class MenuEvent {
    static final BuilderCodec<MenuEvent> CODEC = BuilderCodec.builder(MenuEvent.class, MenuEvent::new)
            .append(new KeyedCodec<>("Action", Codec.STRING), (e, v) -> e.action = v, e -> e.action).add()
            .append(new KeyedCodec<>("Id", Codec.STRING), (e, v) -> e.id = v, e -> e.id).add()
            .append(new KeyedCodec<>("Revision", Codec.STRING), (e, v) -> e.revision = v, e -> e.revision).add()
            .append(new KeyedCodec<>("@Title", Codec.STRING), (e, v) -> e.title = v, e -> e.title).add()
            .append(new KeyedCodec<>("@Command", Codec.STRING), (e, v) -> e.command = v, e -> e.command).add()
            .build();

    String action;
    String id;
    String revision;
    String title;
    String command;

    static final class Bindings {
        private record Target(@Nullable String action, @Nullable String id) {}

        // A new draw invalidates old clicks even when the stored preferences have not changed.
        final String revision = UUID.randomUUID().toString();
        private final Set<Target> targets = new HashSet<>();
        private final UIEventBuilder events;

        Bindings(@Nonnull UIEventBuilder events) {
            this.events = events;
        }

        void bind(@Nonnull String selector, @Nonnull String action) {
            bind(selector, action, null);
        }

        void bind(@Nonnull String selector, @Nonnull String action, @Nullable String id) {
            targets.add(new Target(action, id));
            var data = EventData.of("Action", action).append("Revision", revision);
            if (id != null) data.append("Id", id);
            events.addEventBinding(CustomUIEventBindingType.Activating, selector, data, false);
        }

        boolean accepts(@Nonnull MenuEvent event) {
            return revision.equals(event.revision) && targets.contains(new Target(event.action, event.id))
                    && event.command == null && event.title == null;
        }
    }
}
