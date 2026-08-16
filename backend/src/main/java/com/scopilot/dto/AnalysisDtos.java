package com.scopilot.dto;

import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class AnalysisDtos {

    public record BriefAnalysisResponse(
            List<String> requirements,
            List<String> deliverables,
            List<String> missingInformation,
            Complexity complexity,
            Double estimatedHours,
            Double adjustedEstimatedHours,
            Double historicalAdjustmentFactor,
            BudgetAssessment budgetAssessment,
            DeadlineAssessment deadlineAssessment,
            String summary,
            boolean aiUsed,
            String warning
    ) {
    }

    public record FeasibilityResponse(
            int score,
            FeasibilityRecommendation recommendation,
            double currentWorkload,
            double projectedWorkload,
            double estimatedHours,
            double committedHours,
            double availableHoursPerWeek,
            List<String> risks,
            List<String> suggestions,
            List<String> reasons
    ) {
    }

    public record AnalyzeProjectResponse(
            Long projectId,
            ProjectStatus projectStatus,
            BriefAnalysisResponse brief,
            FeasibilityResponse feasibility
    ) {
    }

    public record ProjectDetailDto(
            Long id,
            String title,
            String clientName,
            ServiceType serviceType,
            String originalBrief,
            BigDecimal budget,
            LocalDate deadline,
            Double estimatedHours,
            Double actualHours,
            Complexity complexity,
            ProjectStatus projectStatus,
            Integer feasibilityScore,
            FeasibilityRecommendation feasibilityRecommendation,
            BudgetAssessment budgetAssessment,
            DeadlineAssessment deadlineAssessment,
            Integer revisionLimit,
            boolean unlimitedRevisions,
            Integer revisionsUsed,
            Integer conceptLimit,
            String expectedDeliverables,
            String notes,
            Instant createdAt,
            Instant acceptedAt,
            Instant completedAt,
            Instant cancelledAt,
            String cancellationReason,
            Double currentWorkloadImpact,
            BriefAnalysisResponse latestBrief,
            FeasibilityResponse latestFeasibility,
            ScopeDtos.ScopeDnaDto currentScope,
            List<RequestDtos.ClientRequestDto> requestHistory
    ) {
    }
}
