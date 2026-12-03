package net.talaatharb.ai.ui;

import java.util.List;
import java.util.Locale;
import java.util.function.DoubleBinaryOperator;
import javafx.scene.canvas.Canvas;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.ScatterChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import net.talaatharb.ai.algorithms.DecisionTrees;
import net.talaatharb.ai.algorithms.DecisionTrees.Sample;

final class LearningPane extends VBox {
    private record Trained(List<Sample> data, DecisionTrees.Node tree, DecisionTrees.Forest forest,
                           double trainAccuracy, double testAccuracy) {}

    private static final double MAP_SIZE = 320;
    private final Canvas map = new Canvas(MAP_SIZE, MAP_SIZE);
    private final TreeDiagram diagram = new TreeDiagram();
    private Trained trained;

    LearningPane(Ui ui, boolean forestMode) {
        Spinner<Integer> depth = Ui.integer(1, 6, 4);
        Spinner<Integer> count = Ui.integer(50, 1000, 250);
        Spinner<Integer> seed = Ui.integer(0, 100000, 42);
        Spinner<Integer> trees = Ui.integer(1, 100, 25);
        Spinner<Integer> inspect = Ui.integer(1, trees.getValue(), 1);
        Label status = Ui.status();
        NumberAxis x = new NumberAxis(0, 1, 0.2);
        x.setLabel("Feature x");
        NumberAxis y = new NumberAxis(0, 1, 0.2);
        y.setLabel("Feature y");
        ScatterChart<Number, Number> scatter = new ScatterChart<>(x, y);
        scatter.setTitle("Training samples (noisy XOR)");
        scatter.setAnimated(false);
        scatter.setPrefHeight(370);
        HBox.setHgrow(scatter, Priority.ALWAYS);
        ScrollPane treeScroll = new ScrollPane(diagram);
        treeScroll.setPrefHeight(370);
        treeScroll.setFitToWidth(false);
        inspect.valueProperty().addListener((observable, old, value) -> {
            if (trained != null && trained.forest != null) {
                diagram.show(trained.forest.trees().get(value - 1));
                treeScroll.setHvalue(0.5);
            }
        });
        Button train = new Button(forestMode ? "Train forest" : "Train tree");
        train.setId(forestMode ? "forest-run" : "tree-run");
        train.setOnAction(event -> {
            int maxDepth = depth.getValue();
            int samples = count.getValue();
            int treeCount = trees.getValue();
            long randomSeed = seed.getValue();
            ui.compute(train, status, () -> {
                List<Sample> data = DecisionTrees.dataset(samples, randomSeed);
                List<Sample> test = DecisionTrees.dataset(500, randomSeed + 1);
                if (forestMode) {
                    var forest = DecisionTrees.forest(data, maxDepth, treeCount, randomSeed + 2);
                    return new Trained(data, forest.trees().getFirst(), forest,
                            DecisionTrees.accuracy(forest, data), DecisionTrees.accuracy(forest, test));
                }
                var tree = DecisionTrees.train(data, maxDepth);
                return new Trained(data, tree, null,
                        DecisionTrees.accuracy(tree, data), DecisionTrees.accuracy(tree, test));
            }, result -> {
                trained = result;
                if (forestMode) {
                    inspect.setValueFactory(
                            new javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory(1, treeCount, 1));
                }
                scatter.getData().clear();
                for (int label = 0; label < 2; label++) {
                    XYChart.Series<Number, Number> series = new XYChart.Series<>();
                    series.setName("Class " + label);
                    for (Sample sample : result.data) {
                        if (sample.label() == label) {
                            series.getData().add(new XYChart.Data<>(sample.x(), sample.y()));
                        }
                    }
                    scatter.getData().add(series);
                }
                drawMap(result.forest == null ? result.tree::predict : result.forest::probability);
                diagram.show(result.tree);
                treeScroll.setHvalue(0.5);
                status.setText(String.format(Locale.ROOT,
                        "Training accuracy: %.1f%% | Held-out accuracy (500 independent samples): %.1f%% | %s",
                        result.trainAccuracy * 100, result.testAccuracy * 100,
                        forestMode ? treeCount + " bootstrapped trees; one random feature per split"
                                : result.tree.size() + " nodes; both features considered per split"));
            });
        });
        HBox controls = Ui.controls(Ui.labeled("Max depth", depth), Ui.labeled("Samples", count),
                Ui.labeled("Seed", seed));
        if (forestMode) {
            controls.getChildren().add(Ui.labeled("Trees", trees));
        }
        controls.getChildren().add(train);
        VBox body = Ui.page(forestMode ? "Random forests: learning by committee" : "Decision trees: partitioning feature space",
                forestMode
                        ? "An original random forest: bootstrap sampling, randomized feature selection, CART splits "
                                + "and majority voting. Inspect individual trees and the ensemble probability surface."
                        : "An original binary CART classifier uses weighted Gini impurity to choose numeric splits. "
                                + "Inspect the learned hierarchy and the piecewise-constant decision boundary.",
                controls, status, new HBox(14, scatter,
                        Ui.labeled("Decision map: x right, y up\nRed: class 0  /  Blue: class 1", map)));
        if (forestMode) {
            body.getChildren().add(Ui.labeled("Inspect tree number", inspect));
        }
        body.getChildren().addAll(treeScroll,
                new Label("Data: class 1 when (x > 0.5) XOR (y > 0.5), with 4% flipped labels. "
                        + "The held-out set is never used during training. "
                        + (forestMode ? "Map color blends according to the fraction of class-1 votes."
                                : "Leaves display their majority class; child edges correspond to yes / no.")));
        getChildren().add(body);
        status.setText("Train to display the decision map and tree diagram.");
        drawMap((a, b) -> 0.5);
    }

    private void drawMap(DoubleBinaryOperator prediction) {
        var g = map.getGraphicsContext2D();
        int resolution = 64;
        double size = MAP_SIZE / resolution;
        for (int row = 0; row < resolution; row++) {
            for (int col = 0; col < resolution; col++) {
                double probability = prediction.applyAsDouble((col + 0.5) / resolution,
                        1 - (row + 0.5) / resolution);
                g.setFill(Color.MISTYROSE.interpolate(Color.CORNFLOWERBLUE, probability));
                g.fillRect(col * size, row * size, size, size);
            }
        }
        g.setStroke(Color.SLATEGRAY);
        g.setLineWidth(1);
        g.strokeRect(0.5, 0.5, MAP_SIZE - 1, MAP_SIZE - 1);
        g.setFill(Color.BLACK);
        g.fillText("0", 5, MAP_SIZE - 5);
        g.fillText("1", MAP_SIZE - 12, MAP_SIZE - 5);
        g.fillText("1", 5, 15);
    }
}
