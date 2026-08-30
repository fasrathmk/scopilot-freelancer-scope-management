package com.scopilot.service;

import com.scopilot.dto.DashboardDtos.AttentionProjectDto;
import com.scopilot.dto.DashboardDtos.DashboardDto;
import com.scopilot.dto.DashboardDtos.UpcomingDeadlineDto;
import com.scopilot.dto.DigitalTwinDtos.DigitalTwinDto;
import com.scopilot.dto.FreelancerDtos.FreelancerDto;
import com.scopilot.dto.FreelancerDtos.FreelancerUpdateRequest;
import com.scopilot.dto.FreelancerDtos.SkillDto;
import com.scopilot.dto.FreelancerDtos.SkillUpdateDto;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.FreelancerSkill;
import com.scopilot.entity.Project;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.repository.FreelancerRepository;
import com.scopilot.repository.ProjectRepository;
import com.scopilot.util.DeadlineDisplay;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class FreelancerService {

    private final FreelancerRepository freelancerRepository;
    private final ProjectRepository projectRepository;
    private final DigitalTwinService digitalTwinService;
    private final ProjectService projectService;

    public FreelancerService(
            FreelancerRepository freelancerRepository,
            ProjectRepository projectRepository,
            DigitalTwinService digitalTwinService,
            ProjectService projectService
    ) {
        this.freelancerRepository = freelancerRepository;
        this.projectRepository = projectRepository;
        this.digitalTwinService = digitalTwinService;
        this.projectService = projectService;
    }

    @Transactional(readOnly = true)
    public FreelancerDto get() {
        return toDto(digitalTwinService.requireDefaultFreelancer());
    }

    @Transactional
    public FreelancerDto update(FreelancerUpdateRequest request) {
        Freelancer freelancer = digitalTwinService.requireDefaultFreelancer();
        freelancer.setName(request.name().trim());
        freelancer.setEmail(request.email().trim());
        freelancer.setAvailableHoursPerWeek(request.availableHoursPerWeek());
        freelancer.getSkills().clear();
        if (request.skills() != null) {
            for (SkillUpdateDto skillDto : request.skills()) {
                if (skillDto.skillName() == null || skillDto.skillName().isBlank()) {
                    throw new com.scopilot.exception.ApiException(
                            org.springframework.http.HttpStatus.BAD_REQUEST, "Skill name cannot be empty");
                }
                FreelancerSkill skill = new FreelancerSkill();
                skill.setFreelancer(freelancer);
                skill.setSkillName(skillDto.skillName().trim());
                skill.setLevel(skillDto.level());
                freelancer.getSkills().add(skill);
            }
        }
        return toDto(freelancerRepository.save(freelancer));
    }

    @Transactional(readOnly = true)
    public DashboardDto dashboard() {
        Freelancer freelancer = digitalTwinService.requireDefaultFreelancer();
        DigitalTwinDto twin = digitalTwinService.snapshot(freelancer, null);
        List<Project> projects = projectRepository.findByFreelancerIdAndDeletedAtIsNullOrderByCreatedAtDesc(freelancer.getId());
        List<Project> active = projects.stream()
                .filter(Project::countsTowardWorkload)
                .toList();
        long negotiationCount = projects.stream()
                .filter(p -> p.getProjectStatus() == ProjectStatus.NEGOTIATION)
                .count();

        List<UpcomingDeadlineDto> deadlines = active.stream()
                .sorted(Comparator.comparing(Project::getDeadline, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(5)
                .map(p -> new UpcomingDeadlineDto(p.getId(), p.getTitle(), p.getClientName(), p.getDeadline(), p.getProjectStatus()))
                .toList();

        List<AttentionProjectDto> attention = new ArrayList<>();
        for (Project project : active) {
            if (project.getDeadline() != null && DeadlineDisplay.daysUntil(project.getDeadline()) <= 3) {
                attention.add(new AttentionProjectDto(
                        project.getId(),
                        project.getTitle(),
                        DeadlineDisplay.attentionReason(project.getDeadline())
                ));
            }
            if (!project.isUnlimitedRevisions() && project.getRevisionLimit() != null && project.getRevisionsUsed() != null
                    && project.getRevisionsUsed() >= project.getRevisionLimit()) {
                attention.add(new AttentionProjectDto(project.getId(), project.getTitle(), "Revision limit reached"));
            }
        }
        projects.stream()
                .filter(p -> p.getProjectStatus() == ProjectStatus.NEGOTIATION)
                .forEach(p -> attention.add(new AttentionProjectDto(p.getId(), p.getTitle(), "Waiting on negotiation")));
        projects.stream()
                .filter(p -> p.getProjectStatus() == ProjectStatus.ANALYZED)
                .forEach(p -> attention.add(new AttentionProjectDto(p.getId(), p.getTitle(), "Needs an accept / negotiate / reject decision")));

        return new DashboardDto(
                freelancer.getName(),
                twin.workloadPercent(),
                twin.availableHoursPerWeek(),
                twin.committedHours(),
                twin.freeCapacity(),
                active.size(),
                negotiationCount,
                active.stream().map(projectService::toSummary).toList(),
                deadlines,
                attention
        );
    }

    @Transactional(readOnly = true)
    public DigitalTwinDto digitalTwin() {
        return digitalTwinService.snapshot();
    }

    private FreelancerDto toDto(Freelancer freelancer) {
        return new FreelancerDto(
                freelancer.getId(),
                freelancer.getName(),
                freelancer.getEmail(),
                freelancer.getAvailableHoursPerWeek(),
                freelancer.getCreatedAt(),
                freelancer.getSkills().stream()
                        .map(skill -> new SkillDto(skill.getId(), skill.getSkillName(), skill.getLevel()))
                        .toList()
        );
    }
}
