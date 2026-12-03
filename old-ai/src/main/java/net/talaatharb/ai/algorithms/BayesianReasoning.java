package net.talaatharb.ai.algorithms;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;

public final class BayesianReasoning {
    public enum Evidence { NONE, POSITIVE, NEGATIVE }
    public record Result(double prior, double posterior, double aimaPosterior, double evidenceProbability) {}

    private BayesianReasoning() {}

    public static Result infer(double prior, double sensitivity, double falsePositive, Evidence evidence) {
        probability(prior);
        probability(sensitivity);
        probability(falsePositive);
        java.util.Objects.requireNonNull(evidence, "Evidence is required.");
        double likelihoodTrue = evidence == Evidence.NEGATIVE ? 1 - sensitivity : sensitivity;
        double likelihoodFalse = evidence == Evidence.NEGATIVE ? 1 - falsePositive : falsePositive;
        if (evidence == Evidence.NONE) {
            likelihoodTrue = 1;
            likelihoodFalse = 1;
        }
        double normalizer = prior * likelihoodTrue + (1 - prior) * likelihoodFalse;
        if (normalizer == 0) {
            throw new IllegalArgumentException("This evidence is impossible under the supplied model.");
        }
        double posterior = prior * likelihoodTrue / normalizer;
        var cause = new RandVar("Fault", new BooleanDomain());
        var observation = new RandVar("Alarm", new BooleanDomain());
        var causeNode = new FullCPTNode(cause, new double[] {prior, 1 - prior});
        new FullCPTNode(observation,
                new double[] {sensitivity, 1 - sensitivity, falsePositive, 1 - falsePositive}, causeNode);
        AssignmentProposition[] observations = evidence == Evidence.NONE
                ? new AssignmentProposition[0]
                : new AssignmentProposition[] {
                    new AssignmentProposition(observation, evidence == Evidence.POSITIVE)
                };
        double aima = new EnumerationAsk().ask(
                new RandomVariable[] {cause}, observations, new BayesNet(causeNode)).getValues()[0];
        return new Result(prior, posterior, aima, normalizer);
    }

    private static void probability(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 1) {
            throw new IllegalArgumentException("Probabilities must be finite numbers between 0 and 1.");
        }
    }
}
