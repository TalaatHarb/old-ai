package net.talaatharb.ai.ui;

import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public final class MainView extends BorderPane implements AutoCloseable {
    private final Ui ui = new Ui();
    private final SearchPane search = new SearchPane();
    private final TabPane tabs = new TabPane();

    public MainView() {
        Label title = new Label("CLASSICAL AI  /  Interactive algorithm laboratory");
        title.setFont(Font.font("System", FontWeight.BOLD, 18));
        title.setPadding(new Insets(16, 22, 16, 22));
        setTop(title);
        tabs.setId("method-tabs");
        tabs.setSide(Side.LEFT);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        add("Search", search);
        add("Logic", new LogicPane());
        add("Probability", new ProbabilityPane());
        add("Reinforcement learning", new ReinforcementPane(ui));
        add("Expert systems", new ExpertPane());
        add("Decision trees", new LearningPane(ui, false));
        add("Random forests", new LearningPane(ui, true));
        add("Recommender systems", new RecommenderPane());
        add("SVM", new SvmPane(ui));
        add("Clustering", new ClusteringPane(ui));
        setCenter(tabs);
        Label footer = new Label("AIMA-Java 3.0.0 + original implementations  |  JavaFX 2D charts and custom diagrams");
        footer.setPadding(new Insets(10, 22, 10, 22));
        setBottom(footer);
    }

    private void add(String title, javafx.scene.Node content) {
        tabs.getTabs().add(new Tab(title, Ui.scroll(content)));
    }

    public TabPane tabs() {
        return tabs;
    }

    @Override
    public void close() {
        search.close();
        ui.close();
    }
}
