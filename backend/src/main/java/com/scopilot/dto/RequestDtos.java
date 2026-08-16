package com.scopilot.dto;

import com.scopilot.entity.enums.AdditionalScopeRecommendation;
import com.scopilot.entity.enums.RequestClassification;

import java.time.Instant;
import java.util.List;

public class RequestDtos {

    public record AdditionalScopeImpactDto(
            Double additionalHours,
            Double currentWorkload,
            Double projectedWorkload,
            String deadlineRisk,
            AdditionalScopeRecommendation recommendation,
            List<String> risks,
            List<String> suggestions,
            String suggestedAction
    ) {
    }

    public record ClientRequestDto(
            Long id,
            String message,
            RequestClassification aiClassification,
            RequestClassification finalClassification,
            String explanation,
            List<String> detectedScopeItems,
            Integer revisionNumber,
            Double estimatedAdditionalHours,
            AdditionalScopeRecommendation additionalScopeRecommendation,
            Double currentWorkload,
            Double projectedWorkload,
            List<String> risks,
            List<String> suggestions,
            String suggestedReply,
            String suggestedAction,
            Instant createdAt
    ) {
    }

    public record RequestAnalysisResponse(
            ClientRequestDto request,
            Integer revisionLimit,
            boolean unlimitedRevisions,
            Integer revisionsUsed,
            AdditionalScopeImpactDto additionalScope,
            String suggestedReply
    ) {
    }
}
