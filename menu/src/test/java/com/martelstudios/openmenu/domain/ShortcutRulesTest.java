package com.martelstudios.openmenu.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.*;

class ShortcutRulesTest {
    private static final UnaryOperator<String> CANONICAL = root -> switch (root) {
        case "events", "ev", "mod:events" -> "events";
        case "open" -> "omenu";
        default -> null;
    };

    private static ShortcutRules rules(String... entries) {
        return new ShortcutRules(List.of(entries).stream().map(ShortcutRule::decode).toList());
    }

    @Test
    void rejectsUnknownTargetsRecursionAndBlockedAliases() {
        assertTrue(ShortcutRules.NONE.permits("ev show", CANONICAL));
        assertFalse(ShortcutRules.NONE.permits("missing", CANONICAL));
        assertFalse(ShortcutRules.NONE.permits("open", CANONICAL));
        assertFalse(rules("deny events").permits("ev show", CANONICAL));
        assertFalse(rules("deny ev").permits("mod:events show", CANONICAL));
        assertFalse(rules("deny events show").permits("ev show", CANONICAL));
        assertTrue(rules("deny events show").permits("ev list", CANONICAL));
    }

    @Test
    void allowsOnlyTheExactArguments() {
        var limited = rules("allow events show", "deny *");
        assertTrue(limited.permits("events show", CANONICAL));
        assertFalse(limited.permits("events show all", CANONICAL));
        assertFalse(limited.permits("events", CANONICAL));
        assertFalse(ShortcutRules.DENY_ALL.permits("events", CANONICAL));
    }

    @Test
    void firstMatchWinsAndMovesChangePriority() {
        var rules = rules("deny events", "allow events show");
        assertFalse(rules.permits("events show", CANONICAL));
        var moved = rules.moved("events show", -1);
        assertTrue(moved.permits("events show", CANONICAL));
        assertFalse(moved.permits("ev show", CANONICAL));
        assertEquals(moved, moved.moved("events show", -1));
        assertEquals(moved, moved.moved("events", 1));
        assertEquals(moved, moved.moved("missing", 1));
    }

    @Test
    void newRuleGoesFirstInPlaceOfTheOldDecision() {
        var rules = rules("deny events", "allow spawn").with(new ShortcutRule("spawn", false));
        assertEquals(rules("deny spawn", "deny events"), rules);
        assertEquals(rules("deny events"), rules.without("spawn"));
        assertEquals(rules, rules.without("missing"));
    }

    @Test
    void rejectsMalformedRules() {
        for (String invalid : List.of("", "events,", "/events", "omenu", "spawn;op", "events, spawn")) {
            assertThrows(IllegalArgumentException.class, () -> new ShortcutRule(invalid, true));
        }
        assertThrows(IllegalArgumentException.class, () -> ShortcutRule.decode("maybe events"));
        assertEquals("deny events show", ShortcutRule.decode("deny events show").encode());
    }
}
