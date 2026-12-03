package net.talaatharb.ai.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.scene.canvas.Canvas;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.ScatterChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import net.talaatharb.ai.algorithms.LinearSvm;

final class SvmPane extends VBox {
    private static final double SIZE = 320;
    private final Canvas map = new Canvas(SIZE, SIZE);
    private record Trained(List<LinearSvm.Sample> samples, LinearSvm.Result result, double testAccuracy) {}

    SvmPane(Ui ui) {
        Spinner<Integer> count = Ui.integer(50, 1000, 200);
        Spinner<Integer> epochs = Ui.integer(100, 3000, 1000);
        Spinner<Double> c = Ui.decimal(0.1, 100, 10, 1);
        Spinner<Integer> seed = Ui.integer(0, 100000, 42);
        Label status = Ui.status();
        NumberAxis x = new NumberAxis(-1, 1, 0.5);
        x.setLabel("Feature x");
        NumberAxis y = new NumberAxis(-1, 1, 0.5);
        y.setLabel("Feature y");
        ScatterChart<Number, Number> scatter = new ScatterChart<>(x, y);
        scatter.setTitle("Training samples (7% label noise)");
        scatter.setAnimated(false);
        scatter.setPrefHeight(370);
        HBox.setHgrow(scatter, Priority.ALWAYS);
        NumberAxis iteration = new NumberAxis();
        iteration.setLabel("Epoch");
        NumberAxis objective = new NumberAxis();
        objective.setLabel("Primal objective");
        LineChart<Number, Number> loss = new LineChart<>(iteration, objective);
        loss.setId("svm-objective");
        loss.setTitle("Soft-margin optimization");
        loss.setAnimated(false);
        loss.setCreateSymbols(false);
        loss.setLegendVisible(false);
        loss.setPrefHeight(260);
        Button train = new Button("Train SVM");
        train.setId("svm-run");
        train.setOnAction(event -> {
            int samples = count.getValue();
            int steps = epochs.getValue();
            double penalty = c.getValue();
            long randomSeed = seed.getValue();
            ui.compute(train, status, () -> {
                var data = LinearSvm.dataset(samples, randomSeed);
                var result = LinearSvm.train(data, penalty, steps);
                double accuracy = LinearSvm.accuracy(result.model(), LinearSvm.dataset(500, randomSeed + 1));
                return new Trained(data, result, accuracy);
            }, trained -> {
                scatter.getData().clear();
                for (int label : new int[] {-1, 1}) {
                    XYChart.Series<Number, Number> series = new XYChart.Series<>();
                    series.setName("Class " + label);
                    for (var sample : trained.samples) {
                        if (sample.label() == label) {
                            series.getData().add(new XYChart.Data<>(sample.x(), sample.y()));
                        }
                    }
                    scatter.getData().add(series);
                }
                XYChart.Series<Number, Number> series = new XYChart.Series<>();
                trained.result.progress().forEach(p -> series.getData().add(new XYChart.Data<>(p.epoch(), p.objective())));
                loss.getData().clear();
                loss.getData().add(series);
                var model = trained.result.model();
                draw(model, trained.samples);
                double norm = Math.hypot(model.wx(), model.wy());
                long violating = trained.samples.stream()
                        .filter(s -> s.label() * model.score(s.x(), s.y()) <= 1.1).count();
                status.setText(String.format(Locale.ROOT,
                        "Score = %.3f x + %.3f y + %.3f | Training accuracy: %.1f%% | Held-out accuracy: %.1f%%%n%s"
                                + " | Margin/violating samples: %d",
                        model.wx(), model.wy(), model.bias(),
                        100 * LinearSvm.accuracy(model, trained.samples), 100 * trained.testAccuracy,
                        norm == 0 ? "No finite margin: the feature normal is zero."
                                : String.format(Locale.ROOT, "Margin width: %.3f", 2 / norm), violating));
            });
        });
        getChildren().add(Ui.page("SVM: a soft-margin linear separator",
                "An original linear support-vector classifier minimizes 0.5 ||w||^2 + C * mean hinge loss "
                        + "using full-batch subgradient descent with a decreasing step size. Larger C gives "
                        + "margin violations more weight. This is approximate primal optimization, not a kernel SVM.",
                Ui.controls(Ui.labeled("Samples", count), Ui.labeled("Epochs", epochs),
                        Ui.labeled("C penalty", c), Ui.labeled("Seed", seed), train),
                status, new HBox(14, scatter,
                        Ui.labeled("Decision map: x right, y up\nRed: -1 / Blue: +1; rings: margin samples", map)),
                loss, new Label("Solid line: w.x + b = 0. Dashed lines: w.x + b = +/-1. "
                        + "Black rings indicate signed margin <= 1.1, including misclassified points. "
                        + "The 500-point held-out set is independent of training.")));
        status.setText("Train the SVM to inspect the separator, margin and objective curve.");
        draw(null, List.of());
    }

    private void draw(LinearSvm.Model model, List<LinearSvm.Sample> samples) {
        var g = map.getGraphicsContext2D();
        int resolution = 64;
        double cell = SIZE / resolution;
        for (int row = 0; row < resolution; row++) {
            for (int col = 0; col < resolution; col++) {
                double x = 2 * (col + 0.5) / resolution - 1;
                double y = 1 - 2 * (row + 0.5) / resolution;
                g.setFill(model == null ? Color.WHITESMOKE
                        : model.predict(x, y) == 1 ? Color.LIGHTBLUE : Color.MISTYROSE);
                g.fillRect(col * cell, row * cell, cell, cell);
            }
        }
        if (model != null) {
            line(model, 0, false);
            line(model, -1, true);
            line(model, 1, true);
            for (var sample : samples) {
                double px = (sample.x() + 1) * SIZE / 2;
                double py = (1 - sample.y()) * SIZE / 2;
                g.setFill(sample.label() == 1 ? Color.DARKBLUE : Color.DARKRED);
                g.fillOval(px - 2, py - 2, 4, 4);
                if (sample.label() * model.score(sample.x(), sample.y()) <= 1.1) {
                    g.setStroke(Color.BLACK);
                    g.setLineWidth(1);
                    g.strokeOval(px - 4, py - 4, 8, 8);
                }
            }
        }
        g.setStroke(Color.SLATEGRAY);
        g.strokeRect(0.5, 0.5, SIZE - 1, SIZE - 1);
    }

    private void line(LinearSvm.Model model, double level, boolean dashed) {
        List<double[]> intersections = new ArrayList<>();
        for (double edge : new double[] {-1, 1}) {
            if (Math.abs(model.wy()) > 1e-12) {
                double y = (level - model.bias() - model.wx() * edge) / model.wy();
                if (y >= -1 && y <= 1) {
                    intersections.add(new double[] {edge, y});
                }
            }
            if (Math.abs(model.wx()) > 1e-12) {
                double x = (level - model.bias() - model.wy() * edge) / model.wx();
                if (x >= -1 && x <= 1) {
                    intersections.add(new double[] {x, edge});
                }
            }
        }
        if (intersections.size() >= 2) {
            double[] a = intersections.getFirst();
            double[] b = intersections.getLast();
            var g = map.getGraphicsContext2D();
            g.setStroke(Color.BLACK);
            g.setLineWidth(dashed ? 1 : 2);
            g.setLineDashes(dashed ? new double[] {6, 4} : new double[0]);
            g.strokeLine((a[0] + 1) * SIZE / 2, (1 - a[1]) * SIZE / 2,
                    (b[0] + 1) * SIZE / 2, (1 - b[1]) * SIZE / 2);
            g.setLineDashes();
        }
    }
}
