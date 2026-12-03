package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DecisionTreesTest {
    @Test
    void cartLearnsXorIncludingAnInitiallyZeroGainSplit() {
        var data = List.of(new DecisionTrees.Sample(0, 0, 0), new DecisionTrees.Sample(0, 1, 1),
                new DecisionTrees.Sample(1, 0, 1), new DecisionTrees.Sample(1, 1, 0));
        var tree = DecisionTrees.train(data, 2);
        assertEquals(1, DecisionTrees.accuracy(tree, data));
        assertEquals(0.5, tree.impurity());
        assertEquals(0, tree.predict(0.1, 0.1));
        assertEquals(1, tree.predict(0.1, 0.9));
    }

    @Test
    void pureAndUnsplittableSamplesProduceLeaves() {
        var pure = DecisionTrees.train(List.of(new DecisionTrees.Sample(0, 0, 1)), 4);
        assertTrue(pure.leaf());
        assertEquals(1, pure.predict(0.5, 0.5));
        var repeated = DecisionTrees.train(List.of(new DecisionTrees.Sample(0.5, 0.5, 0),
                new DecisionTrees.Sample(0.5, 0.5, 1), new DecisionTrees.Sample(0.5, 0.5, 0),
                new DecisionTrees.Sample(0.5, 0.5, 0)), 4);
        assertTrue(repeated.leaf());
        assertEquals(0, repeated.predict(0.5, 0.5));
    }

    @Test
    void adjacentFloatingPointFeaturesStillProduceNonemptyPartitions() {
        double low = Math.nextDown(1.0);
        var data = List.of(new DecisionTrees.Sample(low, 0, 0), new DecisionTrees.Sample(1, 0, 1));
        var tree = DecisionTrees.train(data, 2);
        assertEquals(1, DecisionTrees.accuracy(tree, data));
        assertEquals(1, tree.left().samples());
        assertEquals(1, tree.right().samples());
    }

    @Test
    void forestsAreReproducibleAndGeneralizeToHeldOutSamples() {
        var data = DecisionTrees.dataset(250, 42);
        var forest = DecisionTrees.forest(data, 4, 25, 44);
        var again = DecisionTrees.forest(data, 4, 25, 44);
        assertEquals(forest, again);
        assertTrue(DecisionTrees.accuracy(forest, DecisionTrees.dataset(500, 43)) > 0.8);
        assertTrue(forest.trees().stream().distinct().count() > 1);
        double vote = forest.probability(0.2, 0.8);
        assertEquals(forest.trees().stream().mapToInt(t -> t.predict(0.2, 0.8)).sum() / 25.0, vote);
    }

    @Test
    void invalidTrainingDataIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DecisionTrees.train(List.of(), 3));
        assertThrows(IllegalArgumentException.class, () -> new DecisionTrees.Sample(Double.NaN, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> DecisionTrees.forest(DecisionTrees.dataset(20, 42), 3, 0, 42));
    }
}
