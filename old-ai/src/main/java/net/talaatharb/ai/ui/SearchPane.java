package net.talaatharb.ai.ui;

import java.util.HashSet;
import java.util.Set;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import net.talaatharb.ai.algorithms.GridSearch;
import net.talaatharb.ai.algorithms.GridSearch.Cell;

final class SearchPane extends VBox implements AutoCloseable {
    private static final double SIZE = 38;
    private GridSearch.Grid grid = GridSearch.example();
    private GridSearch.Result result;
    private final Canvas canvas = new Canvas(grid.width() * SIZE, grid.height() * SIZE);
    private final Slider progress = new Slider(0, 1, 0);
    private final Label status = Ui.status();
    private final Timeline playback = new Timeline(new KeyFrame(Duration.millis(70), e -> advance()));

    SearchPane() {
        ComboBox<GridSearch.Method> method = new ComboBox<>();
        method.getItems().setAll(GridSearch.Method.values());
        method.setValue(GridSearch.Method.A_STAR);
        Button run = Ui.button("Run search", "search-run", status, () -> {
            playback.stop();
            result = GridSearch.solve(grid, method.getValue());
            progress.setMax(Math.max(1, result.expanded().size()));
            progress.setValue(0);
            status.setText((result.found() ? "Path cost: " + (result.path().size() - 1) : "No path exists")
                    + " | Expanded: " + result.expanded().size()
                    + " | Use Step, Play or the slider to inspect the expansion trace.");
            draw();
        });
        Button step = Ui.button("Step", "search-step", status, this::advance);
        Button play = Ui.button("Play / pause", "search-play", status, () -> {
            if (playback.getStatus() == javafx.animation.Animation.Status.RUNNING) {
                playback.stop();
            } else if (result != null) {
                if (progress.getValue() >= progress.getMax()) {
                    progress.setValue(0);
                }
                playback.play();
            }
        });
        Button reset = Ui.button("Reset maze", "search-reset", status, () -> {
            grid = GridSearch.example();
            clear();
        });
        progress.setBlockIncrement(1);
        progress.setSnapToTicks(true);
        progress.setMajorTickUnit(1);
        progress.setMinorTickCount(0);
        progress.valueProperty().addListener((observable, old, value) -> draw());
        playback.setCycleCount(Timeline.INDEFINITE);
        canvas.setOnMouseClicked(event -> {
            Cell cell = new Cell((int) (event.getX() / SIZE), (int) (event.getY() / SIZE));
            if (cell.x() >= grid.width() || cell.y() >= grid.height()
                    || cell.equals(grid.start()) || cell.equals(grid.goal())) {
                return;
            }
            Set<Cell> walls = new HashSet<>(grid.walls());
            if (!walls.remove(cell)) {
                walls.add(cell);
            }
            grid = new GridSearch.Grid(grid.width(), grid.height(), walls, grid.start(), grid.goal());
            clear();
        });
        getChildren().add(Ui.page("Search: finding a route",
                "Compare original breadth-first search and Manhattan A* with AIMA breadth-first graph search. "
                        + "All moves cost 1. Click a cell to add or remove a wall.",
                Ui.controls(Ui.labeled("Implementation", method), run, step, play, reset),
                new Label("Green: start   Red: goal   Dark: wall   Blue: expanded   Gold: final shortest path"),
                canvas, progress, status,
                new Label("AIMA / A Modern Approach: uninformed and informed search. "
                        + "AIMA's early goal test can produce a different expansion count from our implementation.")));
        draw();
    }

    private void clear() {
        playback.stop();
        result = null;
        progress.setValue(0);
        status.setText("Maze updated. Run search to compute a new trace.");
        draw();
    }

    private void advance() {
        if (result != null && progress.getValue() < result.expanded().size()) {
            progress.setValue(progress.getValue() + 1);
        } else {
            playback.stop();
        }
    }

    private void draw() {
        var g = canvas.getGraphicsContext2D();
        Set<Cell> expanded = result == null ? Set.of()
                : new HashSet<>(result.expanded().subList(0,
                        Math.min((int) progress.getValue(), result.expanded().size())));
        Set<Cell> path = result != null && progress.getValue() >= result.expanded().size()
                ? new HashSet<>(result.path()) : Set.of();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Cell cell = new Cell(x, y);
                Color color = grid.walls().contains(cell) ? Color.web("#334155")
                        : path.contains(cell) ? Color.GOLD
                        : expanded.contains(cell) ? Color.LIGHTBLUE : Color.web("#f1f5f9");
                if (cell.equals(grid.start())) {
                    color = Color.LIGHTGREEN;
                } else if (cell.equals(grid.goal())) {
                    color = Color.SALMON;
                }
                g.setFill(color);
                g.fillRect(x * SIZE + 1, y * SIZE + 1, SIZE - 2, SIZE - 2);
                g.setFill(Color.web("#0f172a"));
                if (cell.equals(grid.start()) || cell.equals(grid.goal())) {
                    g.fillText(cell.equals(grid.start()) ? "S" : "G", x * SIZE + 14, y * SIZE + 24);
                }
            }
        }
    }

    @Override
    public void close() {
        playback.stop();
    }
}
