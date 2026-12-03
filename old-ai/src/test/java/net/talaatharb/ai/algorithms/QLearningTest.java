package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import net.talaatharb.ai.algorithms.GridSearch.Cell;
import org.junit.jupiter.api.Test;

class QLearningTest {
    @Test
    void deterministicTrainingLearnsALegalGoalReachingPolicy() {
        var result = QLearning.train(2000, 0.2, 0.95, 0.15, 42);
        var again = QLearning.train(2000, 0.2, 0.95, 0.15, 42);
        assertEquals(result.returns(), again.returns());
        assertEquals(QLearning.GOAL, result.greedyPath().getLast());
        assertEquals(QLearning.START, result.greedyPath().getFirst());
        assertFalse(result.greedyPath().contains(QLearning.PIT));
        assertTrue(result.value(QLearning.START) > 0);
        for (int i = 1; i < result.greedyPath().size(); i++) {
            Cell previous = result.greedyPath().get(i - 1);
            assertEquals(result.greedyPath().get(i), QLearning.move(previous, result.action(previous)));
        }
        assertEquals(0, result.value(QLearning.GOAL));
        assertEquals(0, result.value(QLearning.PIT));
    }

    @Test
    void wallsAndBoundariesKeepTheAgentInPlace() {
        assertEquals(new Cell(1, 1), QLearning.move(new Cell(1, 1), 0));
        assertEquals(new Cell(0, 0), QLearning.move(new Cell(0, 0), 2));
        assertThrows(IllegalArgumentException.class, () -> QLearning.train(0, 0.2, 0.95, 0.1, 42));
        assertThrows(IllegalArgumentException.class, () -> QLearning.train(10, 0.2, Double.NaN, 0.1, 42));
    }
}
