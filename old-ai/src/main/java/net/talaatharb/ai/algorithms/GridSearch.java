package net.talaatharb.ai.algorithms;

import aima.core.agent.Action;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class GridSearch {
    public record Cell(int x, int y) {}

    public record Grid(int width, int height, Set<Cell> walls, Cell start, Cell goal) {
        public Grid {
            if (width < 2 || height < 2 || width > 50 || height > 50) {
                throw new IllegalArgumentException("Grid dimensions must be between 2 and 50.");
            }
            walls = Set.copyOf(walls);
            if (!inside(start, width, height) || !inside(goal, width, height)
                    || walls.contains(start) || walls.contains(goal)
                    || walls.stream().anyMatch(c -> !inside(c, width, height))) {
                throw new IllegalArgumentException("Start, goal and walls must be valid grid cells.");
            }
        }

        public List<Cell> neighbors(Cell cell) {
            return List.of(new Cell(cell.x + 1, cell.y), new Cell(cell.x, cell.y + 1),
                            new Cell(cell.x - 1, cell.y), new Cell(cell.x, cell.y - 1)).stream()
                    .filter(c -> inside(c, width, height) && !walls.contains(c)).toList();
        }
    }

    public enum Method { BREADTH_FIRST, A_STAR, AIMA_BREADTH_FIRST }

    public record Result(List<Cell> path, List<Cell> expanded) {
        public Result {
            path = List.copyOf(path);
            expanded = List.copyOf(expanded);
        }

        public boolean found() {
            return !path.isEmpty();
        }
    }

    private record Entry(Cell cell, int cost, int priority, long order) {}

    private record Move(Cell destination) implements Action {
        @Override
        public boolean isNoOp() {
            return false;
        }
    }

    private GridSearch() {}

    public static Grid example() {
        Set<Cell> walls = new HashSet<>();
        for (int y = 0; y < 9; y++) {
            if (y != 6) {
                walls.add(new Cell(5, y));
            }
        }
        for (int y = 3; y < 12; y++) {
            if (y != 9) {
                walls.add(new Cell(10, y));
            }
        }
        return new Grid(16, 12, walls, new Cell(1, 1), new Cell(14, 10));
    }

    public static Result solve(Grid grid, Method method) {
        if (method == Method.AIMA_BREADTH_FIRST) {
            return aima(grid);
        }
        var frontier = new PriorityQueue<Entry>(
                Comparator.comparingInt(Entry::priority).thenComparingLong(Entry::order));
        Map<Cell, Integer> cost = new HashMap<>();
        Map<Cell, Cell> parent = new HashMap<>();
        List<Cell> expanded = new ArrayList<>();
        long order = 0;
        cost.put(grid.start, 0);
        frontier.add(new Entry(grid.start, 0, 0, order++));
        while (!frontier.isEmpty()) {
            Entry current = frontier.remove();
            if (current.cost != cost.get(current.cell)) {
                continue;
            }
            expanded.add(current.cell);
            if (current.cell.equals(grid.goal)) {
                List<Cell> path = new ArrayList<>();
                for (Cell c = grid.goal; c != null; c = parent.get(c)) {
                    path.addFirst(c);
                }
                return new Result(path, expanded);
            }
            for (Cell next : grid.neighbors(current.cell)) {
                int nextCost = current.cost + 1;
                if (nextCost < cost.getOrDefault(next, Integer.MAX_VALUE)) {
                    cost.put(next, nextCost);
                    parent.put(next, current.cell);
                    int heuristic = method == Method.A_STAR
                            ? Math.abs(next.x - grid.goal.x) + Math.abs(next.y - grid.goal.y) : 0;
                    frontier.add(new Entry(next, nextCost, nextCost + heuristic, order++));
                }
            }
        }
        return new Result(List.of(), expanded);
    }

    private static Result aima(Grid grid) {
        Problem problem = new Problem(grid.start, state -> {
            Set<Action> actions = new LinkedHashSet<>();
            grid.neighbors((Cell) state).forEach(c -> actions.add(new Move(c)));
            return actions;
        }, (state, action) -> ((Move) action).destination, grid.goal::equals);
        var search = new BreadthFirstSearch(new GraphSearch());
        List<Cell> expanded = new ArrayList<>();
        search.getNodeExpander().addNodeListener(node -> expanded.add((Cell) node.getState()));
        List<Action> actions = search.findActions(problem);
        List<Cell> path = new ArrayList<>();
        Cell current = grid.start;
        path.add(current);
        for (Action action : actions) {
            if (!action.isNoOp()) {
                current = ((Move) action).destination;
                path.add(current);
            }
        }
        return new Result(current.equals(grid.goal) ? path : List.of(), expanded);
    }

    private static boolean inside(Cell cell, int width, int height) {
        return cell != null && cell.x >= 0 && cell.x < width && cell.y >= 0 && cell.y < height;
    }
}
