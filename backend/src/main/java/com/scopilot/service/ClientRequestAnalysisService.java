package com.scopilot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.scopilot.dto.RequestDtos.AdditionalScopeImpactDto;
import com.scopilot.dto.RequestDtos.ClientRequestDto;
import com.scopilot.dto.RequestDtos.RequestAnalysisResponse;
import com.scopilot.entity.AnalysisResult;
import com.scopilot.entity.ClientRequest;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.Project;
import com.scopilot.entity.ScopeVersion;
import com.scopilot.entity.enums.AdditionalScopeRecommendation;
import com.scopilot.entity.enums.AnalysisType;
import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.RequestClassification;
import com.scopilot.entity.enums.SkillLevel;
import com.scopilot.exception.ApiException;
import com.scopilot.repository.AnalysisResultRepository;
import com.scopilot.repository.ClientRequestRepository;
import com.scopilot.service.ai.GeminiService;
import com.scopilot.util.JsonUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ClientRequestAnalysisService {

    private static final String SYSTEM = """
            You classify a freelance client change request against the agreed ScopeDNA.
            Return JSON only:
            {
              "classification": "NORMAL_REVISION" | "NEW_SCOPE" | "REVISION_LIMIT_EXCEEDED" | "CLARIFICATION_REQUIRED",
              "explanation": "string",
              "detectedScopeItems": ["string"],
              "whatChanged": "string",
              "existedInScope": true,
              "estimatedAdditionalHours": number
            }
            Rules:
            - NORMAL_REVISION: small adjustments to existing agreed deliverables (size, color, font, spacing).
            - NEW_SCOPE: extra deliverables, extra concepts beyond the concept limit, or a different product.
            - CLARIFICATION_REQUIRED: vague requests such as "make it better" with no specific change.
            - You may suggest REVISION_LIMIT_EXCEEDED, but the backend will override using actual revision counts.
            - estimatedAdditionalHours should be 0 for normal revisions and clarifications.
            """;

    private final GeminiService geminiService;
    private final ScopeDNAService scopeDNAService;
    private final DigitalTwinService digitalTwinService;
    private final ReplySuggestionService replySuggestionService;
    private final ClientRequestRepository clientRequestRepository;
    private final AnalysisResultRepository analysisResultRepository;

    public ClientRequestAnalysisService(
            GeminiService geminiService,
            ScopeDNAService scopeDNAService,
            DigitalTwinService digitalTwinService,
            ReplySuggestionService replySuggestionService,
            ClientRequestRepository clientRequestRepository,
            AnalysisResultRepository analysisResultRepository
    ) {
        this.geminiService = geminiService;
        this.scopeDNAService = scopeDNAService;
        this.digitalTwinService = digitalTwinService;
        this.replySuggestionService = replySuggestionService;
        this.clientRequestRepository = clientRequestRepository;
        this.analysisResultRepository = analysisResultRepository;
    }

    @Transactional
    public RequestAnalysisResponse analyze(Project project, Freelancer freelancer, String message) {
        if (project.getProjectStatus() != ProjectStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Client requests can only be analyzed for active projects");
        }
        ScopeVersion original = project.getScopeVersions().stream()
                .filter(v -> v.getVersionNumber() == 1)
                .findFirst()
                .orElse(scopeDNAService.currentVersion(project.getId()));
        ScopeVersion current = scopeDNAService.currentVersion(project.getId());

        AiClassification ai = classify(project, original, current, message);
        FeasibilityCalculator.RequestOverrideResult override = FeasibilityCalculator.applyRevisionLimit(
                ai.classification().name(),
                project.getRevisionsUsed(),
                project.getRevisionLimit(),
                project.isUnlimitedRevisions()
        );
        RequestClassification finalClassification = RequestClassification.valueOf(override.finalClassification());
        String explanation = ai.explanation();
        if (override.overridden()) {
            explanation = override.overrideReason() + " " + explanation;
        }

        ClientRequest request = new ClientRequest();
        request.setProject(project);
        request.setMessage(message);
        request.setAiClassification(ai.classification());
        request.setFinalClassification(finalClassification);
        request.setExplanation(explanation);
        request.setDetectedScopeItems(JsonUtil.toJson(ai.detectedScopeItems()));

        AdditionalScopeImpactDto additional = null;
        if (finalClassification == RequestClassification.NORMAL_REVISION) {
            project.setRevisionsUsed(project.getRevisionsUsed() + 1);
            request.setRevisionNumber(project.getRevisionsUsed());
            request.setSuggestedAction("Apply this revision within the current scope.");
        } else if (finalClassification == RequestClassification.NEW_SCOPE) {
            additional = simulateAdditionalScope(project, freelancer, ai.estimatedAdditionalHours());
            request.setEstimatedAdditionalHours(additional.additionalHours());
            request.setAdditionalScopeRecommendation(additional.recommendation());
            request.setCurrentWorkload(additional.currentWorkload());
            request.setProjectedWorkload(additional.projectedWorkload());
            request.setRisksJson(JsonUtil.toJson(additional.risks()));
            request.setSuggestionsJson(JsonUtil.toJson(additional.suggestions()));
            request.setSuggestedAction(additional.suggestedAction());
        } else if (finalClassification == RequestClassification.REVISION_LIMIT_EXCEEDED) {
            request.setSuggestedAction("Treat this as extra paid work, or decline further revisions.");
        } else {
            request.setSuggestedAction("Ask the client to specify the exact change.");
        }

        String reply = replySuggestionService.suggest(finalClassification, message, explanation, project.getTitle());
        request.setSuggestedReply(reply);
        project.getClientRequests().add(request);
        clientRequestRepository.save(request);

        return new RequestAnalysisResponse(
                toDto(request),
                project.getRevisionLimit(),
                project.isUnlimitedRevisions(),
                project.getRevisionsUsed(),
                additional,
                reply
        );
    }

    public AdditionalScopeImpactDto simulateAdditionalScope(Project project, Freelancer freelancer, double extraHoursRaw) {
        double factor = digitalTwinService.historicalAdjustmentFactor(freelancer, project.getServiceType());
        double extraHours = digitalTwinService.applyHistory(Math.max(1, extraHoursRaw), factor);
        double committed = digitalTwinService.committedHours(freelancer);
        double available = freelancer.getAvailableHoursPerWeek();
        SkillLevel skill = digitalTwinService.matchingSkill(freelancer, project.getServiceType());
        Complexity complexity = project.getComplexity() == null ? Complexity.MEDIUM : project.getComplexity();

        int score = FeasibilityCalculator.score(
                committed, extraHours, available, project.getDeadline(), skill, project.getBudget(), complexity);
        FeasibilityCalculator.AdditionalScopeDecision decision = FeasibilityCalculator.additionalScopeDecision(score);
        AdditionalScopeRecommendation recommendation = AdditionalScopeRecommendation.valueOf(decision.name());

        double currentWorkload = FeasibilityCalculator.workloadPercent(committed, available);
        double projectedWorkload = FeasibilityCalculator.workloadPercent(committed + extraHours, available);
        DeadlineAssessment deadline = FeasibilityCalculator.deadlineAssessment(
                extraHours, committed, available, project.getDeadline());
        BudgetAssessment budget = FeasibilityCalculator.budgetAssessment(project.getBudget(), extraHours);
        List<String> risks = FeasibilityCalculator.risks(
                currentWorkload, projectedWorkload, deadline, budget, skill, complexity);
        List<String> suggestions = FeasibilityCalculator.suggestions(
                map(recommendation), deadline, budget, projectedWorkload, project.getDeadline());
        if (suggestions.isEmpty()) {
            suggestions = new ArrayList<>(List.of("Confirm extra time and cost before starting the additional work."));
        }
        String deadlineRisk = deadline == DeadlineAssessment.UNREALISTIC ? "HIGH"
                : deadline == DeadlineAssessment.TIGHT ? "MEDIUM" : "LOW";
        String action = switch (recommendation) {
            case ACCEPT_ADDITIONAL_SCOPE -> "Accept the additional scope and create ScopeDNA V" + nextVersion(project);
            case NEGOTIATE_ADDITIONAL_SCOPE -> "Request additional time and cost before accepting this extra work.";
            case DECLINE_ADDITIONAL_SCOPE -> "Decline the additional work or propose it as a separate project.";
        };

        AnalysisResult result = new AnalysisResult();
        result.setProject(project);
        result.setAnalysisType(AnalysisType.ADDITIONAL_SCOPE);
        result.setEstimatedHours(extraHours);
        result.setFeasibilityScore(score);
        result.setRecommendation(map(recommendation));
        result.setCurrentWorkload(currentWorkload);
        result.setProjectedWorkload(projectedWorkload);
        result.setRisksJson(JsonUtil.toJson(risks));
        result.setSuggestionsJson(JsonUtil.toJson(suggestions));
        result.setSummary("Additional scope simulation for " + extraHours + " hours.");
        analysisResultRepository.save(result);

        return new AdditionalScopeImpactDto(
                extraHours,
                currentWorkload,
                projectedWorkload,
                deadlineRisk,
                recommendation,
                risks,
                suggestions,
                action
        );
    }

    public ClientRequestDto toDto(ClientRequest request) {
        return new ClientRequestDto(
                request.getId(),
                request.getMessage(),
                request.getAiClassification(),
                request.getFinalClassification(),
                request.getExplanation(),
                JsonUtil.toStringList(request.getDetectedScopeItems()),
                request.getRevisionNumber(),
                request.getEstimatedAdditionalHours(),
                request.getAdditionalScopeRecommendation(),
                request.getCurrentWorkload(),
                request.getProjectedWorkload(),
                JsonUtil.toStringList(request.getRisksJson()),
                JsonUtil.toStringList(request.getSuggestionsJson()),
                request.getSuggestedReply(),
                request.getSuggestedAction(),
                request.getCreatedAt()
        );
    }

    private AiClassification classify(Project project, ScopeVersion original, ScopeVersion current, String message) {
        String prompt = """
                Original ScopeDNA:
                %s

                Current ScopeDNA:
                %s

                Revision limit: %s
                Revisions used: %s
                Concept limit: %s
                Previous client requests:
                %s

                New client message:
                %s
                """.formatted(
                scopeDNAService.describe(original),
                scopeDNAService.describe(current),
                project.getRevisionLimit(),
                project.getRevisionsUsed(),
                project.getConceptLimit(),
                previousMessages(project),
                message
        );

        Optional<JsonNode> ai = geminiService.generateJson(SYSTEM, prompt);
        if (ai.isPresent()) {
            try {
                JsonNode node = ai.get();
                RequestClassification classification = parseClassification(node.path("classification").asText());
                List<String> items = new ArrayList<>();
                node.path("detectedScopeItems").forEach(item -> items.add(item.asText()));
                String explanation = node.path("explanation").asText("Classified against current ScopeDNA.");
                String whatChanged = node.path("whatChanged").asText("");
                boolean existed = node.path("existedInScope").asBoolean(false);
                if (!whatChanged.isBlank()) {
                    explanation += " What changed: " + whatChanged + " Existed in scope: " + existed + ".";
                }
                double hours = node.path("estimatedAdditionalHours").asDouble(
                        classification == RequestClassification.NEW_SCOPE ? 3 : 0);
                return new AiClassification(classification, explanation, items, hours);
            } catch (Exception ignored) {
                return heuristic(message, current);
            }
        }
        return heuristic(message, current);
    }

    AiClassification heuristic(String message, ScopeVersion current) {
        String lower = message.toLowerCase(Locale.ROOT);
        boolean vague = lower.matches(".*(make it better|nicer|improve it|more professional|i don't like it).*")
                && !lower.contains("color") && !lower.contains("font") && !lower.contains("size") && !lower.contains("bigger");
        if (vague || lower.trim().length() < 12) {
            return new AiClassification(
                    RequestClassification.CLARIFICATION_REQUIRED,
                    "The request is too vague to apply against ScopeDNA without clarification.",
                    List.of(),
                    0
            );
        }

        boolean extraDeliverable = containsAny(lower, "business card", "letterhead", "packaging", "website", "social media",
                "flyer", "brochure", "also design", "as well", "in addition", "another completely different", "new concept");
        int conceptLimit = current.getConceptLimit() == null ? Integer.MAX_VALUE : current.getConceptLimit();
        boolean extraConcept = containsAny(lower, "another concept", "different concept", "completely different", "new logo concept");
        if (extraDeliverable || (extraConcept && conceptLimit <= 2)) {
            List<String> items = new ArrayList<>();
            if (lower.contains("business card")) {
                items.add("Business card design");
            }
            if (items.isEmpty()) {
                items.add("Additional deliverable requested by client");
            }
            return new AiClassification(
                    RequestClassification.NEW_SCOPE,
                    "This request adds work that is not in the current ScopeDNA.",
                    items,
                    lower.contains("business card") ? 3 : 4
            );
        }

        return new AiClassification(
                RequestClassification.NORMAL_REVISION,
                "This is a refinement of an existing agreed deliverable rather than a new product.",
                List.of(),
                0
        );
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private RequestClassification parseClassification(String value) {
        try {
            return RequestClassification.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return RequestClassification.CLARIFICATION_REQUIRED;
        }
    }

    private String previousMessages(Project project) {
        if (project.getClientRequests() == null || project.getClientRequests().isEmpty()) {
            return "(none)";
        }
        StringBuilder builder = new StringBuilder();
        project.getClientRequests().forEach(request ->
                builder.append("- [").append(request.getFinalClassification()).append("] ")
                        .append(request.getMessage()).append('\n'));
        return builder.toString();
    }

    private FeasibilityRecommendation map(AdditionalScopeRecommendation recommendation) {
        return switch (recommendation) {
            case ACCEPT_ADDITIONAL_SCOPE -> FeasibilityRecommendation.ACCEPT;
            case NEGOTIATE_ADDITIONAL_SCOPE -> FeasibilityRecommendation.NEGOTIATE;
            case DECLINE_ADDITIONAL_SCOPE -> FeasibilityRecommendation.REJECT;
        };
    }

    private int nextVersion(Project project) {
        return project.getScopeVersions().stream()
                .mapToInt(ScopeVersion::getVersionNumber)
                .max()
                .orElse(1) + 1;
    }

    record AiClassification(
            RequestClassification classification,
            String explanation,
            List<String> detectedScopeItems,
            double estimatedAdditionalHours
    ) {
    }
}
