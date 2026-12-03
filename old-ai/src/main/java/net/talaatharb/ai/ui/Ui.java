package net.talaatharb.ai.ui;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

final class Ui implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(Ui.class.getName());
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "ai-computation");
        thread.setDaemon(true);
        return thread;
    });

    static VBox page(String title, String description, Node... content) {
        Label heading = new Label(title);
        heading.setFont(Font.font("System", FontWeight.BOLD, 24));
        Label subtitle = new Label(description);
        subtitle.setWrapText(true);
        VBox box = new VBox(14, heading, subtitle);
        box.getChildren().addAll(content);
        box.setPadding(new Insets(22));
        box.setFillWidth(true);
        return box;
    }

    static ScrollPane scroll(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        return pane;
    }

    static HBox controls(Node... nodes) {
        HBox box = new HBox(10, nodes);
        box.setAlignment(javafx.geometry.Pos.BOTTOM_LEFT);
        box.setFillHeight(false);
        box.getStyleClass().add("control-row");
        return box;
    }

    static Label status() {
        Label label = new Label();
        label.setWrapText(true);
        return label;
    }

    static Spinner<Integer> integer(int min, int max, int value) {
        Spinner<Integer> spinner = new Spinner<>(min, max, value);
        spinner.setPrefWidth(95);
        return spinner;
    }

    static Spinner<Double> decimal(double min, double max, double value, double step) {
        Spinner<Double> spinner = new Spinner<>(min, max, value, step);
        spinner.setPrefWidth(95);
        return spinner;
    }

    static VBox labeled(String text, Node control) {
        return new VBox(4, new Label(text), control);
    }

    static void grow(Node node) {
        VBox.setVgrow(node, Priority.ALWAYS);
    }

    static Button button(String text, String id, Label status, Runnable action) {
        Button button = new Button(text);
        button.setId(id);
        button.setOnAction(event -> {
            try {
                action.run();
            } catch (RuntimeException error) {
                error(status, error);
            }
        });
        return button;
    }

    <T> void compute(Button button, Label status, Supplier<T> calculation, Consumer<T> display) {
        button.setDisable(true);
        status.setText("Computing...");
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return calculation.get();
            }
        };
        task.setOnSucceeded(event -> {
            button.setDisable(false);
            try {
                display.accept(task.getValue());
            } catch (RuntimeException error) {
                error(status, error);
            }
        });
        task.setOnFailed(event -> {
            button.setDisable(false);
            error(status, task.getException());
        });
        executor.submit(task);
    }

    private static void error(Label status, Throwable error) {
        LOG.log(Level.WARNING, "AI demonstration failed", error);
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        status.setText("Error: " + message);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Cannot run demonstration");
        alert.setHeaderText("Please check the input");
        alert.setContentText(message);
        alert.show();
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
