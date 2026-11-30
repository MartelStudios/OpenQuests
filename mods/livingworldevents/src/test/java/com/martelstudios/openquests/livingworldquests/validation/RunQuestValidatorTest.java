package com.martelstudios.openquests.livingworldquests.validation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunQuestValidatorTest {

    @Test
    void descendantsReachNestedStepsOnce() {
        Map<String, List<String>> tree = Map.of(
            "root", List.of("a", "b"),
            "a", List.of("c"),
            "b", List.of("c"));

        assertEquals(Set.of("root", "a", "b", "c"), RunQuestValidator.descendants("root", id -> tree.getOrDefault(id, List.of())));
    }

    @Test
    void descendantsStopOnACycle() {
        Map<String, List<String>> tree = Map.of("root", List.of("a"), "a", List.of("root"));

        assertEquals(Set.of("root", "a"), RunQuestValidator.descendants("root", id -> tree.getOrDefault(id, List.of())));
    }
}
