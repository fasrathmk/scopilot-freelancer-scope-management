package com.scopilot.service;

import com.scopilot.dto.AnalysisDtos.BriefAnalysisResponse;
import com.scopilot.dto.ScopeDtos.ScopeDnaDto;
import com.scopilot.dto.ScopeDtos.ScopeItemDto;
import com.scopilot.dto.ScopeDtos.ScopeVersionDto;
import com.scopilot.entity.ClientRequest;
import com.scopilot.entity.Project;
import com.scopilot.entity.ScopeItem;
import com.scopilot.entity.ScopeVersion;
import com.scopilot.entity.enums.ScopeItemType;
import com.scopilot.exception.ResourceNotFoundException;
import com.scopilot.repository.ScopeVersionRepository;
import com.scopilot.util.JsonUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ScopeDNAService {

    private final ScopeVersionRepository scopeVersionRepository;

    public ScopeDNAService(ScopeVersionRepository scopeVersionRepository) {
        this.scopeVersionRepository = scopeVersionRepository;
    }

    @Transactional
    public ScopeVersion createInitialScope(Project project, BriefAnalysisResponse brief) {
        var existing = scopeVersionRepository.findTopByProjectIdOrderByVersionNumberDesc(project.getId());
        if (existing.isPresent()) {
            return existing.get();
        }
        ScopeVersion version = new ScopeVersion();
        version.setProject(project);
        version.setVersionNumber(1);
        version.setBudget(project.getBudget());
        version.setDeadline(project.getDeadline());
        version.setRevisionLimit(project.getRevisionLimit());
        version.setUnlimitedRevisions(project.isUnlimitedRevisions());
        version.setConceptLimit(project.getConceptLimit());
        version.setReasonForChange("Initial agreed scope (ScopeDNA V1)");

        List<String> requirements = brief == null ? List.of() : brief.requirements();
        List<String> deliverables = brief == null ? List.of() : brief.deliverables();
        addItems(version, ScopeItemType.REQUIREMENT, requirements);
        addItems(version, ScopeItemType.DELIVERABLE, deliverables);

        List<String> formats = extractFormats(deliverables, project.getExpectedDeliverables());
        addItems(version, ScopeItemType.FILE_FORMAT, formats);

        if (project.getConceptLimit() != null && project.getConceptLimit() > 0) {
            addItem(version, ScopeItemType.CONCEPT, project.getConceptLimit() + " initial concept(s)");
        }
        if (project.getNotes() != null && !project.getNotes().isBlank()) {
            addItem(version, ScopeItemType.OTHER, "Agreed notes: " + project.getNotes());
        }

        project.getScopeVersions().add(version);
        return scopeVersionRepository.save(version);
    }

    @Transactional
    public ScopeVersion acceptAdditionalScope(
            Project project,
            ClientRequest request,
            BigDecimal additionalBudget,
            LocalDate newDeadline,
            Integer additionalRevisions
    ) {
        ScopeVersion current = currentVersion(project.getId());
        ScopeVersion next = new ScopeVersion();
        next.setProject(project);
        next.setVersionNumber(current.getVersionNumber() + 1);
        next.setBudget(additionalBudget == null ? current.getBudget() : current.getBudget().add(additionalBudget));
        next.setDeadline(newDeadline == null ? current.getDeadline() : newDeadline);
        next.setRevisionLimit(additionalRevisions == null
                ? current.getRevisionLimit()
                : (current.getRevisionLimit() == null ? additionalRevisions : current.getRevisionLimit() + additionalRevisions));
        next.setUnlimitedRevisions(current.isUnlimitedRevisions() && additionalRevisions == null);
        next.setConceptLimit(current.getConceptLimit());
        next.setRelatedClientRequestId(request.getId());
        next.setReasonForChange("Additional scope accepted from client request: " + shorten(request.getMessage()));

        copyItems(current, next);
        List<String> detected = JsonUtil.toStringList(request.getDetectedScopeItems());
        if (detected.isEmpty()) {
            addItem(next, ScopeItemType.DELIVERABLE, "Additional work: " + shorten(request.getMessage()));
        } else {
            for (String item : detected) {
                addItem(next, ScopeItemType.DELIVERABLE, item);
            }
        }

        if (additionalBudget != null) {
            project.setBudget(next.getBudget());
        }
        if (newDeadline != null) {
            project.setDeadline(next.getDeadline());
        }
        project.setRevisionLimit(next.getRevisionLimit());
        project.setUnlimitedRevisions(next.isUnlimitedRevisions());
        if (request.getEstimatedAdditionalHours() != null) {
            double currentHours = project.getEstimatedHours() == null ? 0 : project.getEstimatedHours();
            project.setEstimatedHours(FeasibilityCalculator.round(currentHours + request.getEstimatedAdditionalHours()));
        }

        project.getScopeVersions().add(next);
        return scopeVersionRepository.save(next);
    }

    @Transactional(readOnly = true)
    public ScopeDnaDto toDto(Project project) {
        List<ScopeVersion> versions = scopeVersionRepository.findByProjectIdOrderByVersionNumberAsc(project.getId());
        if (versions.isEmpty()) {
            return new ScopeDnaDto(project.getId(), project.getTitle(), project.getProjectStatus(), null, List.of());
        }
        List<ScopeVersionDto> history = new ArrayList<>();
        for (int i = 0; i < versions.size(); i++) {
            ScopeVersion previous = i == 0 ? null : versions.get(i - 1);
            history.add(toVersionDto(versions.get(i), previous));
        }
        return new ScopeDnaDto(project.getId(), project.getTitle(), project.getProjectStatus(), history.get(history.size() - 1), history);
    }

    public ScopeVersion currentVersion(Long projectId) {
        return scopeVersionRepository.findTopByProjectIdOrderByVersionNumberDesc(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("ScopeDNA has not been created for this project"));
    }

    public String describe(ScopeVersion version) {
        StringBuilder builder = new StringBuilder();
        builder.append("ScopeDNA V").append(version.getVersionNumber()).append('\n');
        builder.append("Budget: ").append(version.getBudget()).append('\n');
        builder.append("Deadline: ").append(version.getDeadline()).append('\n');
        builder.append("Revision limit: ").append(version.isUnlimitedRevisions() ? "Unlimited" : version.getRevisionLimit()).append('\n');
        if (version.getConceptLimit() != null) {
            builder.append("Concept limit: ").append(version.getConceptLimit()).append('\n');
        }
        for (ScopeItemType type : ScopeItemType.values()) {
            List<String> items = version.getItems().stream()
                    .filter(item -> item.getItemType() == type)
                    .map(ScopeItem::getDescription)
                    .toList();
            if (!items.isEmpty()) {
                builder.append(type.name()).append(":\n");
                items.forEach(item -> builder.append("- ").append(item).append('\n'));
            }
        }
        return builder.toString();
    }

    private ScopeVersionDto toVersionDto(ScopeVersion version, ScopeVersion previous) {
        List<String> currentDescriptions = descriptions(version);
        List<String> previousDescriptions = previous == null ? List.of() : descriptions(previous);
        Set<String> previousSet = Set.copyOf(previousDescriptions);
        Set<String> currentSet = Set.copyOf(currentDescriptions);
        List<String> added = currentDescriptions.stream().filter(item -> !previousSet.contains(item)).toList();
        List<String> removed = previousDescriptions.stream().filter(item -> !currentSet.contains(item)).toList();
        return new ScopeVersionDto(
                version.getId(),
                version.getVersionNumber(),
                "ScopeDNA V" + version.getVersionNumber(),
                version.getBudget(),
                version.getDeadline(),
                version.getRevisionLimit(),
                version.isUnlimitedRevisions(),
                version.getConceptLimit(),
                version.getCreatedAt(),
                version.getReasonForChange(),
                version.getRelatedClientRequestId(),
                version.getItems().stream()
                        .map(item -> new ScopeItemDto(item.getId(), item.getItemType(), item.getDescription()))
                        .toList(),
                added,
                removed
        );
    }

    private List<String> descriptions(ScopeVersion version) {
        return version.getItems().stream()
                .map(item -> item.getItemType() + ": " + item.getDescription())
                .toList();
    }

    private void copyItems(ScopeVersion from, ScopeVersion to) {
        for (ScopeItem item : from.getItems()) {
            addItem(to, item.getItemType(), item.getDescription());
        }
    }

    private void addItems(ScopeVersion version, ScopeItemType type, List<String> descriptions) {
        if (descriptions == null) {
            return;
        }
        descriptions.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .forEach(value -> addItem(version, type, value));
    }

    private void addItem(ScopeVersion version, ScopeItemType type, String description) {
        ScopeItem item = new ScopeItem();
        item.setScopeVersion(version);
        item.setItemType(type);
        item.setDescription(description);
        version.getItems().add(item);
    }

    private List<String> extractFormats(List<String> deliverables, String expectedDeliverables) {
        List<String> known = List.of("PNG", "JPG", "JPEG", "SVG", "PDF", "AI", "EPS", "WEBP");
        List<String> found = new ArrayList<>();
        String haystack = String.join(" ", deliverables == null ? List.of() : deliverables)
                + " "
                + (expectedDeliverables == null ? "" : expectedDeliverables);
        String upper = haystack.toUpperCase(Locale.ROOT);
        for (String format : known) {
            if (upper.contains(format)) {
                found.add(format.equals("JPEG") ? "JPG" : format);
            }
        }
        return found.stream().distinct().collect(Collectors.toList());
    }

    private String shorten(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > 140 ? trimmed.substring(0, 140) + "…" : trimmed;
    }
}
