package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LinearSvm {
    public record Sample(double x, double y, int label) {
        public Sample {
            if (!Double.isFinite(x) || !Double.isFinite(y) || Math.abs(x) > 10 || Math.abs(y) > 10
                    || (label != -1 && label != 1)) {
                throw new IllegalArgumentException("Use finite features in [-10, 10] and labels -1 or +1.");
            }
        }
    }

    public record Model(double wx, double wy, double bias) {
        public double score(double x, double y) {
            return wx * x + wy * y + bias;
        }

        public int predict(double x, double y) {
            return score(x, y) >= 0 ? 1 : -1;
        }
    }

    public record Progress(int epoch, double objective) {}
    public record Result(Model model, List<Progress> progress) {}

    private LinearSvm() {}

    public static List<Sample> dataset(int count, long seed) {
        if (count < 2 || count > 2000) {
            throw new IllegalArgumentException("Use 2-2000 samples.");
        }
        Random random = new Random(seed);
        List<Sample> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double x = random.nextDouble() * 2 - 1;
            double y = random.nextDouble() * 2 - 1;
            int label = x + 0.6 * y > 0 ? 1 : -1;
            if (random.nextDouble() < 0.07) {
                label = -label;
            }
            result.add(new Sample(x, y, label));
        }
        return List.copyOf(result);
    }

    public static Result train(List<Sample> samples, double c, int epochs) {
        if (samples.isEmpty() || samples.size() > 2000 || !Double.isFinite(c) || c <= 0 || c > 100
                || epochs < 1 || epochs > 10000) {
            throw new IllegalArgumentException("Use 1-2000 samples, 0 < C <= 100, and 1-10000 epochs.");
        }
        if (samples.stream().map(Sample::label).distinct().count() != 2) {
            throw new IllegalArgumentException("SVM training needs examples of both classes.");
        }
        double wx = 0;
        double wy = 0;
        double bias = 0;
        List<Progress> progress = new ArrayList<>();
        progress.add(new Progress(0, objective(new Model(wx, wy, bias), samples, c)));
        for (int epoch = 1; epoch <= epochs; epoch++) {
            double gx = wx;
            double gy = wy;
            double gb = 0;
            for (Sample sample : samples) {
                if (sample.label * (wx * sample.x + wy * sample.y + bias) < 1) {
                    double factor = c * sample.label / samples.size();
                    gx -= factor * sample.x;
                    gy -= factor * sample.y;
                    gb -= factor;
                }
            }
            double rate = 0.05 / Math.sqrt(1 + epoch / 20.0);
            wx -= rate * gx;
            wy -= rate * gy;
            bias -= rate * gb;
            if (epoch % 10 == 0 || epoch == epochs) {
                progress.add(new Progress(epoch, objective(new Model(wx, wy, bias), samples, c)));
            }
        }
        return new Result(new Model(wx, wy, bias), List.copyOf(progress));
    }

    public static double objective(Model model, List<Sample> samples, double c) {
        double hinge = samples.stream()
                .mapToDouble(s -> Math.max(0, 1 - s.label * model.score(s.x, s.y))).average().orElseThrow();
        return 0.5 * (model.wx * model.wx + model.wy * model.wy) + c * hinge;
    }

    public static double accuracy(Model model, List<Sample> samples) {
        return samples.stream().filter(s -> model.predict(s.x, s.y) == s.label).count()
                / (double) samples.size();
    }
}
