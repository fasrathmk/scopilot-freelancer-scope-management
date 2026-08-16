package com.scopilot.dto;

import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;
import com.scopilot.entity.enums.SkillLevel;

import java.time.LocalDate;
import java.util.List;

public class DigitalTwinDtos {

    public record SkillSnapshotDto(String skillName, SkillLevel level) {
    }

    public record ActiveProjectSnapshotDto(
            Long id,
            String title,
            String clientName,
            ServiceType serviceType,
            LocalDate deadline,
            Double estimatedHours,
            ProjectStatus status
    ) {
    }

    public record CompletedProjectSnapshotDto(
            Long id,
            String title,
            ServiceType serviceType,
            Double estimatedHours,
            Double actualHours,
            Double difference
    ) {
    }

    public record DigitalTwinDto(
            String freelancerName,
            Double availableHoursPerWeek,
            Double committedHours,
            Double freeCapacity,
            Double workloadPercent,
            List<SkillSnapshotDto> skills,
            List<ActiveProjectSnapshotDto> activeProjects,
            List<ActiveProjectSnapshotDto> upcomingDeadlines,
            List<CompletedProjectSnapshotDto> completedHistory,
            Double historicalAdjustmentFactor,
            String historyNote
    ) {
    }
}
