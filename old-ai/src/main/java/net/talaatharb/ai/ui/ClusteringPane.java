package net.talaatharb.ai.ui;

import java.util.List;
import java.util.Locale;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.ScatterChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import net.talaatharb.ai.algorithms.KMeans;

final class ClusteringPane extends VBox {
    private List<KMeans.Point> points = List.of();
    private KMeans.Result result;
    private final Slider progress = new Slider(0, 1, 0);
    private final Label status = Ui.status();
    private final ScatterChart<Number, Number> scatter;

    private record Trained(List<KMeans.Point> points, KMeans.Result result) {}

    ClusteringPane(Ui ui) {
        Spinner<Integer> count = Ui.integer(50, 1000, 300);
        Spinner<Integer> k = Ui.integer(1, 8, 3);
        Spinner<Integer> iterations = Ui.integer(1, 100, 50);
        Spinner<Integer> seed = Ui.integer(0, 100000, 42);
        NumberAxis x = new NumberAxis(0, 1, 0.2);
        x.setLabel("Feature x");
        NumberAxis y = new NumberAxis(0, 1, 0.2);
        y.setLabel("Feature y");
        scatter = new ScatterChart<>(x, y);
        scatter.setId("clustering-chart");
        scatter.setTitle("Cluster assignments (black squares: centroids)");
        scatter.setAnimated(false);
        scatter.setPrefHeight(370);
        NumberAxis stepAxis = new NumberAxis();
        stepAxis.setLabel("Lloyd iteration");
        NumberAxis errorAxis = new NumberAxis();
        errorAxis.setLabel("Within-cluster sum of squared distances");
        LineChart<Number, Number> error = new LineChart<>(stepAxis, errorAxis);
        error.setId("clustering-error");
        error.setAnimated(false);
        error.setCreateSymbols(false);
        error.setLegendVisible(false);
        error.setTitle("K-means objective");
        error.setPrefHeight(240);
        progress.setId("clustering-progress");
        progress.setDisable(true);
        progress.setBlockIncrement(1);
        progress.setSnapToTicks(true);
        progress.setMajorTickUnit(1);
        progress.setMinorTickCount(0);
        progress.valueProperty().addListener((observable, old, value) -> show((int) Math.round(value.doubleValue())));
        Button step = Ui.button("Next iteration", "clustering-step", status,
                () -> progress.setValue(Math.min(progress.getMax(), progress.getValue() + 1)));
        step.setDisable(true);
        Button run = new Button("Cluster points");
        run.setId("clustering-run");
        run.setOnAction(event -> {
            int samples = count.getValue();
            int clusters = k.getValue();
            int limit = iterations.getValue();
            long randomSeed = seed.getValue();
            ui.compute(run, status, () -> {
                var data = KMeans.dataset(samples, randomSeed);
                return new Trained(data, KMeans.cluster(data, clusters, limit, randomSeed + 1));
            }, trained -> {
                points = trained.points;
                result = trained.result;
                XYChart.Series<Number, Number> series = new XYChart.Series<>();
                result.snapshots().forEach(s -> series.getData().add(new XYChart.Data<>(s.iteration(), s.sse())));
                error.getData().clear();
                error.getData().add(series);
                progress.setMax(result.snapshots().size() - 1);
                progress.setValue(0);
                progress.setDisable(false);
                step.setDisable(false);
                show(0);
            });
        });
        getChildren().add(Ui.page("Clustering: k-means and centroid motion",
                "An original k-means++ initializer and Lloyd iteration on unlabeled synthetic point clouds. "
                        + "Choose k and inspect how assignments and centroids change. Colors indicate clusters, "
                        + "not ground-truth classes.",
                Ui.controls(Ui.labeled("Points", count), Ui.labeled("Clusters (k)", k),
                        Ui.labeled("Max iterations", iterations), Ui.labeled("Seed", seed), run, step),
                status, scatter, Ui.labeled("Inspect iteration (0 = initialization)", progress), error,
                new Label("Each iteration assigns points to the nearest centroid and recomputes means. "
                        + "Empty clusters retain their previous centroid. Convergence means assignments stopped changing; "
                        + "the solution depends on initialization and need not be globally optimal.")));
        status.setText("Cluster the points, then use the slider or Next iteration to inspect the trace.");
    }

    private void show(int index) {
        if (result == null) {
            return;
        }
        var snapshot = result.snapshots().get(index);
        scatter.getData().clear();
        for (int cluster = 0; cluster < snapshot.centers().size(); cluster++) {
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            series.setName("Cluster " + (cluster + 1));
            for (int i = 0; i < points.size(); i++) {
                if (snapshot.assignments().get(i) == cluster) {
                    series.getData().add(new XYChart.Data<>(points.get(i).x(), points.get(i).y()));
                }
            }
            scatter.getData().add(series);
        }
        XYChart.Series<Number, Number> centers = new XYChart.Series<>();
        centers.setName("Centroids (black squares)");
        for (int i = 0; i < snapshot.centers().size(); i++) {
            var center = snapshot.centers().get(i);
            XYChart.Data<Number, Number> marker = new XYChart.Data<>(center.x(), center.y());
            Rectangle square = new Rectangle(10, 10, Color.BLACK);
            Tooltip.install(square, new Tooltip("Centroid " + (i + 1)));
            marker.setNode(square);
            centers.getData().add(marker);
        }
        scatter.getData().add(centers);
        status.setText(String.format(Locale.ROOT, "Inspecting iteration %d of %d | SSE: %.6f | Run: %s",
                index, result.snapshots().size() - 1, snapshot.sse(),
                result.converged() ? "converged" : "iteration limit reached"));
    }
}
