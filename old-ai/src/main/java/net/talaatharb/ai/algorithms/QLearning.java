package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.talaatharb.ai.algorithms.GridSearch.Cell;

public final class QLearning {
    public static final int WIDTH = 6;
    public static final int HEIGHT = 5;
    public static final Cell START = new Cell(0, 4);
    public static final Cell GOAL = new Cell(5, 0);
    public static final Cell PIT = new Cell(4, 1);
    public static final List<Cell> WALLS = List.of(new Cell(2, 1), new Cell(2, 2), new Cell(2, 3));
    private static final int[][] MOVES = {{1, 0}, {0, -1}, {-1, 0}, {0, 1}};

    public record Result(double[][] q, List<Double> returns, List<Cell> greedyPath) {
        public double value(Cell cell) {
            return Arrays.stream(q[index(cell)]).max().orElseThrow();
        }

        public int action(Cell cell) {
            return best(q[index(cell)]);
        }
    }

    private QLearning() {}

    public static Result train(int episodes, double alpha, double gamma, double epsilon, long seed) {
        if (episodes < 1 || episodes > 10000 || !valid(alpha) || alpha == 0
                || !valid(gamma) || !valid(epsilon)) {
            throw new IllegalArgumentException(
                    "Use 1-10000 episodes, 0 < alpha <= 1, and gamma/epsilon between 0 and 1.");
        }
        Random random = new Random(seed);
        double[][] q = new double[WIDTH * HEIGHT][4];
        List<Double> returns = new ArrayList<>();
        for (int episode = 0; episode < episodes; episode++) {
            Cell state = START;
            double total = 0;
            for (int step = 0; step < 200; step++) {
                int action = random.nextDouble() < epsilon ? random.nextInt(4) : best(q[index(state)]);
                Cell next = move(state, action);
                boolean terminal = terminal(next);
                double reward = next.equals(GOAL) ? 10 : next.equals(PIT) ? -10 : -0.1;
                double target = reward + (terminal ? 0 : gamma * Arrays.stream(q[index(next)]).max().orElseThrow());
                q[index(state)][action] += alpha * (target - q[index(state)][action]);
                total += reward;
                state = next;
                if (terminal) {
                    break;
                }
            }
            returns.add(total);
        }
        List<Cell> path = new ArrayList<>();
        Cell state = START;
        while (!path.contains(state)) {
            path.add(state);
            if (terminal(state)) {
                break;
            }
            state = move(state, best(q[index(state)]));
        }
        return new Result(q, List.copyOf(returns), List.copyOf(path));
    }

    public static Cell move(Cell state, int action) {
        if (action < 0 || action >= MOVES.length) {
            throw new IllegalArgumentException("Action must be between 0 and 3.");
        }
        Cell next = new Cell(state.x() + MOVES[action][0], state.y() + MOVES[action][1]);
        return next.x() < 0 || next.x() >= WIDTH || next.y() < 0 || next.y() >= HEIGHT
                || WALLS.contains(next) ? state : next;
    }

    public static boolean terminal(Cell cell) {
        return cell.equals(GOAL) || cell.equals(PIT);
    }

    private static int index(Cell cell) {
        return cell.y() * WIDTH + cell.x();
    }

    private static int best(double[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return best;
    }

    private static boolean valid(double value) {
        return Double.isFinite(value) && value >= 0 && value <= 1;
    }
}
