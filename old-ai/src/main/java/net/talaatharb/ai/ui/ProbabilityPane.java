package net.talaatharb.ai.ui;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
import net.talaatharb.ai.algorithms.BayesianReasoning;

final class ProbabilityPane extends VBox {
    ProbabilityPane() {
        Slider prior = slider(0.01);
        Slider sensitivity = slider(0.95);
        Slider falsePositive = slider(0.05);
        ComboBox<BayesianReasoning.Evidence> evidence = new ComboBox<>();
        evidence.getItems().setAll(BayesianReasoning.Evidence.values());
        evidence.setValue(BayesianReasoning.Evidence.POSITIVE);
        Label status = Ui.status();
        CategoryAxis categories = new CategoryAxis();
        NumberAxis probability = new NumberAxis(0, 1, 0.1);
        probability.setLabel("Probability");
        BarChart<String, Number> chart = new BarChart<>(categories, probability);
        chart.setTitle("Fault probability before and after observing an alarm");
        chart.setAnimated(false);
        chart.setPrefHeight(360);
        Runnable infer = () -> {
            var result = BayesianReasoning.infer(prior.getValue(), sensitivity.getValue(),
                    falsePositive.getValue(), evidence.getValue());
            chart.getData().clear();
            XYChart.Series<String, Number> ours = new XYChart.Series<>();
            ours.setName("Original Bayes rule");
            ours.getData().add(new XYChart.Data<>("Prior", result.prior()));
            ours.getData().add(new XYChart.Data<>("Posterior", result.posterior()));
            XYChart.Series<String, Number> aima = new XYChart.Series<>();
            aima.setName("AIMA EnumerationAsk");
            aima.getData().add(new XYChart.Data<>("Posterior", result.aimaPosterior()));
            chart.getData().add(ours);
            chart.getData().add(aima);
            status.setText(String.format(java.util.Locale.ROOT,
                    "P(Fault)=%.3f | P(Alarm|Fault)=%.3f | P(Alarm|~Fault)=%.3f%n"
                            + "Posterior: %.6f | AIMA: %.6f | P(evidence): %.6f",
                    prior.getValue(), sensitivity.getValue(), falsePositive.getValue(),
                    result.posterior(), result.aimaPosterior(), result.evidenceProbability()));
        };
        getChildren().add(Ui.page("Probability: Bayesian belief update",
                "A two-node Bayesian network: Fault -> Alarm. Explore base rates, sensor sensitivity and "
                        + "false positives. Exact AIMA enumeration and original Bayes-rule inference use the same CPT.",
                Ui.controls(Ui.labeled("Evidence", evidence),
                        Ui.button("Update belief", "probability-run", status, infer)),
                Ui.labeled("Prior P(Fault)", prior),
                Ui.labeled("Sensitivity P(Alarm | Fault)", sensitivity),
                Ui.labeled("False positive P(Alarm | ~Fault)", falsePositive),
                status, chart,
                new Label("P(Fault | evidence) = P(evidence | Fault) P(Fault) / P(evidence). "
                        + "No evidence leaves the prior unchanged.")));
        infer.run();
    }

    private static Slider slider(double value) {
        Slider slider = new Slider(0, 1, value);
        slider.setShowTickLabels(true);
        slider.setShowTickMarks(true);
        slider.setMajorTickUnit(0.2);
        slider.setBlockIncrement(0.01);
        return slider;
    }
}
