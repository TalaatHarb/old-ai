package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CollaborativeFilteringTest {
    @Test
    void sharedRatingCosineWeightsOnlyNeighborsWhoRatedTheCandidate() {
        double[][] ratings = {{5, 3, 0, 0}, {5, 3, 4, 0}, {3, 5, 2, 5}, {0, 0, 4, 5}};
        var result = CollaborativeFiltering.recommend(ratings, 0, 2);
        double similarity = 30.0 / 34;
        assertEquals(List.of(1, 2), result.neighbors().stream().map(CollaborativeFiltering.Neighbor::user).toList());
        assertEquals(1, result.neighbors().getFirst().similarity(), 1e-12);
        assertEquals(similarity, result.neighbors().getLast().similarity(), 1e-12);
        assertEquals(List.of(3, 2), result.recommendations().stream()
                .map(CollaborativeFiltering.Recommendation::item).toList());
        assertEquals(5, result.recommendations().getFirst().score(), 1e-12);
        assertEquals((4 + similarity * 2) / (1 + similarity),
                result.recommendations().getLast().score(), 1e-12);
        assertEquals(2, result.recommendations().getLast().contributors());
        var single = CollaborativeFiltering.recommend(ratings, 0, 1);
        assertEquals(1, single.recommendations().size());
        assertEquals(4, single.recommendations().getFirst().score());
    }

    @Test
    void coldStartAndInsufficientOverlapProduceNoPredictions() {
        for (double[] target : new double[][] {{0, 0, 0}, {5, 0, 0}}) {
            var result = CollaborativeFiltering.recommend(new double[][] {target, {5, 4, 3}}, 0, 1);
            assertTrue(result.neighbors().isEmpty());
            assertTrue(result.recommendations().isEmpty());
        }
        assertTrue(CollaborativeFiltering.recommend(
                new double[][] {{5, 4, 3}, {5, 4, 3}}, 0, 1).recommendations().isEmpty());
    }

    @Test
    void malformedMatricesAndRatingsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> CollaborativeFiltering.recommend(new double[][] {{5, 4}, {5}}, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> CollaborativeFiltering.recommend(new double[][] {{Double.NaN}, {5}}, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> CollaborativeFiltering.recommend(new double[][] {{5}, {5}}, 2, 1));
    }
}
