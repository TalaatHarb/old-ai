package net.talaatharb.ai.algorithms;

import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class PropositionalLogic {
    public record Row(String assignment, boolean knowledgeBase, boolean query) {}
    public record Result(List<String> symbols, List<Row> rows, boolean entailed, boolean aimaEntailed,
                         int satisfyingModels) {}

    private PropositionalLogic() {}

    public static Result evaluate(String premises, String query) {
        if (premises.isBlank() || query.isBlank() || premises.length() + query.length() > 4000) {
            throw new IllegalArgumentException("Enter premises and a query (at most 4000 characters).");
        }
        KnowledgeBase kb = new KnowledgeBase();
        for (String line : premises.lines().filter(s -> !s.isBlank()).toList()) {
            kb.tell(line.trim());
        }
        Sentence question = new PLParser().parse(query.trim());
        KnowledgeBase queryKb = new KnowledgeBase();
        queryKb.tell(question);
        var symbols = new TreeSet<PropositionSymbol>(
                java.util.Comparator.comparing(PropositionSymbol::toString));
        symbols.addAll(kb.getSymbols());
        symbols.addAll(queryKb.getSymbols());
        symbols.removeIf(s -> s.isAlwaysTrue() || s.isAlwaysFalse());
        if (symbols.size() > 10) {
            throw new IllegalArgumentException("Truth-table visualization is limited to 10 symbols.");
        }
        List<PropositionSymbol> ordered = List.copyOf(symbols);
        List<Row> rows = new ArrayList<>();
        boolean entails = true;
        int satisfying = 0;
        for (int mask = 0; mask < (1 << ordered.size()); mask++) {
            Model model = new Model();
            List<String> values = new ArrayList<>();
            for (int i = 0; i < ordered.size(); i++) {
                boolean value = (mask & (1 << i)) != 0;
                model.unionInPlace(ordered.get(i), value);
                values.add(ordered.get(i) + "=" + (value ? "T" : "F"));
            }
            boolean holds = model.isTrue(kb.asSentence());
            boolean answer = model.isTrue(question);
            if (holds) {
                satisfying++;
                entails &= answer;
            }
            rows.add(new Row(String.join(", ", values), holds, answer));
        }
        return new Result(ordered.stream().map(Object::toString).toList(), List.copyOf(rows),
                entails, kb.askWithTTEntails(query.trim()), satisfying);
    }
}
