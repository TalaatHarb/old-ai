package net.talaatharb.ai.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.chart.Chart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Slider;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "javafx.smoke", matches = "true")
class VisualizationSmokeTest {
    @Test
    void everyTabRendersAndRunsItsDemonstration() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        AtomicReference<Throwable> uncaught = new AtomicReference<>();
        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> uncaught.set(error));
            started.countDown();
        });
        assertTrue(started.await(15, TimeUnit.SECONDS));
        AtomicReference<MainView> view = new AtomicReference<>();
        AtomicReference<Stage> stage = new AtomicReference<>();
        try {
            fx(() -> {
                stage.set(new Stage());
                new VisualizationApplication().start(stage.get());
                view.set((MainView) stage.get().getScene().getRoot());
                assertTrue(stage.get().isMaximized());
                assertEquals(10, view.get().tabs().getTabs().size());
                return null;
            });
            String[] buttons = {"search-run", "logic-run", "probability-run", "rl-run",
                    "expert-run", "tree-run", "forest-run", "recommender-run", "svm-run", "clustering-run"};
            for (int i = 0; i < buttons.length; i++) {
                int index = i;
                String id = buttons[i];
                fx(() -> {
                    view.get().tabs().getSelectionModel().select(index);
                    view.get().applyCss();
                    view.get().layout();
                    var tab = view.get().tabs().getTabs().get(index);
                    Button button = (Button) tab.getContent().lookup("#" + id);
                    assertNotNull(button, id);
                    assertTrue(button.isVisible());
                    assertControlAlignment(tab.getContent());
                    button.fire();
                    return null;
                });
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
                while (fx(() -> ((Button) view.get().tabs().getTabs().get(index)
                        .getContent().lookup("#" + id)).isDisabled())) {
                    assertTrue(System.nanoTime() < deadline, "Timed out waiting for " + id);
                    Thread.sleep(30);
                }
                fx(() -> {
                    var content = view.get().tabs().getTabs().get(index).getContent();
                    assertTrue(content.getBoundsInParent().getWidth() > 500);
                    assertTrue(Window.getWindows().stream().noneMatch(w -> w != stage.get() && w.isShowing()),
                            "Unexpected error dialog in " + id);
                    if (index == 1) {
                        assertEquals(8, ((TableView<?>) content.lookup("#logic-table")).getItems().size());
                    } else if (index == 4) {
                        assertTrue(((TextArea) content.lookup("#expert-trace")).getText()
                                .contains("backup_before_cleanup"));
                    } else if (index == 2 || index == 3 || index >= 5) {
                        assertFalse(((javafx.scene.chart.XYChart<?, ?>) content.lookupAll(".chart")
                                .stream().filter(Chart.class::isInstance).findFirst().orElseThrow())
                                .getData().isEmpty());
                    }
                    assertNotNull(view.get().snapshot(null, null));
                    return null;
                });
            }
            fx(() -> {
                var content = view.get().tabs().getTabs().get(1).getContent();
                view.get().tabs().getSelectionModel().select(1);
                ((TextArea) content.lookup("#logic-premises")).setText("Rain");
                ((TextField) content.lookup("#logic-query")).setText("Wet");
                ((Button) content.lookup("#logic-run")).fire();
                TableView<?> table = (TableView<?>) content.lookup("#logic-table");
                assertEquals(4, table.getItems().size());
                return null;
            });
            fx(() -> {
                view.get().tabs().getSelectionModel().select(7);
                var content = view.get().tabs().getTabs().get(7).getContent();
                ((ComboBox<?>) content.lookup("#recommender-item")).getSelectionModel().select(2);
                ((Button) content.lookup("#recommender-edit")).fire();
                var chart = (javafx.scene.chart.XYChart<?, ?>) content.lookup("#recommendation-chart");
                assertEquals(2, chart.getData().getFirst().getData().size());
                view.get().tabs().getSelectionModel().select(9);
                content = view.get().tabs().getTabs().get(9).getContent();
                ((Button) content.lookup("#clustering-step")).fire();
                assertEquals(1, ((Slider) content.lookup("#clustering-progress")).getValue());
                return null;
            });
            assertNull(uncaught.get(), () -> "Uncaught JavaFX error: " + uncaught.get());
        } finally {
            fx(() -> {
                if (view.get() != null) {
                    view.get().close();
                }
                if (stage.get() != null) {
                    stage.get().close();
                }
                Platform.exit();
                return null;
            });
        }
    }

    private static void assertControlAlignment(javafx.scene.Node content) {
        for (var node : content.lookupAll(".control-row")) {
            HBox row = (HBox) node;
            Double bottom = null;
            for (var child : row.getChildren()) {
                var control = child instanceof VBox labeled ? labeled.getChildren().getLast() : child;
                double y = control.localToScene(control.getBoundsInLocal()).getMaxY();
                if (bottom != null) {
                    assertEquals(bottom, y, 1.0, "Button/field bottoms must align within each control row.");
                }
                bottom = y;
            }
        }
    }

    private static <T> T fx(java.util.concurrent.Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }
}
