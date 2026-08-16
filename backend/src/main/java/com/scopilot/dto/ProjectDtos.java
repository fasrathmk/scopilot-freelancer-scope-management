package com.scopilot.dto;

import com.scopilot.entity.enums.ServiceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ProjectDtos {

    public record CreateProjectRequest(
            @NotBlank String title,
            @NotBlank String clientName,
            @NotNull ServiceType serviceType,
            @NotBlank String originalBrief,
            @NotNull @DecimalMin("0.0") BigDecimal budget,
            @NotNull @FutureOrPresent LocalDate deadline,
            Integer revisionLimit,
            Boolean unlimitedRevisions,
            Integer conceptLimit,
            String expectedDeliverables,
            String notes
    ) {
    }

    public record DecisionRequest(
            @NotBlank String decision
    ) {
    }

    public record CompleteProjectRequest(
            @NotNull @DecimalMin("0.0") Double actualHours
    ) {
    }

    public record AnalyzeRequestBody(
            @NotBlank String message
    ) {
    }

    public record AcceptScopeChangeRequest(
            @NotNull Long clientRequestId,
            BigDecimal additionalBudget,
            LocalDate newDeadline,
            Integer additionalRevisions
    ) {
    }

    public record CancelProjectRequest(
            String reason
    ) {
    }
}
