package net.talaatharb.ai.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import net.talaatharb.ai.algorithms.PropositionalLogic;

final class LogicPane extends VBox {
    LogicPane() {
        TextArea premises = new TextArea("Rain => Wet\nWet => Slippery\nRain");
        premises.setId("logic-premises");
        premises.setPrefRowCount(4);
        TextField query = new TextField("Slippery");
        query.setId("logic-query");
        Label status = Ui.status();
        TableView<PropositionalLogic.Row> table = new TableView<>();
        table.setId("logic-table");
        TableColumn<PropositionalLogic.Row, String> assignment = new TableColumn<>("Assignment");
        assignment.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().assignment()));
        assignment.setPrefWidth(550);
        TableColumn<PropositionalLogic.Row, String> kb = new TableColumn<>("KB true?");
        kb.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().knowledgeBase() ? "Yes" : "No"));
        TableColumn<PropositionalLogic.Row, String> q = new TableColumn<>("Query true?");
        q.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().query() ? "Yes" : "No"));
        TableColumn<PropositionalLogic.Row, String> counterexample = new TableColumn<>("Counterexample?");
        counterexample.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().knowledgeBase() && !c.getValue().query() ? "YES" : ""));
        table.getColumns().add(assignment);
        table.getColumns().add(kb);
        table.getColumns().add(q);
        table.getColumns().add(counterexample);
        table.setPrefHeight(350);
        Runnable evaluate = () -> {
            var result = PropositionalLogic.evaluate(premises.getText(), query.getText());
            table.getItems().setAll(result.rows());
            status.setText("Original truth-table enumeration: " + result.entailed()
                    + " | AIMA TT-ENTAILS: " + result.aimaEntailed()
                    + " | Satisfying KB models: " + result.satisfyingModels()
                    + (result.satisfyingModels() == 0
                            ? " | Inconsistent KB: entailment is vacuously true." : ""));
        };
        getChildren().add(Ui.page("Logic: entailment and counterexamples",
                "Enter one propositional premise per line. Supported syntax: ~, &, |, =>, <=> and parentheses. "
                        + "Our enumeration uses AIMA's parser and model evaluator, and is checked against TT-ENTAILS.",
                Ui.labeled("Knowledge base", premises), Ui.labeled("Query", query),
                Ui.button("Evaluate entailment", "logic-run", status, evaluate), status, table,
                new Label("Entailment means every model satisfying the knowledge base also satisfies the query. "
                        + "A counterexample disproves entailment. At most 10 proposition symbols.")));
        evaluate.run();
    }
}
