package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KMeansTest {
    @Test
    void lloydIterationsRecoverMeansWithNonincreasingSse() {
        var points = List.of(new KMeans.Point(0, 0), new KMeans.Point(0, 2),
                new KMeans.Point(10, 0), new KMeans.Point(10, 2));
        var result = KMeans.cluster(points, 2, 30, 42);
        assertTrue(result.converged());
        var last = result.snapshots().getLast();
        assertEquals(Set.of(new KMeans.Point(0, 1), new KMeans.Point(10, 1)), Set.copyOf(last.centers()));
        assertEquals(4, last.sse(), 1e-12);
        for (int step = 1; step < result.snapshots().size(); step++) {
            assertTrue(result.snapshots().get(step).sse() <= result.snapshots().get(step - 1).sse() + 1e-12);
        }
        for (int i = 0; i < points.size(); i++) {
            double distance = points.get(i).distanceSquared(last.centers().get(last.assignments().get(i)));
            assertEquals(last.centers().stream().mapToDouble(points.get(i)::distanceSquared).min().orElseThrow(),
                    distance, 1e-12);
        }
    }

    @Test
    void singleClusterAndDuplicatePointsAreHandledWithoutEmptyMeans() {
        var points = List.of(new KMeans.Point(0, 0), new KMeans.Point(2, 2), new KMeans.Point(2, 2));
        var one = KMeans.cluster(points, 1, 10, 42).snapshots().getLast();
        assertEquals(new KMeans.Point(4.0 / 3, 4.0 / 3), one.centers().getFirst());
        var two = KMeans.cluster(points, 2, 10, 42);
        assertTrue(two.converged());
        assertEquals(0, two.snapshots().getLast().sse());
    }

    @Test
    void initializationAndIterationTraceAreReproducible() {
        var points = KMeans.dataset(300, 42);
        var result = KMeans.cluster(points, 3, 50, 43);
        assertEquals(result, KMeans.cluster(points, 3, 50, 43));
        assertTrue(result.converged());
        assertEquals(2, KMeans.cluster(points, 3, 1, 43).snapshots().size());
    }

    @Test
    void invalidInputsCannotCreateMoreCentersThanDistinctPoints() {
        var points = List.of(new KMeans.Point(0, 0), new KMeans.Point(0, 0));
        assertThrows(IllegalArgumentException.class, () -> KMeans.cluster(points, 2, 10, 42));
        assertThrows(IllegalArgumentException.class, () -> KMeans.cluster(List.of(), 1, 10, 42));
        assertThrows(IllegalArgumentException.class, () -> new KMeans.Point(Double.NaN, 0));
    }
}
