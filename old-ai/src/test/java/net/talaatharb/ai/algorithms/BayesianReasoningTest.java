package net.talaatharb.ai.algorithms;

import static org.junit.jupiter.api.Assertions.*;

import net.talaatharb.ai.algorithms.BayesianReasoning.Evidence;
import org.junit.jupiter.api.Test;

class BayesianReasoningTest {
    @Test
    void positiveAlarmDemonstratesTheBaseRateEffect() {
        var result = BayesianReasoning.infer(0.01, 0.95, 0.05, Evidence.POSITIVE);
        assertEquals(0.0095 / 0.059, result.posterior(), 1e-12);
        assertEquals(result.posterior(), result.aimaPosterior(), 1e-12);
        assertEquals(0.059, result.evidenceProbability(), 1e-12);
    }

    @Test
    void negativeAndAbsentEvidenceAgreeWithAima() {
        for (Evidence evidence : Evidence.values()) {
            var result = BayesianReasoning.infer(0.3, 0.8, 0.1, evidence);
            assertEquals(result.posterior(), result.aimaPosterior(), 1e-12);
            if (evidence == Evidence.NONE) {
                assertEquals(0.3, result.posterior(), 1e-12);
            } else if (evidence == Evidence.NEGATIVE) {
                assertEquals(0.06 / 0.69, result.posterior(), 1e-12);
            }
        }
    }

    @Test
    void deterministicModelsAreSupportedButImpossibleEvidenceIsRejected() {
        assertEquals(1, BayesianReasoning.infer(0.5, 1, 0, Evidence.POSITIVE).posterior());
        assertThrows(IllegalArgumentException.class,
                () -> BayesianReasoning.infer(0, 1, 0, Evidence.POSITIVE));
        assertThrows(IllegalArgumentException.class,
                () -> BayesianReasoning.infer(Double.NaN, 0.8, 0.1, Evidence.NONE));
    }
}
