package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ExpertSystemTest {
    @Test
    void chainsReachAFixedPointEvenWhenRulesAreInReverseOrder() {
        var rules = List.of(new ExpertSystem.Rule("second", Set.of("B"), "C"),
                new ExpertSystem.Rule("first", Set.of("A"), "B"));
        var result = ExpertSystem.infer(Set.of("A"), rules);
        assertEquals(Set.of("A", "B", "C"), result.facts());
        assertEquals(List.of("first", "second"), result.trace().stream().map(ExpertSystem.Firing::rule).toList());
    }

    @Test
    void cyclesDoNotFireForeverAndMissingFactsDoNotCountAsFalsePremises() {
        var rules = List.of(new ExpertSystem.Rule("one", Set.of("A"), "B"),
                new ExpertSystem.Rule("two", Set.of("B"), "A"),
                new ExpertSystem.Rule("three", Set.of("C"), "D"));
        var result = ExpertSystem.infer(Set.of("A"), rules);
        assertEquals(Set.of("A", "B"), result.facts());
        assertEquals(1, result.trace().size());
        assertTrue(ExpertSystem.infer(Set.of(), rules).trace().isEmpty());
    }

    @Test
    void exampleExplanationsContainThePrerequisitesForEachNewFact() {
        var result = ExpertSystem.infer(Set.of("slow", "low_disk"), ExpertSystem.exampleRules());
        assertTrue(result.facts().contains("backup_before_cleanup"));
        assertEquals(List.of("R3", "R6"), result.trace().stream().map(ExpertSystem.Firing::rule).toList());
    }
}
