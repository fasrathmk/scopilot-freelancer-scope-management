package com.scopilot.service;

import com.scopilot.dto.AnalysisDtos.AnalyzeProjectResponse;
import com.scopilot.dto.AnalysisDtos.BriefAnalysisResponse;
import com.scopilot.dto.AnalysisDtos.FeasibilityResponse;
import com.scopilot.dto.AnalysisDtos.ProjectDetailDto;
import com.scopilot.dto.DashboardDtos.ProjectSummaryDto;
import com.scopilot.dto.ProjectDtos.AcceptScopeChangeRequest;
import com.scopilot.dto.ProjectDtos.CompleteProjectRequest;
import com.scopilot.dto.ProjectDtos.CreateProjectRequest;
import com.scopilot.dto.ProjectDtos.DecisionRequest;
import com.scopilot.dto.RequestDtos.RequestAnalysisResponse;
import com.scopilot.dto.ScopeDtos.ScopeDnaDto;
import com.scopilot.entity.AnalysisResult;
import com.scopilot.entity.ClientRequest;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.Project;
import com.scopilot.entity.enums.AnalysisType;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.exception.ApiException;
import com.scopilot.exception.ResourceNotFoundException;
import com.scopilot.repository.AnalysisResultRepository;
import com.scopilot.repository.ClientRequestRepository;
import com.scopilot.repository.ProjectRepository;
import com.scopilot.util.JsonUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final AnalysisResultRepository analysisResultRepository;
    private final ClientRequestRepository clientRequestRepository;
    private final DigitalTwinService digitalTwinService;
    private final BriefAnalysisService briefAnalysisService;
    private final ScopeDNAService scopeDNAService;
    private final ClientRequestAnalysisService clientRequestAnalysisService;

    public ProjectService(
            ProjectRepository projectRepository,
            AnalysisResultRepository analysisResultRepository,
            ClientRequestRepository clientRequestRepository,
            DigitalTwinService digitalTwinService,
            BriefAnalysisService briefAnalysisService,
            ScopeDNAService scopeDNAService,
            ClientRequestAnalysisService clientRequestAnalysisService
    ) {
        this.projectRepository = projectRepository;
        this.analysisResultRepository = analysisResultRepository;
        this.clientRequestRepository = clientRequestRepository;
        this.digitalTwinService = digitalTwinService;
        this.briefAnalysisService = briefAnalysisService;
        this.scopeDNAService = scopeDNAService;
        this.clientRequestAnalysisService = clientRequestAnalysisService;
    }

    @Transactional
    public ProjectSummaryDto create(CreateProjectRequest request) {
        Freelancer freelancer = digitalTwinService.requireDefaultFreelancer();
        Project project = new Project();
        project.setFreelancer(freelancer);
        project.setTitle(request.title().trim());
        project.setClientName(request.clientName().trim());
        project.setServiceType(request.serviceType());
        project.setOriginalBrief(request.originalBrief().trim());
        project.setBudget(request.budget());
        project.setDeadline(request.deadline());
        boolean unlimited = Boolean.TRUE.equals(request.unlimitedRevisions());
        if (unlimited) {
            project.setUnlimitedRevisions(true);
            project.setRevisionLimit(null);
        } else {
            Integer limit = request.revisionLimit() == null ? 3 : request.revisionLimit();
            if (limit < 1 || limit > 10) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Allowed revisions must be 1–10 or Unlimited");
            }
            project.setUnlimitedRevisions(false);
            project.setRevisionLimit(limit);
        }
        project.setConceptLimit(request.conceptLimit() == null ? 2 : request.conceptLimit());
        project.setExpectedDeliverables(request.expectedDeliverables());
        project.setNotes(request.notes());
        project.setProjectStatus(ProjectStatus.DRAFT);
        return toSummary(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryDto> list() {
        Freelancer freelancer = digitalTwinService.requireDefaultFreelancer();
        return projectRepository.findByFreelancerIdAndDeletedAtIsNullOrderByCreatedAtDesc(freelancer.getId()).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectDetailDto get(Long id) {
        Project project = requireProject(id);
        Freelancer freelancer = project.getFreelancer();
        double committed = digitalTwinService.committedHours(freelancer);
        double impact = project.getProjectStatus() == ProjectStatus.ACTIVE && project.getEstimatedHours() != null
                ? FeasibilityCalculator.workloadPercent(project.getEstimatedHours(), freelancer.getAvailableHoursPerWeek())
                : FeasibilityCalculator.workloadPercent(committed, freelancer.getAvailableHoursPerWeek());

        BriefAnalysisResponse brief = analysisResultRepository
                .findTopByProjectIdAndAnalysisTypeOrderByCreatedAtDesc(id, AnalysisType.BRIEF)
                .map(this::toBrief)
                .orElse(null);
        FeasibilityResponse feasibility = analysisResultRepository
                .findTopByProjectIdAndAnalysisTypeOrderByCreatedAtDesc(id, AnalysisType.FEASIBILITY)
                .map(this::toFeasibility)
                .orElse(null);

        return new ProjectDetailDto(
                project.getId(),
                project.getTitle(),
                project.getClientName(),
                project.getServiceType(),
                project.getOriginalBrief(),
                project.getBudget(),
                project.getDeadline(),
                project.getEstimatedHours(),
                project.getActualHours(),
                project.getComplexity(),
                project.getProjectStatus(),
                project.getFeasibilityScore(),
                project.getFeasibilityRecommendation(),
                project.getBudgetAssessment(),
                project.getDeadlineAssessment(),
                project.getRevisionLimit(),
                project.isUnlimitedRevisions(),
                project.getRevisionsUsed(),
                project.getConceptLimit(),
                project.getExpectedDeliverables(),
                project.getNotes(),
                project.getCreatedAt(),
                project.getAcceptedAt(),
                project.getCompletedAt(),
                project.getCancelledAt(),
                project.getCancellationReason(),
                impact,
                brief,
                feasibility,
                scopeDNAService.toDto(project),
                clientRequestRepository.findByProjectIdOrderByCreatedAtAsc(id).stream()
                        .map(clientRequestAnalysisService::toDto)
                        .toList()
        );
    }

    @Transactional
    public AnalyzeProjectResponse analyze(Long id) {
        Project project = requireProject(id);
        if (project.getProjectStatus() == ProjectStatus.ACTIVE || project.getProjectStatus() == ProjectStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An active or completed project cannot be re-analyzed as a new brief");
        }
        Freelancer freelancer = project.getFreelancer();
        freelancer.getSkills().size();
        BriefAnalysisResponse brief = briefAnalysisService.analyzeAndStore(project, freelancer);
        FeasibilityResponse feasibility = briefAnalysisService.evaluateFeasibility(project, freelancer);
        project.setProjectStatus(ProjectStatus.ANALYZED);
        projectRepository.save(project);
        return new AnalyzeProjectResponse(project.getId(), project.getProjectStatus(), brief, feasibility);
    }

    @Transactional
    public ProjectDetailDto decide(Long id, DecisionRequest request) {
        Project project = requireProject(id);
        if (project.getProjectStatus() != ProjectStatus.ANALYZED && project.getProjectStatus() != ProjectStatus.NEGOTIATION) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A decision can only be recorded after the brief has been analyzed");
        }
        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        switch (decision) {
            case "ACCEPT" -> {
                BriefAnalysisResponse brief = analysisResultRepository
                        .findTopByProjectIdAndAnalysisTypeOrderByCreatedAtDesc(id, AnalysisType.BRIEF)
                        .map(this::toBrief)
                        .orElse(null);
                scopeDNAService.createInitialScope(project, brief);
                project.setProjectStatus(ProjectStatus.ACTIVE);
                if (project.getAcceptedAt() == null) {
                    project.setAcceptedAt(Instant.now());
                }
            }
            case "NEGOTIATE" -> project.setProjectStatus(ProjectStatus.NEGOTIATION);
            case "REJECT" -> project.setProjectStatus(ProjectStatus.REJECTED);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Decision must be ACCEPT, NEGOTIATE, or REJECT");
        }
        projectRepository.save(project);
        return get(id);
    }

    @Transactional(readOnly = true)
    public ScopeDnaDto scope(Long id) {
        return scopeDNAService.toDto(requireProject(id));
    }

    @Transactional
    public RequestAnalysisResponse analyzeRequest(Long id, String message) {
        Project project = requireProject(id);
        Freelancer freelancer = project.getFreelancer();
        freelancer.getSkills().size();
        return clientRequestAnalysisService.analyze(project, freelancer, message);
    }

    @Transactional
    public ScopeDnaDto acceptScopeChange(Long id, AcceptScopeChangeRequest request) {
        Project project = requireProject(id);
        ClientRequest clientRequest = clientRequestRepository.findById(request.clientRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Client request not found"));
        if (!clientRequest.getProject().getId().equals(project.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "That client request does not belong to this project");
        }
        if (clientRequest.getFinalClassification() != com.scopilot.entity.enums.RequestClassification.NEW_SCOPE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only NEW_SCOPE requests can be accepted as additional scope");
        }
        scopeDNAService.acceptAdditionalScope(
                project,
                clientRequest,
                request.additionalBudget(),
                request.newDeadline(),
                request.additionalRevisions()
        );
        projectRepository.save(project);
        return scopeDNAService.toDto(project);
    }

    @Transactional
    public ProjectDetailDto complete(Long id, CompleteProjectRequest request) {
        Project project = requireProject(id);
        if (project.getProjectStatus() != ProjectStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only active projects can be completed");
        }
        if (project.isDeleted()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Deleted projects cannot be completed");
        }
        project.setActualHours(request.actualHours());
        project.setProjectStatus(ProjectStatus.COMPLETED);
        project.setCompletedAt(Instant.now());
        projectRepository.save(project);
        return get(id);
    }

    @Transactional
    public ProjectDetailDto cancel(Long id, String reason) {
        Project project = requireProject(id);
        if (project.getProjectStatus() != ProjectStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only active projects can be cancelled");
        }
        project.setProjectStatus(ProjectStatus.CANCELLED);
        project.setCancelledAt(Instant.now());
        if (reason != null && !reason.isBlank()) {
            project.setCancellationReason(reason.trim());
        }
        projectRepository.save(project);
        return get(id);
    }

    @Transactional
    public void delete(Long id) {
        Project project = requireProject(id);
        project.setDeletedAt(Instant.now());
        projectRepository.save(project);
    }

    public ProjectSummaryDto toSummary(Project project) {
        return new ProjectSummaryDto(
                project.getId(),
                project.getTitle(),
                project.getClientName(),
                project.getServiceType(),
                project.getProjectStatus(),
                project.getBudget(),
                project.getDeadline(),
                project.getEstimatedHours(),
                project.getFeasibilityScore(),
                project.getRevisionLimit(),
                project.isUnlimitedRevisions(),
                project.getRevisionsUsed()
        );
    }

    private Project requireProject(Long id) {
        Freelancer freelancer = digitalTwinService.requireDefaultFreelancer();
        return projectRepository.findByIdAndFreelancerIdAndDeletedAtIsNull(id, freelancer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private BriefAnalysisResponse toBrief(AnalysisResult result) {
        return new BriefAnalysisResponse(
                JsonUtil.toStringList(result.getRequirementsJson()),
                JsonUtil.toStringList(result.getDeliverablesJson()),
                JsonUtil.toStringList(result.getMissingInformationJson()),
                result.getComplexity(),
                result.getEstimatedHours(),
                result.getEstimatedHours(),
                1.0,
                result.getBudgetAssessment(),
                result.getDeadlineAssessment(),
                result.getSummary(),
                Boolean.TRUE.equals(result.getAiUsed()),
                result.getWarning()
        );
    }

    private FeasibilityResponse toFeasibility(AnalysisResult result) {
        return new FeasibilityResponse(
                result.getFeasibilityScore() == null ? 0 : result.getFeasibilityScore(),
                result.getRecommendation() == null ? FeasibilityRecommendation.NEGOTIATE : result.getRecommendation(),
                result.getCurrentWorkload() == null ? 0 : result.getCurrentWorkload(),
                result.getProjectedWorkload() == null ? 0 : result.getProjectedWorkload(),
                result.getEstimatedHours() == null ? 0 : result.getEstimatedHours(),
                0,
                0,
                JsonUtil.toStringList(result.getRisksJson()),
                JsonUtil.toStringList(result.getSuggestionsJson()),
                result.getSummary() == null ? List.of() : List.of(result.getSummary())
        );
    }
}
