package net.talaatharb.ai.ui;

import java.util.Locale;
import javafx.scene.canvas.Canvas;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import net.talaatharb.ai.algorithms.GridSearch.Cell;
import net.talaatharb.ai.algorithms.QLearning;

final class ReinforcementPane extends VBox {
    private static final double SIZE = 70;
    private final Canvas canvas = new Canvas(QLearning.WIDTH * SIZE, QLearning.HEIGHT * SIZE);

    ReinforcementPane(Ui ui) {
        Spinner<Integer> episodes = Ui.integer(100, 10000, 2000);
        Spinner<Double> alpha = new Spinner<>(0.01, 1.0, 0.2, 0.05);
        Spinner<Double> gamma = new Spinner<>(0.0, 1.0, 0.95, 0.05);
        Spinner<Double> epsilon = new Spinner<>(0.0, 1.0, 0.15, 0.05);
        Spinner<Integer> seed = Ui.integer(0, 100000, 42);
        Label status = Ui.status();
        NumberAxis x = new NumberAxis();
        x.setLabel("Episode (20-episode blocks)");
        NumberAxis y = new NumberAxis();
        y.setLabel("Mean undiscounted return");
        LineChart<Number, Number> chart = new LineChart<>(x, y);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setTitle("Learning curve");
        chart.setPrefHeight(270);
        Button train = new Button("Train agent");
        train.setId("rl-run");
        train.setOnAction(event -> {
            int count = episodes.getValue();
            double learningRate = alpha.getValue();
            double discount = gamma.getValue();
            double exploration = epsilon.getValue();
            long randomSeed = seed.getValue();
            ui.compute(train, status,
                    () -> QLearning.train(count, learningRate, discount, exploration, randomSeed), result -> {
                        draw(result);
                        XYChart.Series<Number, Number> series = new XYChart.Series<>();
                        for (int i = 0; i < result.returns().size(); i += 20) {
                            int end = Math.min(i + 20, result.returns().size());
                            double mean = result.returns().subList(i, end).stream()
                                    .mapToDouble(Double::doubleValue).average().orElseThrow();
                            series.getData().add(new XYChart.Data<>(end, mean));
                        }
                        chart.getData().clear();
                        chart.getData().add(series);
                        Cell last = result.greedyPath().getLast();
                        status.setText("Trained " + count + " episodes with seed " + randomSeed
                                + ". Greedy policy: " + (last.equals(QLearning.GOAL) ? "reaches goal"
                                        : last.equals(QLearning.PIT) ? "reaches pit" : "loops")
                                + " in " + (result.greedyPath().size() - 1) + " moves."
                                + " Arrows show argmax Q; numbers show max Q.");
                    });
        });
        getChildren().add(Ui.page("Reinforcement learning: tabular Q-learning",
                "An original agent learns in a deterministic grid world. Green goal: +10; red pit: -10; "
                        + "each other step: -0.1. Walls and boundaries keep the agent in place. "
                        + "Episodes end at a terminal state or after 200 steps.",
                Ui.controls(Ui.labeled("Episodes", episodes), Ui.labeled("Alpha", alpha),
                        Ui.labeled("Gamma", gamma), Ui.labeled("Epsilon", epsilon),
                        Ui.labeled("Seed", seed), train),
                status, canvas, chart,
                new Label("Q(s,a) <- Q(s,a) + alpha [reward + gamma max Q(s',a') - Q(s,a)]. "
                        + "Terminal states have no bootstrap term. Training uses a fixed epsilon-greedy policy.")));
        status.setText("Train the agent to inspect its policy and learning curve.");
        draw(null);
    }

    private void draw(QLearning.Result result) {
        var g = canvas.getGraphicsContext2D();
        String[] arrows = {">", "^", "<", "v"};
        for (int y = 0; y < QLearning.HEIGHT; y++) {
            for (int x = 0; x < QLearning.WIDTH; x++) {
                Cell cell = new Cell(x, y);
                boolean wall = QLearning.WALLS.contains(cell);
                double value = result == null ? 0 : result.value(cell);
                Color color = wall ? Color.web("#334155")
                        : cell.equals(QLearning.GOAL) ? Color.LIGHTGREEN
                        : cell.equals(QLearning.PIT) ? Color.SALMON
                        : Color.color(0.9 - 0.4 * Math.max(0, value) / 10, 0.94, 0.98);
                g.setFill(color);
                g.fillRect(x * SIZE + 1, y * SIZE + 1, SIZE - 2, SIZE - 2);
                g.setFill(Color.web("#0f172a"));
                if (wall) {
                    continue;
                }
                String label = cell.equals(QLearning.GOAL) ? "GOAL"
                        : cell.equals(QLearning.PIT) ? "PIT"
                        : result == null ? "" : arrows[result.action(cell)];
                g.fillText(label, x * SIZE + 24, y * SIZE + 25);
                if (result != null && !QLearning.terminal(cell)) {
                    g.fillText(String.format(Locale.ROOT, "%.2f", value), x * SIZE + 20, y * SIZE + 48);
                }
                if (cell.equals(QLearning.START)) {
                    g.fillText("START", x * SIZE + 16, y * SIZE + 65);
                }
                if (result != null && result.greedyPath().contains(cell)) {
                    g.setStroke(Color.DARKORANGE);
                    g.setLineWidth(3);
                    g.strokeRect(x * SIZE + 3, y * SIZE + 3, SIZE - 6, SIZE - 6);
                }
            }
        }
    }
}
