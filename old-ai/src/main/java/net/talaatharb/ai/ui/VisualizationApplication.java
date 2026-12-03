package net.talaatharb.ai.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class VisualizationApplication extends Application {
    private MainView view;

    @Override
    public void start(Stage stage) {
        view = new MainView();
        stage.setTitle("Classical AI Visualizer");
        stage.setScene(new Scene(view, 1280, 850));
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setMaximized(true);
        stage.show();
    }

    @Override
    public void stop() {
        if (view != null) {
            view.close();
        }
    }
}
