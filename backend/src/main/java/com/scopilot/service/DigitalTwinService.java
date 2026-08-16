package com.scopilot.service;

import com.scopilot.dto.DigitalTwinDtos.ActiveProjectSnapshotDto;
import com.scopilot.dto.DigitalTwinDtos.CompletedProjectSnapshotDto;
import com.scopilot.dto.DigitalTwinDtos.DigitalTwinDto;
import com.scopilot.dto.DigitalTwinDtos.SkillSnapshotDto;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.FreelancerSkill;
import com.scopilot.entity.Project;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;
import com.scopilot.entity.enums.SkillLevel;
import com.scopilot.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class DigitalTwinService {

    private final CurrentUserService currentUserService;
    private final ProjectRepository projectRepository;

    public DigitalTwinService(CurrentUserService currentUserService, ProjectRepository projectRepository) {
        this.currentUserService = currentUserService;
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public Freelancer requireDefaultFreelancer() {
        return currentUserService.requireFreelancer();
    }

    @Transactional(readOnly = true)
    public DigitalTwinDto snapshot() {
        Freelancer freelancer = requireDefaultFreelancer();
        return snapshot(freelancer, null);
    }

    @Transactional(readOnly = true)
    public DigitalTwinDto snapshot(Freelancer freelancer, Long excludeProjectId) {
        List<Project> projects = projectRepository.findByFreelancerIdAndDeletedAtIsNullOrderByCreatedAtDesc(freelancer.getId());
        List<Project> active = projects.stream()
                .filter(Project::countsTowardWorkload)
                .filter(p -> excludeProjectId == null || !p.getId().equals(excludeProjectId))
                .toList();
        List<Project> completed = projects.stream()
                .filter(p -> !p.isDeleted() && p.getProjectStatus() == ProjectStatus.COMPLETED)
                .toList();

        double committed = committedHours(active);
        double available = freelancer.getAvailableHoursPerWeek();
        double workload = FeasibilityCalculator.workloadPercent(committed, available);
        double factor = historicalAdjustmentFactor(completed, null);

        String historyNote = factor == 1.0
                ? "No historical adjustment yet. Future estimates will learn from completed projects."
                : "Similar completed projects ran about " + Math.round((factor - 1) * 100)
                + "% " + (factor > 1 ? "over" : "under") + " estimate. New estimates are adjusted by ×" + factor + ".";

        return new DigitalTwinDto(
                freelancer.getName(),
                available,
                FeasibilityCalculator.round(committed),
                FeasibilityCalculator.round(Math.max(0, available - committed)),
                workload,
                freelancer.getSkills().stream()
                        .map(skill -> new SkillSnapshotDto(skill.getSkillName(), skill.getLevel()))
                        .toList(),
                active.stream().map(this::toActive).toList(),
                active.stream()
                        .sorted(Comparator.comparing(Project::getDeadline))
                        .map(this::toActive)
                        .toList(),
                completed.stream().map(this::toCompleted).toList(),
                factor,
                historyNote
        );
    }

    public double committedHours(Freelancer freelancer) {
        List<Project> active = projectRepository.findByFreelancerIdAndProjectStatusAndDeletedAtIsNull(
                freelancer.getId(), ProjectStatus.ACTIVE);
        return committedHours(active);
    }

    public double committedHours(List<Project> activeProjects) {
        return activeProjects.stream()
                .mapToDouble(p -> p.getEstimatedHours() == null ? 0 : p.getEstimatedHours())
                .sum();
    }

    public SkillLevel matchingSkill(Freelancer freelancer, ServiceType serviceType) {
        String expected = skillNameFor(serviceType);
        Optional<FreelancerSkill> exact = freelancer.getSkills().stream()
                .filter(s -> s.getSkillName().equalsIgnoreCase(expected))
                .findFirst();
        if (exact.isPresent()) {
            return exact.get().getLevel();
        }
        return freelancer.getSkills().stream()
                .filter(s -> s.getSkillName().toLowerCase(Locale.ROOT).contains(expected.toLowerCase(Locale.ROOT))
                        || expected.toLowerCase(Locale.ROOT).contains(s.getSkillName().toLowerCase(Locale.ROOT)))
                .map(FreelancerSkill::getLevel)
                .findFirst()
                .orElse(null);
    }

    public double historicalAdjustmentFactor(Freelancer freelancer, ServiceType serviceType) {
        List<Project> completed = projectRepository.findByFreelancerIdAndProjectStatusAndDeletedAtIsNull(
                freelancer.getId(), ProjectStatus.COMPLETED);
        return historicalAdjustmentFactor(completed, serviceType);
    }

    public double historicalAdjustmentFactor(List<Project> completed, ServiceType serviceType) {
        List<Project> relevant = completed.stream()
                .filter(p -> p.getEstimatedHours() != null && p.getEstimatedHours() > 0 && p.getActualHours() != null)
                .filter(p -> serviceType == null || p.getServiceType() == serviceType)
                .toList();
        if (relevant.size() < 2) {
            relevant = completed.stream()
                    .filter(p -> p.getEstimatedHours() != null && p.getEstimatedHours() > 0 && p.getActualHours() != null)
                    .toList();
        }
        if (relevant.size() < 2) {
            return 1.0;
        }
        double avg = relevant.stream()
                .mapToDouble(p -> p.getActualHours() / p.getEstimatedHours())
                .average()
                .orElse(1.0);
        return Math.max(0.8, Math.min(1.5, FeasibilityCalculator.round(avg)));
    }

    public double applyHistory(double rawEstimate, double factor) {
        return FeasibilityCalculator.round(Math.max(0.5, rawEstimate * factor));
    }

    public static String skillNameFor(ServiceType serviceType) {
        if (serviceType == null) {
            return "Other";
        }
        return switch (serviceType) {
            case LOGO_DESIGN -> "Logo Design";
            case GRAPHIC_DESIGN -> "Graphic Design";
            case WEB_DEVELOPMENT -> "Web Development";
            case UI_UX_DESIGN -> "UI/UX Design";
            case OTHER -> "Other";
        };
    }

    private ActiveProjectSnapshotDto toActive(Project project) {
        return new ActiveProjectSnapshotDto(
                project.getId(),
                project.getTitle(),
                project.getClientName(),
                project.getServiceType(),
                project.getDeadline(),
                project.getEstimatedHours(),
                project.getProjectStatus()
        );
    }

    private CompletedProjectSnapshotDto toCompleted(Project project) {
        Double estimated = project.getEstimatedHours();
        Double actual = project.getActualHours();
        Double difference = (estimated != null && actual != null)
                ? FeasibilityCalculator.round(actual - estimated)
                : null;
        return new CompletedProjectSnapshotDto(
                project.getId(),
                project.getTitle(),
                project.getServiceType(),
                estimated,
                actual,
                difference
        );
    }
}
