package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PropositionalLogicTest {
    @Test
    void implicationChainEntailsItsConclusion() {
        var result = PropositionalLogic.evaluate("Rain => Wet\nWet => Slippery\nRain", "Slippery");
        assertTrue(result.entailed());
        assertEquals(result.entailed(), result.aimaEntailed());
        assertEquals(1, result.satisfyingModels());
        assertEquals(8, result.rows().size());
    }

    @Test
    void queryOnlySymbolsAreEnumeratedAndProduceCounterexamples() {
        var result = PropositionalLogic.evaluate("Rain", "Wet");
        assertFalse(result.entailed());
        assertFalse(result.aimaEntailed());
        assertEquals(2, result.satisfyingModels());
        assertTrue(result.rows().stream().anyMatch(r -> r.knowledgeBase() && !r.query()));
    }

    @Test
    void inconsistentKnowledgeBaseHasVacuousEntailment() {
        var result = PropositionalLogic.evaluate("Rain\n~Rain", "Wet");
        assertEquals(0, result.satisfyingModels());
        assertTrue(result.entailed());
        assertTrue(result.aimaEntailed());
    }

    @Test
    void malformedAndOversizedInputsAreRejected() {
        assertThrows(RuntimeException.class, () -> PropositionalLogic.evaluate("Rain =>", "Wet"));
        assertThrows(IllegalArgumentException.class, () -> PropositionalLogic.evaluate(
                "A & B & C & D & E & F & G & H & I & J & K", "A"));
        assertThrows(IllegalArgumentException.class, () -> PropositionalLogic.evaluate("", "A"));
    }
}
