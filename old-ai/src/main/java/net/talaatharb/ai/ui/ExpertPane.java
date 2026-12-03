package net.talaatharb.ai.ui;

import java.util.LinkedHashSet;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import net.talaatharb.ai.algorithms.ExpertSystem;

final class ExpertPane extends VBox {
    ExpertPane() {
        FlowPane facts = new FlowPane(16, 12);
        facts.setPrefWrapLength(750);
        for (String name : new String[] {"no_power", "plugged_in", "burnt_smell", "slow",
                "high_cpu", "low_disk", "unknown_process"}) {
            CheckBox check = new CheckBox(name);
            check.setSelected(name.equals("slow") || name.equals("low_disk"));
            facts.getChildren().add(check);
        }
        TextArea rules = new TextArea();
        rules.setEditable(false);
        rules.setPrefRowCount(6);
        rules.setText(ExpertSystem.exampleRules().stream()
                .map(r -> r.name() + ": " + String.join(" AND ", new java.util.TreeSet<>(r.premises()))
                        + " => " + r.conclusion())
                .collect(java.util.stream.Collectors.joining("\n")));
        TextArea trace = new TextArea();
        trace.setId("expert-trace");
        trace.setEditable(false);
        trace.setPrefRowCount(10);
        Label status = Ui.status();
        Runnable infer = () -> {
            var selected = new LinkedHashSet<String>();
            facts.getChildren().stream().map(n -> (CheckBox) n).filter(CheckBox::isSelected)
                    .forEach(c -> selected.add(c.getText()));
            var result = ExpertSystem.infer(selected, ExpertSystem.exampleRules());
            StringBuilder text = new StringBuilder("Initial facts: " + selected + "\n\n");
            int step = 1;
            for (var firing : result.trace()) {
                text.append(step++).append(". ").append(firing.rule()).append(": ")
                        .append(new java.util.TreeSet<>(firing.premises())).append(" -> ")
                        .append(firing.conclusion()).append('\n');
            }
            text.append("\nFixed-point facts: ").append(new java.util.TreeSet<>(result.facts()));
            trace.setText(text.toString());
            status.setText("Forward chaining reached a fixed point. " + result.trace().size()
                    + " rules fired; " + result.facts().size() + " facts known."
                    + " Unchecked facts are unknown, not false.");
        };
        getChildren().add(Ui.page("Expert systems: explainable rule inference",
                "An original production-rule engine for a fictional computer troubleshooting scenario. "
                        + "Select observed facts and follow the explanation chain as new conclusions activate rules.",
                facts, Ui.labeled("Rule base (positive Horn rules)", rules),
                Ui.button("Infer conclusions", "expert-run", status, infer), status, trace,
                new Label("Each new conclusion is added once. Chaining stops when no rule can add a fact. "
                        + "This is an educational rule base, not a real diagnostic tool.")));
        infer.run();
    }
}
