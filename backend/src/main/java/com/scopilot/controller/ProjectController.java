package com.scopilot.controller;

import com.scopilot.dto.AnalysisDtos.AnalyzeProjectResponse;
import com.scopilot.dto.AnalysisDtos.ProjectDetailDto;
import com.scopilot.dto.DashboardDtos.ProjectSummaryDto;
import com.scopilot.dto.ProjectDtos.AcceptScopeChangeRequest;
import com.scopilot.dto.ProjectDtos.AnalyzeRequestBody;
import com.scopilot.dto.ProjectDtos.CancelProjectRequest;
import com.scopilot.dto.ProjectDtos.CompleteProjectRequest;
import com.scopilot.dto.ProjectDtos.CreateProjectRequest;
import com.scopilot.dto.ProjectDtos.DecisionRequest;
import com.scopilot.dto.RequestDtos.RequestAnalysisResponse;
import com.scopilot.dto.ScopeDtos.ScopeDnaDto;
import com.scopilot.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectSummaryDto> list() {
        return projectService.list();
    }

    @GetMapping("/{id}")
    public ProjectDetailDto get(@PathVariable Long id) {
        return projectService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectSummaryDto create(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.create(request);
    }

    @PostMapping("/{id}/analyze")
    public AnalyzeProjectResponse analyze(@PathVariable Long id) {
        return projectService.analyze(id);
    }

    @PostMapping("/{id}/decision")
    public ProjectDetailDto decision(@PathVariable Long id, @Valid @RequestBody DecisionRequest request) {
        return projectService.decide(id, request);
    }

    @GetMapping("/{id}/scope")
    public ScopeDnaDto scope(@PathVariable Long id) {
        return projectService.scope(id);
    }

    @GetMapping("/{id}/scope/history")
    public ScopeDnaDto scopeHistory(@PathVariable Long id) {
        return projectService.scope(id);
    }

    @PostMapping("/{id}/requests/analyze")
    public RequestAnalysisResponse analyzeRequest(
            @PathVariable Long id,
            @Valid @RequestBody AnalyzeRequestBody request
    ) {
        return projectService.analyzeRequest(id, request.message());
    }

    @PostMapping("/{id}/scope/accept-change")
    public ScopeDnaDto acceptChange(
            @PathVariable Long id,
            @Valid @RequestBody AcceptScopeChangeRequest request
    ) {
        return projectService.acceptScopeChange(id, request);
    }

    @PostMapping("/{id}/complete")
    public ProjectDetailDto complete(
            @PathVariable Long id,
            @Valid @RequestBody CompleteProjectRequest request
    ) {
        return projectService.complete(id, request);
    }

    @PostMapping("/{id}/cancel")
    public ProjectDetailDto cancel(
            @PathVariable Long id,
            @RequestBody(required = false) CancelProjectRequest request
    ) {
        return projectService.cancel(id, request == null ? null : request.reason());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }
}
