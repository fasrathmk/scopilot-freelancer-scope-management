package com.scopilot.dto;

import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DashboardDtos {

    public record UpcomingDeadlineDto(
            Long projectId,
            String title,
            String clientName,
            LocalDate deadline,
            ProjectStatus status
    ) {
    }

    public record AttentionProjectDto(
            Long projectId,
            String title,
            String reason
    ) {
    }

    public record DashboardDto(
            String freelancerName,
            Double currentWorkload,
            Double availableHoursPerWeek,
            Double committedHours,
            Double freeHours,
            long activeProjectCount,
            long negotiationCount,
            List<ProjectSummaryDto> activeProjects,
            List<UpcomingDeadlineDto> upcomingDeadlines,
            List<AttentionProjectDto> needingAttention
    ) {
    }

    public record ProjectSummaryDto(
            Long id,
            String title,
            String clientName,
            ServiceType serviceType,
            ProjectStatus projectStatus,
            BigDecimal budget,
            LocalDate deadline,
            Double estimatedHours,
            Integer feasibilityScore,
            Integer revisionLimit,
            boolean unlimitedRevisions,
            Integer revisionsUsed
    ) {
    }
}
