package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class LinearSvmTest {
    @Test
    void primalOptimizationLearnsASeparatorAndLowersTheObjective() {
        var data = List.of(new LinearSvm.Sample(-1, 0, -1), new LinearSvm.Sample(1, 0, 1));
        var result = LinearSvm.train(data, 10, 1000);
        assertEquals(-1, result.model().predict(-0.5, 0));
        assertEquals(1, result.model().predict(0.5, 0));
        assertEquals(0, result.model().bias(), 1e-12);
        assertTrue(result.model().wx() > 0.9);
        assertTrue(result.progress().getLast().objective() < result.progress().getFirst().objective());
        var lowerPenalty = LinearSvm.train(data, 0.1, 1000);
        assertTrue(result.model().wx() > lowerPenalty.model().wx());
    }

    @Test
    void trainingIsReproducibleAndGeneralizesToIndependentData() {
        var data = LinearSvm.dataset(200, 42);
        var result = LinearSvm.train(data, 10, 1000);
        assertEquals(result, LinearSvm.train(data, 10, 1000));
        assertTrue(LinearSvm.accuracy(result.model(), LinearSvm.dataset(500, 43)) > 0.8);
        assertEquals(LinearSvm.objective(result.model(), data, 10),
                result.progress().getLast().objective(), 1e-12);
    }

    @Test
    void invalidInputsAndSingleClassTrainingAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LinearSvm.train(List.of(), 10, 100));
        assertThrows(IllegalArgumentException.class,
                () -> LinearSvm.train(List.of(new LinearSvm.Sample(0, 0, 1)), 10, 100));
        assertThrows(IllegalArgumentException.class, () -> new LinearSvm.Sample(Double.NaN, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new LinearSvm.Sample(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> LinearSvm.train(
                List.of(new LinearSvm.Sample(-1, 0, -1), new LinearSvm.Sample(1, 0, 1)), 0, 100));
    }
}
