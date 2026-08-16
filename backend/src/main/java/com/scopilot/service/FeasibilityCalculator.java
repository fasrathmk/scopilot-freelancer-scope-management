package com.scopilot.service;

import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.SkillLevel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic feasibility scoring. Weights:
 * workload 30%, deadline 25%, skill 20%, budget 15%, complexity 10%.
 */
public class FeasibilityCalculator {

    public static final int ACCEPT_THRESHOLD = 80;
    public static final int NEGOTIATE_THRESHOLD = 50;

    private FeasibilityCalculator() {
    }

    public static double workloadPercent(double committedHours, double availableHoursPerWeek) {
        if (availableHoursPerWeek <= 0) {
            return 100;
        }
        return round(Math.max(0, (committedHours / availableHoursPerWeek) * 100));
    }

    public static int score(
            double currentCommittedHours,
            double estimatedHours,
            double availableHoursPerWeek,
            LocalDate deadline,
            SkillLevel skillLevel,
            BigDecimal budget,
            Complexity complexity
    ) {
        double projectedCommitted = currentCommittedHours + Math.max(0, estimatedHours);
        int workloadScore = workloadCapacityScore(projectedCommitted, availableHoursPerWeek);
        int deadlineScore = deadlineScore(estimatedHours, currentCommittedHours, availableHoursPerWeek, deadline);
        int skillScore = skillMatchScore(skillLevel);
        int budgetScore = budgetScore(budget, estimatedHours);
        int complexityScore = complexityScore(complexity, skillLevel);

        double weighted = workloadScore * 0.30
                + deadlineScore * 0.25
                + skillScore * 0.20
                + budgetScore * 0.15
                + complexityScore * 0.10;
        return (int) Math.round(Math.max(0, Math.min(100, weighted)));
    }

    public static FeasibilityRecommendation recommendation(int score) {
        if (score >= ACCEPT_THRESHOLD) {
            return FeasibilityRecommendation.ACCEPT;
        }
        if (score >= NEGOTIATE_THRESHOLD) {
            return FeasibilityRecommendation.NEGOTIATE;
        }
        return FeasibilityRecommendation.REJECT;
    }

    public static AdditionalScopeDecision additionalScopeDecision(int score) {
        if (score >= ACCEPT_THRESHOLD) {
            return AdditionalScopeDecision.ACCEPT_ADDITIONAL_SCOPE;
        }
        if (score >= NEGOTIATE_THRESHOLD) {
            return AdditionalScopeDecision.NEGOTIATE_ADDITIONAL_SCOPE;
        }
        return AdditionalScopeDecision.DECLINE_ADDITIONAL_SCOPE;
    }

    public static int workloadCapacityScore(double projectedCommittedHours, double availableHoursPerWeek) {
        double projected = workloadPercent(projectedCommittedHours, availableHoursPerWeek);
        if (projected <= 70) {
            return 100;
        }
        if (projected <= 85) {
            return 80;
        }
        if (projected <= 100) {
            return 55;
        }
        if (projected <= 120) {
            return 25;
        }
        return 10;
    }

