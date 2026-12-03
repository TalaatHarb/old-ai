package net.talaatharb.ai;

import javafx.application.Application;
import net.talaatharb.ai.ui.VisualizationApplication;

public final class VisualizationLauncher {
    private VisualizationLauncher() {}

    public static void main(String[] args) {
        Application.launch(VisualizationApplication.class, args);
    }
}
