package net.talaatharb.ai.ui;

import java.util.List;
import java.util.Locale;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import net.talaatharb.ai.algorithms.CollaborativeFiltering;

final class RecommenderPane extends VBox {
    private static final List<String> USERS = List.of("Alex", "Casey", "Morgan", "Riley", "Sam", "Taylor");
    private static final List<String> ITEMS = List.of("Space voyage", "Robot uprising", "Mountain trek",
            "City mystery", "Quiet garden", "Jazz night");
    private final double[][] ratings = {
        {5, 4, 0, 0, 1, 0}, {5, 5, 4, 2, 1, 2}, {4, 4, 5, 3, 2, 1},
        {1, 2, 2, 5, 5, 4}, {2, 1, 1, 4, 4, 5}, {4, 5, 3, 1, 2, 0}
    };

    RecommenderPane() {
        ComboBox<String> user = new ComboBox<>();
        user.getItems().setAll(USERS);
        user.setValue(USERS.getFirst());
        user.setId("recommender-user");
        Spinner<Integer> neighbors = Ui.integer(1, USERS.size() - 1, 3);
        Label status = Ui.status();
        TableView<Integer> matrix = new TableView<>();
        matrix.setId("ratings-table");
        TableColumn<Integer, String> itemColumn = new TableColumn<>("Item");
        itemColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(ITEMS.get(c.getValue())));
        itemColumn.setPrefWidth(180);
        matrix.getColumns().add(itemColumn);
        for (int i = 0; i < USERS.size(); i++) {
            int index = i;
            TableColumn<Integer, String> column = new TableColumn<>(USERS.get(i));
            column.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                    ratings[index][c.getValue()] == 0 ? "-"
                            : String.format(Locale.ROOT, "%.0f", ratings[index][c.getValue()])));
            column.setPrefWidth(95);
            matrix.getColumns().add(column);
        }
        for (int i = 0; i < ITEMS.size(); i++) {
            matrix.getItems().add(i);
        }
        matrix.setPrefHeight(215);
        BarChart<String, Number> scores = new BarChart<>(new CategoryAxis(), new NumberAxis(0, 5, 1));
        scores.setId("recommendation-chart");
        scores.setAnimated(false);
        scores.setLegendVisible(false);
        scores.setPrefHeight(290);
        scores.getYAxis().setLabel("Predicted rating");
        Label explanation = Ui.status();
        Runnable recommend = () -> {
            int target = USERS.indexOf(user.getValue());
            var result = CollaborativeFiltering.recommend(ratings, target, neighbors.getValue());
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (var recommendation : result.recommendations()) {
                series.getData().add(new XYChart.Data<>(ITEMS.get(recommendation.item()), recommendation.score()));
            }
            scores.getData().clear();
            scores.getData().add(series);
            scores.setTitle("Unrated items for " + USERS.get(target));
            explanation.setText("Selected neighbors (cosine similarity on shared ratings):\n"
                    + result.neighbors().stream()
                            .map(n -> String.format(Locale.ROOT, "%s: %.3f (%d shared items)",
                                    USERS.get(n.user()), n.similarity(), n.sharedRatings()))
                            .collect(java.util.stream.Collectors.joining("  |  ")));
            status.setText(result.neighbors().isEmpty()
                    ? "Insufficient overlap: no user shares at least two ratings. No predictions can be made."
                    : result.recommendations().isEmpty()
                            ? "No eligible unrated items have ratings from the selected neighbors."
                            : result.recommendations().size()
                                    + " recommendations ranked by similarity-weighted rating. Already-rated items are excluded.");
        };
        ComboBox<String> item = new ComboBox<>();
        item.getItems().setAll(ITEMS);
        item.setValue(ITEMS.getFirst());
        item.setId("recommender-item");
        Spinner<Integer> rating = Ui.integer(0, 5, 5);
        rating.setId("recommender-rating");
        getChildren().add(Ui.page("Recommender systems: collaborative filtering",
                "An original user-based recommender on a fictional ratings matrix. Choose a user and neighbor count. "
                        + "Cosine similarity requires at least two co-rated items; predictions use only neighbors "
                        + "who rated the candidate item. There is no popularity fallback.",
                Ui.controls(Ui.labeled("User / profile to edit", user), Ui.labeled("Neighbors", neighbors),
                        Ui.button("Recommend items", "recommender-run", status, recommend)),
                Ui.controls(Ui.labeled("Item to edit", item), Ui.labeled("Rating (0 = missing)", rating),
                        Ui.button("Set rating", "recommender-edit", status, () -> {
                            ratings[USERS.indexOf(user.getValue())][ITEMS.indexOf(item.getValue())] = rating.getValue();
                            matrix.refresh();
                            recommend.run();
                        })),
                matrix, status, scores, explanation,
                new Label("Prediction = sum(similarity * neighbor rating) / sum(similarity), "
                        + "using the selected neighbors with a rating for that item. Edit ratings to explore cold start.")));
        recommend.run();
    }
}
