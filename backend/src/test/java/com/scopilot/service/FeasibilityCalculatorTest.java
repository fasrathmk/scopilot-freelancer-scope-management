package com.scopilot.service;

import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.SkillLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeasibilityCalculatorTest {

    @Test
    void workloadPercentUsesCommittedOverWeeklyCapacity() {
        assertEquals(55.0, FeasibilityCalculator.workloadPercent(16.5, 30));
        assertEquals(0.0, FeasibilityCalculator.workloadPercent(0, 30));
        assertEquals(133.3, FeasibilityCalculator.workloadPercent(40, 30));
    }

    @Test
    void recommendationThresholdsAreDeterministic() {
        assertEquals(FeasibilityRecommendation.ACCEPT, FeasibilityCalculator.recommendation(80));
        assertEquals(FeasibilityRecommendation.ACCEPT, FeasibilityCalculator.recommendation(100));
        assertEquals(FeasibilityRecommendation.NEGOTIATE, FeasibilityCalculator.recommendation(79));
        assertEquals(FeasibilityRecommendation.NEGOTIATE, FeasibilityCalculator.recommendation(50));
        assertEquals(FeasibilityRecommendation.REJECT, FeasibilityCalculator.recommendation(49));
        assertEquals(FeasibilityRecommendation.REJECT, FeasibilityCalculator.recommendation(0));
    }

    @Test
    void healthyCapacityScoresInAcceptRange() {
        int score = FeasibilityCalculator.score(
                16.5,
                5,
                30,
                LocalDate.now().plusDays(10),
                SkillLevel.ADVANCED,
                new BigDecimal("120"),
                Complexity.LOW
        );
        assertTrue(score >= 50, "Expected a workable score, got " + score);
        assertTrue(
                FeasibilityCalculator.recommendation(score) != FeasibilityRecommendation.REJECT,
                "Healthy capacity should not be REJECT, got score " + score
        );
    }

    @Test
    void overloadedShortDeadlineScoresAsRejectOrNegotiate() {
        int score = FeasibilityCalculator.score(
                28,
                12,
                30,
                LocalDate.now().plusDays(1),
                SkillLevel.BEGINNER,
                new BigDecimal("20"),
                Complexity.HIGH
        );
        assertTrue(score < 80, "Overloaded work should not be ACCEPT, got " + score);
        assertEquals(FeasibilityRecommendation.REJECT, FeasibilityCalculator.recommendation(score));
    }

    @Test
    void budgetAssessmentUsesImpliedHourlyRate() {
        assertEquals(BudgetAssessment.REASONABLE, FeasibilityCalculator.budgetAssessment(new BigDecimal("50"), 3));
        assertEquals(BudgetAssessment.VERY_LOW, FeasibilityCalculator.budgetAssessment(new BigDecimal("20"), 8));
        assertEquals(BudgetAssessment.GENEROUS, FeasibilityCalculator.budgetAssessment(new BigDecimal("400"), 8));
    }

    @Test
    void deadlineAssessmentFlagsUnrealisticDates() {
        DeadlineAssessment tight = FeasibilityCalculator.deadlineAssessment(10, 20, 30, LocalDate.now().plusDays(2));
        DeadlineAssessment past = FeasibilityCalculator.deadlineAssessment(4, 10, 30, LocalDate.now().minusDays(1));
        assertTrue(tight == DeadlineAssessment.TIGHT || tight == DeadlineAssessment.UNREALISTIC);
        assertEquals(DeadlineAssessment.UNREALISTIC, past);
    }

    @Test
    void revisionLimitOverrideWinsOverAi() {
        FeasibilityCalculator.RequestOverrideResult result = FeasibilityCalculator.applyRevisionLimit(
                "NORMAL_REVISION", 3, 3);
        assertEquals("NORMAL_REVISION", result.aiClassification());
        assertEquals("REVISION_LIMIT_EXCEEDED", result.finalClassification());
        assertTrue(result.overridden());
    }

    @Test
    void revisionLimitDoesNotOverrideWhenCapacityRemains() {
        FeasibilityCalculator.RequestOverrideResult result = FeasibilityCalculator.applyRevisionLimit(
                "NORMAL_REVISION", 2, 3);
        assertEquals("NORMAL_REVISION", result.finalClassification());
        assertEquals(false, result.overridden());
    }

    @Test
    void unlimitedRevisionsNeverExceedLimit() {
        FeasibilityCalculator.RequestOverrideResult result = FeasibilityCalculator.applyRevisionLimit(
                "NORMAL_REVISION", 20, null, true);
        assertEquals("NORMAL_REVISION", result.finalClassification());
        assertEquals(false, result.overridden());
    }

    @Test
    void limitedRevisionsExceedWhenUsedEqualsLimit() {
        FeasibilityCalculator.RequestOverrideResult result = FeasibilityCalculator.applyRevisionLimit(
                "NORMAL_REVISION", 3, 3, false);
        assertEquals("REVISION_LIMIT_EXCEEDED", result.finalClassification());
        assertEquals(true, result.overridden());
    }
}
