package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import net.talaatharb.ai.algorithms.GridSearch.Cell;
import net.talaatharb.ai.algorithms.GridSearch.Grid;
import net.talaatharb.ai.algorithms.GridSearch.Method;
import org.junit.jupiter.api.Test;

class GridSearchTest {
    @Test
    void allImplementationsFindTheSameShortestCostAndLegalRoute() {
        Grid grid = GridSearch.example();
        int cost = GridSearch.solve(grid, Method.BREADTH_FIRST).path().size() - 1;
        for (Method method : Method.values()) {
            var result = GridSearch.solve(grid, method);
            assertTrue(result.found(), method.toString());
            assertEquals(cost, result.path().size() - 1);
            assertEquals(grid.start(), result.path().getFirst());
            assertEquals(grid.goal(), result.path().getLast());
            for (int i = 1; i < result.path().size(); i++) {
                assertTrue(grid.neighbors(result.path().get(i - 1)).contains(result.path().get(i)));
            }
        }
        assertTrue(GridSearch.solve(grid, Method.A_STAR).expanded().size()
                <= GridSearch.solve(grid, Method.BREADTH_FIRST).expanded().size());
    }

    @Test
    void unreachableGoalsAndAlreadyReachedGoalsAreHandledByEveryImplementation() {
        Grid blocked = new Grid(3, 3, Set.of(new Cell(1, 0), new Cell(0, 1)),
                new Cell(0, 0), new Cell(2, 2));
        Grid solved = new Grid(3, 3, Set.of(), new Cell(0, 0), new Cell(0, 0));
        for (Method method : Method.values()) {
            assertFalse(GridSearch.solve(blocked, method).found());
            assertEquals(java.util.List.of(solved.start()), GridSearch.solve(solved, method).path());
        }
    }

    @Test
    void invalidGridCannotHideStartBehindAWall() {
        assertThrows(IllegalArgumentException.class, () -> new Grid(
                3, 3, Set.of(new Cell(0, 0)), new Cell(0, 0), new Cell(2, 2)));
    }
}
