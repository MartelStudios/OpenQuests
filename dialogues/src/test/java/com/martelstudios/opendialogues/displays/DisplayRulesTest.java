package com.martelstudios.opendialogues.displays;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DisplayRulesTest {

    private final DisplayRules rules = new DisplayRules();

    @Test
    void addsOnTopAndReplacesARuleInPlaceUnlessMoved() {
        rules.set("tag:A", "Chat", null);
        rules.set("tag:B", "Chat", null);
        rules.set("tag:A", "Page", null);

        assertEquals(List.of("tag:B", "tag:A"), targets());
        assertEquals("Page", rules.getRules().getLast().getDisplay());

        rules.set("tag:A", "Page", 1);
        assertEquals(List.of("tag:A", "tag:B"), targets());
    }

    @Test
    void theHighestMatchingRuleComesFirstWhateverItsKind() {
        rules.set("dialogue:intro", "Chat", null);
        rules.set("tag:shop", "Page", null);
        rules.set("*", "Cinematic", null);
        rules.set("pack:other", "Chat", null);

        assertEquals(List.of("*", "tag:shop", "dialogue:intro"), rules.matching("intro", Set.of("shop"), "mine").stream().map(DisplayRules.Choice::source).toList());
    }

    @Test
    void anOldListIsSortedOnceIntoTheOrderItWasTriedIn() {
        rules.set("*", "Cinematic", null);
        rules.set("tag:b", "Chat", null);
        rules.set("dialogue:intro", "Page", null);
        rules.set("tag:a", "Chat", null);

        assertTrue(rules.orderByIndex());
        assertEquals(List.of("dialogue:intro", "tag:a", "tag:b", "*"), targets());
        rules.set("*", "Cinematic", 1);
        assertFalse(rules.orderByIndex());
        assertEquals("*", targets().getFirst());
    }

    @Test
    void movesARuleOnePlaceButNotPastEitherEnd() {
        rules.set("tag:A", "Chat", null);
        rules.set("tag:B", "Chat", null);

        assertTrue(rules.move("tag:A", -1));
        assertEquals(List.of("tag:A", "tag:B"), targets());
        assertFalse(rules.move("tag:A", -1));
        assertFalse(rules.move("tag:B", 1));
        assertTrue(rules.move("tag:A", 1));
        assertEquals(List.of("tag:B", "tag:A"), targets());
        assertFalse(rules.move("tag:C", 1));
    }

    @Test
    void removesOnlyATargetedRule() {
        rules.set("*", "Page", null);

        assertFalse(rules.remove("tag:A"));
        assertTrue(rules.remove("*"));
        assertTrue(rules.getRules().isEmpty());
    }

    @Test
    void acceptsOnlyKnownTargetsWithAValue() {
        assertTrue(DisplayRule.isTarget("*"));
        assertTrue(DisplayRule.isTarget("pack:Undercover"));
        assertFalse(DisplayRule.isTarget("tag:"));
        assertFalse(DisplayRule.isTarget("Quest"));
    }

    private List<String> targets() {
        return rules.getRules().stream().map(DisplayRule::getTarget).toList();
    }
}
