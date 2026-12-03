package net.talaatharb.ai.algorithms;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ExpertSystem {
    public record Rule(String name, Set<String> premises, String conclusion) {
        public Rule {
            premises = Set.copyOf(premises);
            if (name == null || name.isBlank() || conclusion == null || conclusion.isBlank()
                    || premises.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Rules require a name and nonempty fact names.");
            }
        }
    }
    public record Firing(String rule, Set<String> premises, String conclusion) {}
    public record Result(Set<String> facts, List<Firing> trace) {}

    private ExpertSystem() {}

    public static List<Rule> exampleRules() {
        return List.of(
                new Rule("R1", Set.of("no_power", "plugged_in"), "check_power_supply"),
                new Rule("R2", Set.of("slow", "high_cpu"), "inspect_processes"),
                new Rule("R3", Set.of("slow", "low_disk"), "free_disk_space"),
                new Rule("R4", Set.of("check_power_supply", "burnt_smell"), "replace_power_supply"),
                new Rule("R5", Set.of("inspect_processes", "unknown_process"), "scan_for_malware"),
                new Rule("R6", Set.of("free_disk_space"), "backup_before_cleanup"));
    }

    public static Result infer(Set<String> initialFacts, List<Rule> rules) {
        if (initialFacts.stream().anyMatch(s -> s == null || s.isBlank())) {
            throw new IllegalArgumentException("Facts must have nonempty names.");
        }
        Set<String> facts = new LinkedHashSet<>(initialFacts);
        List<Firing> trace = new ArrayList<>();
        boolean changed;
        do {
            changed = false;
            for (Rule rule : rules) {
                if (facts.containsAll(rule.premises) && facts.add(rule.conclusion)) {
                    trace.add(new Firing(rule.name, rule.premises, rule.conclusion));
                    changed = true;
                }
            }
        } while (changed);
        return new Result(java.util.Collections.unmodifiableSet(facts), List.copyOf(trace));
    }
}
