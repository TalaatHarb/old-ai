package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class KMeans {
    public record Point(double x, double y) {
        public Point {
            if (!Double.isFinite(x) || !Double.isFinite(y) || Math.abs(x) > 1000 || Math.abs(y) > 1000) {
                throw new IllegalArgumentException("Use finite coordinates in [-1000, 1000].");
            }
        }

        public double distanceSquared(Point other) {
            double dx = x - other.x;
            double dy = y - other.y;
            return dx * dx + dy * dy;
        }
    }

    public record Snapshot(int iteration, List<Point> centers, List<Integer> assignments, double sse) {}
    public record Result(List<Snapshot> snapshots, boolean converged) {}

    private KMeans() {}

    public static List<Point> dataset(int count, long seed) {
        if (count < 3 || count > 2000) {
            throw new IllegalArgumentException("Use 3-2000 points.");
        }
        Random random = new Random(seed);
        List<Point> centers = List.of(new Point(0.22, 0.25), new Point(0.78, 0.25), new Point(0.5, 0.78));
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Point center = centers.get(i % centers.size());
            points.add(new Point(center.x + (random.nextDouble() - 0.5) * 0.28,
                    center.y + (random.nextDouble() - 0.5) * 0.28));
        }
        return List.copyOf(points);
    }

    public static Result cluster(List<Point> points, int k, int maxIterations, long seed) {
        if (points.isEmpty() || points.size() > 2000 || k < 1 || k > 20
                || k > points.stream().distinct().count() || maxIterations < 1 || maxIterations > 300) {
            throw new IllegalArgumentException(
                    "Use 1-2000 points, 1-20 clusters (at most the number of distinct points), and 1-300 iterations.");
        }
        List<Point> centers = initialize(points, k, new Random(seed));
        Snapshot current = snapshot(points, centers, 0);
        List<Snapshot> trace = new ArrayList<>();
        trace.add(current);
        boolean converged = false;
        for (int iteration = 1; iteration <= maxIterations; iteration++) {
            double[] sumX = new double[k];
            double[] sumY = new double[k];
            int[] counts = new int[k];
            for (int i = 0; i < points.size(); i++) {
                int cluster = current.assignments.get(i);
                sumX[cluster] += points.get(i).x;
                sumY[cluster] += points.get(i).y;
                counts[cluster]++;
            }
            List<Point> updated = new ArrayList<>();
            for (int cluster = 0; cluster < k; cluster++) {
                updated.add(counts[cluster] == 0 ? centers.get(cluster)
                        : new Point(sumX[cluster] / counts[cluster], sumY[cluster] / counts[cluster]));
            }
            Snapshot next = snapshot(points, updated, iteration);
            trace.add(next);
            converged = next.assignments.equals(current.assignments);
            current = next;
            centers = updated;
            if (converged) {
                break;
            }
        }
        return new Result(List.copyOf(trace), converged);
    }

    private static List<Point> initialize(List<Point> points, int k, Random random) {
        List<Point> centers = new ArrayList<>();
        centers.add(points.get(random.nextInt(points.size())));
        while (centers.size() < k) {
            double[] distances = new double[points.size()];
            double total = 0;
            for (int i = 0; i < points.size(); i++) {
                Point point = points.get(i);
                distances[i] = centers.stream().mapToDouble(point::distanceSquared).min().orElseThrow();
                total += distances[i];
            }
            if (total == 0) {
                throw new IllegalArgumentException("Point separation is too small for squared-distance arithmetic.");
            }
            double choice = random.nextDouble() * total;
            int selected = 0;
            for (int i = 0; i < points.size(); i++) {
                if (distances[i] > 0) {
                    selected = i;
                    choice -= distances[i];
                    if (choice < 0) {
                        break;
                    }
                }
            }
            centers.add(points.get(selected));
        }
        return centers;
    }

    private static Snapshot snapshot(List<Point> points, List<Point> centers, int iteration) {
        List<Integer> assignments = new ArrayList<>();
        double sse = 0;
        for (Point point : points) {
            int best = 0;
            double distance = point.distanceSquared(centers.getFirst());
            for (int i = 1; i < centers.size(); i++) {
                double candidate = point.distanceSquared(centers.get(i));
                if (candidate < distance) {
                    best = i;
                    distance = candidate;
                }
            }
            assignments.add(best);
            sse += distance;
        }
        return new Snapshot(iteration, List.copyOf(centers), List.copyOf(assignments), sse);
    }
}