    public static int deadlineScore(
            double estimatedHours,
            double currentCommittedHours,
            double availableHoursPerWeek,
            LocalDate deadline
    ) {
        if (deadline == null) {
            return 20;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), deadline);
        if (days <= 0) {
            return 0;
        }
        double hoursAvailableUntilDeadline = (days / 7.0) * availableHoursPerWeek;
        double overlappingCommitments = currentCommittedHours * Math.min(1.0, days / 7.0);
        double freeHours = Math.max(0, hoursAvailableUntilDeadline - overlappingCommitments);
        if (estimatedHours <= freeHours) {
            return 100;
        }
        if (estimatedHours <= freeHours * 1.25) {
            return 70;
        }
        if (estimatedHours <= freeHours * 1.6) {
            return 40;
        }
        return 15;
    }

    public static DeadlineAssessment deadlineAssessment(
            double estimatedHours,
            double currentCommittedHours,
            double availableHoursPerWeek,
            LocalDate deadline
    ) {
        int score = deadlineScore(estimatedHours, currentCommittedHours, availableHoursPerWeek, deadline);
        if (score >= 80) {
            return DeadlineAssessment.FEASIBLE;
        }
        if (score >= 40) {
            return DeadlineAssessment.TIGHT;
        }
        return DeadlineAssessment.UNREALISTIC;
    }

    public static int skillMatchScore(SkillLevel skillLevel) {
        if (skillLevel == null) {
            return 20;
        }
        return switch (skillLevel) {
            case ADVANCED -> 100;
            case INTERMEDIATE -> 70;
            case BEGINNER -> 40;
        };
    }

    public static int budgetScore(BigDecimal budget, double estimatedHours) {
        BudgetAssessment assessment = budgetAssessment(budget, estimatedHours);
        return switch (assessment) {
            case GENEROUS -> 100;
            case REASONABLE -> 80;
            case LOW -> 45;
            case VERY_LOW -> 15;
        };
    }

    public static BudgetAssessment budgetAssessment(BigDecimal budget, double estimatedHours) {
        if (budget == null || estimatedHours <= 0) {
            return BudgetAssessment.LOW;
        }
        double impliedRate = budget.divide(BigDecimal.valueOf(estimatedHours), 2, RoundingMode.HALF_UP).doubleValue();
        if (impliedRate >= 40) {
            return BudgetAssessment.GENEROUS;
        }
        if (impliedRate >= 15) {
            return BudgetAssessment.REASONABLE;
        }
        if (impliedRate >= 8) {
            return BudgetAssessment.LOW;
        }
        return BudgetAssessment.VERY_LOW;
    }

    public static int complexityScore(Complexity complexity, SkillLevel skillLevel) {
        if (complexity == null) {
            return 70;
        }
        SkillLevel level = skillLevel == null ? SkillLevel.BEGINNER : skillLevel;
        return switch (complexity) {
            case LOW -> 95;
            case MEDIUM -> level == SkillLevel.BEGINNER ? 60 : 85;
            case HIGH -> switch (level) {
                case ADVANCED -> 75;
                case INTERMEDIATE -> 45;
                case BEGINNER -> 20;
            };
        };
    }

    public static List<String> risks(
            double currentWorkload,
            double projectedWorkload,
            DeadlineAssessment deadlineAssessment,
            BudgetAssessment budgetAssessment,
            SkillLevel skillLevel,
            Complexity complexity
    ) {
        List<String> risks = new ArrayList<>();
        if (projectedWorkload > 100) {
            risks.add("Projected workload exceeds weekly capacity");
        } else if (projectedWorkload >= 85) {
            risks.add("High workload");
        }
        if (deadlineAssessment == DeadlineAssessment.UNREALISTIC) {
            risks.add("Deadline is unrealistic for the estimated effort");
        } else if (deadlineAssessment == DeadlineAssessment.TIGHT) {
            risks.add("Short deadline");
        }
        if (budgetAssessment == BudgetAssessment.VERY_LOW || budgetAssessment == BudgetAssessment.LOW) {
            risks.add("Budget is low relative to estimated hours");
        }
        if (skillLevel == null) {
            risks.add("No matching skill recorded for this service type");
        } else if (complexity == Complexity.HIGH && skillLevel != SkillLevel.ADVANCED) {
            risks.add("High complexity relative to current skill level");
        }
        return risks;
    }

    public static List<String> suggestions(
            FeasibilityRecommendation recommendation,
            DeadlineAssessment deadlineAssessment,
            BudgetAssessment budgetAssessment,
            double projectedWorkload,
            LocalDate deadline
    ) {
        List<String> suggestions = new ArrayList<>();
        if (recommendation == FeasibilityRecommendation.ACCEPT && suggestions.isEmpty()) {
            return suggestions;
        }
        if (deadlineAssessment != DeadlineAssessment.FEASIBLE) {
            long days = deadline == null ? 0 : ChronoUnit.DAYS.between(LocalDate.now(), deadline);
            long extra = days <= 3 ? 2 : 3;
            suggestions.add("Request a " + extra + "-day deadline extension");
        }
        if (budgetAssessment == BudgetAssessment.LOW || budgetAssessment == BudgetAssessment.VERY_LOW) {
            suggestions.add("Negotiate a higher budget to match estimated effort");
        }
        if (projectedWorkload >= 85) {
            suggestions.add("Reduce concurrent work or extend the timeline before accepting");
        }
        if (recommendation == FeasibilityRecommendation.REJECT) {
            suggestions.add("Decline this project or propose a much smaller scope");
        }
        return suggestions;
    }

    public static List<String> reasons(
            int score,
            int workloadScore,
            int deadlineScore,
            int skillScore,
            int budgetScore,
            int complexityScore
    ) {
        return List.of(
                "Feasibility score " + score + "/100",
                "Workload capacity " + workloadScore + "/100 (30%)",
                "Deadline feasibility " + deadlineScore + "/100 (25%)",
                "Skill match " + skillScore + "/100 (20%)",
                "Budget suitability " + budgetScore + "/100 (15%)",
                "Complexity suitability " + complexityScore + "/100 (10%)"
        );
    }

    public static RequestOverrideResult applyRevisionLimit(
            String aiClassification,
            int revisionsUsed,
            Integer revisionLimit
    ) {
        return applyRevisionLimit(aiClassification, revisionsUsed, revisionLimit, false);
    }

    public static RequestOverrideResult applyRevisionLimit(
            String aiClassification,
            int revisionsUsed,
            Integer revisionLimit,
            boolean unlimitedRevisions
    ) {
        String normalized = aiClassification == null ? "CLARIFICATION_REQUIRED" : aiClassification.trim().toUpperCase();
        if (unlimitedRevisions || revisionLimit == null) {
            return new RequestOverrideResult(normalized, normalized, false, null);
        }
        if ("NORMAL_REVISION".equals(normalized) && revisionsUsed >= revisionLimit) {
            return new RequestOverrideResult(
                    normalized,
                    "REVISION_LIMIT_EXCEEDED",
                    true,
                    "Revision limit reached (" + revisionsUsed + "/" + revisionLimit + "). Backend overrode the AI classification."
            );
        }
        return new RequestOverrideResult(normalized, normalized, false, null);
    }

    public static double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    public enum AdditionalScopeDecision {
        ACCEPT_ADDITIONAL_SCOPE,
        NEGOTIATE_ADDITIONAL_SCOPE,
        DECLINE_ADDITIONAL_SCOPE
    }

    public record RequestOverrideResult(
            String aiClassification,
            String finalClassification,
            boolean overridden,
            String overrideReason
    ) {
    }
}
