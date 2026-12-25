package com.martelstudios.openmenu.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandPolicyTest {
    private final CommandPolicy policy = new CommandPolicy(List.of("/events menu", "spawn"));

    @Test
    void stripsOneOptionalSlashOnEitherSide() {
        assertEquals(Optional.of("events menu"), policy.resolve("/events menu"));
        assertEquals(Optional.of("events menu"), policy.resolve("events menu"));
        assertEquals(Optional.of("spawn"), policy.resolve("/spawn"));
    }

    @Test
    void requiresAnExactMatchIncludingArgumentsAndCase() {
        for (String input : List.of("events", "EVENTS menu", "events  menu", "events menu ", "events menu all", "//spawn", "")) {
            assertTrue(policy.resolve(input).isEmpty(), input);
        }
        assertTrue(policy.resolve(null).isEmpty());
    }

    @Test
    void rejectsUnsafeEntriesEvenWhenConfigured() {
        var entries = List.of("/menu", "OMENU edit", "plugin:menu", "events\nmenu", "events\tmenu",
                "spawn;op", "spawn && op", "spawn|op", "//spawn", "spawn\r", "spawn\u0000");
        var unsafe = new CommandPolicy(entries);
        for (String entry : entries) assertTrue(unsafe.resolve(entry).isEmpty(), entry);
    }

    @Test
    void removedPermissionInvalidatesTheSavedCommand() {
        String saved = policy.resolve("/events menu").orElseThrow();
        assertTrue(new CommandPolicy(List.of()).resolve(saved).isEmpty());
    }
}
