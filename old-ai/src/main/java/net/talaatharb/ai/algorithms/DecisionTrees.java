package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class DecisionTrees {
    public record Sample(double x, double y, int label) {
        public Sample {
            if (!Double.isFinite(x) || !Double.isFinite(y) || label < 0 || label > 1) {
                throw new IllegalArgumentException("Samples require finite coordinates and binary labels.");
            }
        }

        public double feature(int index) {
            return index == 0 ? x : y;
        }
    }

    public record Node(int feature, double threshold, int prediction, int samples, double impurity,
                       Node left, Node right) {
        public boolean leaf() {
            return left == null;
        }

        public int predict(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("Prediction coordinates must be finite.");
            }
            if (leaf()) {
                return prediction;
            }
            return ((feature == 0 ? x : y) <= threshold ? left : right).predict(x, y);
        }

        public int size() {
            return leaf() ? 1 : 1 + left.size() + right.size();
        }
    }

    public record Forest(List<Node> trees) {
        public Forest {
            trees = List.copyOf(trees);
            if (trees.isEmpty()) {
                throw new IllegalArgumentException("A forest must contain at least one tree.");
            }
        }

        public double probability(double x, double y) {
            return trees.stream().mapToInt(t -> t.predict(x, y)).average().orElseThrow();
        }

        public int predict(double x, double y) {
            return probability(x, y) >= 0.5 ? 1 : 0;
        }
    }

    private DecisionTrees() {}

    public static List<Sample> dataset(int count, long seed) {
        if (count < 2 || count > 2000) {
            throw new IllegalArgumentException("Use 2-2000 samples.");
        }
        Random random = new Random(seed);
        List<Sample> samples = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double x = random.nextDouble();
            double y = random.nextDouble();
            int label = ((x > 0.5) != (y > 0.5)) ? 1 : 0;
            if (random.nextDouble() < 0.04) {
                label = 1 - label;
            }
            samples.add(new Sample(x, y, label));
        }
        return List.copyOf(samples);
    }

    public static Node train(List<Sample> samples, int maxDepth) {
        validate(samples, maxDepth);
        return build(samples, maxDepth, null);
    }

    public static Forest forest(List<Sample> samples, int maxDepth, int trees, long seed) {
        validate(samples, maxDepth);
        if (trees < 1 || trees > 100) {
            throw new IllegalArgumentException("Use 1-100 trees.");
        }
        Random random = new Random(seed);
        List<Node> result = new ArrayList<>();
        for (int i = 0; i < trees; i++) {
            List<Sample> bootstrap = new ArrayList<>();
            for (int j = 0; j < samples.size(); j++) {
                bootstrap.add(samples.get(random.nextInt(samples.size())));
            }
            result.add(build(bootstrap, maxDepth, random));
        }
        return new Forest(result);
    }

    private static Node build(List<Sample> samples, int depth, Random random) {
        int positives = samples.stream().mapToInt(Sample::label).sum();
        int prediction = positives * 2 >= samples.size() ? 1 : 0;
        double impurity = gini(positives, samples.size());
        if (depth == 0 || impurity == 0 || samples.size() < 2) {
            return new Node(-1, 0, prediction, samples.size(), impurity, null, null);
        }
        double bestScore = Double.POSITIVE_INFINITY;
        int bestFeature = -1;
        double bestThreshold = 0;
        int[] features = random == null ? new int[] {0, 1} : new int[] {random.nextInt(2)};
        for (int feature : features) {
            List<Sample> sorted = samples.stream()
                    .sorted(Comparator.comparingDouble(s -> s.feature(feature))).toList();
            int leftPositive = 0;
            for (int i = 1; i < sorted.size(); i++) {
                leftPositive += sorted.get(i - 1).label;
                double low = sorted.get(i - 1).feature(feature);
                double high = sorted.get(i).feature(feature);
                if (low == high) {
                    continue;
                }
                double score = (i * gini(leftPositive, i)
                        + (sorted.size() - i) * gini(positives - leftPositive, sorted.size() - i))
                        / sorted.size();
                if (score < bestScore) {
                    bestScore = score;
                    bestFeature = feature;
                    double midpoint = low / 2 + high / 2;
                    bestThreshold = midpoint < high ? midpoint : low;
                }
            }
        }
        if (bestFeature == -1) {
            return new Node(-1, 0, prediction, samples.size(), impurity, null, null);
        }
        List<Sample> left = new ArrayList<>();
        List<Sample> right = new ArrayList<>();
        for (Sample sample : samples) {
            (sample.feature(bestFeature) <= bestThreshold ? left : right).add(sample);
        }
        return new Node(bestFeature, bestThreshold, prediction, samples.size(), impurity,
                build(left, depth - 1, random), build(right, depth - 1, random));
    }

    public static double accuracy(Node tree, List<Sample> samples) {
        return samples.stream().filter(s -> tree.predict(s.x, s.y) == s.label).count()
                / (double) samples.size();
    }

    public static double accuracy(Forest forest, List<Sample> samples) {
        return samples.stream().filter(s -> forest.predict(s.x, s.y) == s.label).count()
                / (double) samples.size();
    }

    private static double gini(int positive, int count) {
        if (count == 0) {
            return 0;
        }
        double p = positive / (double) count;
        return 2 * p * (1 - p);
    }

    private static void validate(List<Sample> samples, int maxDepth) {
        if (samples.isEmpty() || samples.size() > 2000 || maxDepth < 1 || maxDepth > 10) {
            throw new IllegalArgumentException("Use 1-2000 samples and a depth between 1 and 10.");
        }
    }
}
