package com.scopilot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.scopilot.dto.AnalysisDtos.BriefAnalysisResponse;
import com.scopilot.dto.AnalysisDtos.FeasibilityResponse;
import com.scopilot.entity.AnalysisResult;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.Project;
import com.scopilot.entity.enums.AnalysisType;
import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.SkillLevel;
import com.scopilot.repository.AnalysisResultRepository;
import com.scopilot.service.ai.GeminiService;
import com.scopilot.util.JsonUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class BriefAnalysisService {

    private static final String SYSTEM = """
            You extract structured freelance project information from a client brief.
            Return JSON only with this exact shape:
            {
              "requirements": ["string"],
              "deliverables": ["string"],
              "missingInformation": ["string"],
              "complexity": "LOW" | "MEDIUM" | "HIGH",
              "estimatedHours": number,
              "budgetAssessment": "GENEROUS" | "REASONABLE" | "LOW" | "VERY_LOW",
              "deadlineAssessment": "FEASIBLE" | "TIGHT" | "UNREALISTIC",
              "summary": "string"
            }
            Rules:
            - estimatedHours must be a realistic number of working hours, not days.
            - missingInformation should list important unknowns (brand guidelines, dimensions, target audience, etc.).
            - Do not invent client facts that are not in the brief.
            - Keep lists concise.
            """;

    private final GeminiService geminiService;
    private final DigitalTwinService digitalTwinService;
    private final AnalysisResultRepository analysisResultRepository;

    public BriefAnalysisService(
            GeminiService geminiService,
            DigitalTwinService digitalTwinService,
            AnalysisResultRepository analysisResultRepository
    ) {
        this.geminiService = geminiService;
        this.digitalTwinService = digitalTwinService;
        this.analysisResultRepository = analysisResultRepository;
    }

    public BriefAnalysisResponse analyzeAndStore(Project project, Freelancer freelancer) {
        ExtractedBrief extracted = extract(project);
        double factor = digitalTwinService.historicalAdjustmentFactor(freelancer, project.getServiceType());
        double adjustedHours = digitalTwinService.applyHistory(extracted.estimatedHours(), factor);

        double committed = digitalTwinService.committedHours(freelancer);
        BudgetAssessment budget = FeasibilityCalculator.budgetAssessment(project.getBudget(), adjustedHours);
        DeadlineAssessment deadline = FeasibilityCalculator.deadlineAssessment(
                adjustedHours, committed, freelancer.getAvailableHoursPerWeek(), project.getDeadline());

        BriefAnalysisResponse response = new BriefAnalysisResponse(
                extracted.requirements(),
                extracted.deliverables(),
                extracted.missingInformation(),
                extracted.complexity(),
                extracted.estimatedHours(),
                adjustedHours,
                factor,
                budget,
                deadline,
                extracted.summary(),
                extracted.aiUsed(),
                extracted.warning()
        );

        AnalysisResult result = new AnalysisResult();
        result.setProject(project);
        result.setAnalysisType(AnalysisType.BRIEF);
        result.setRequirementsJson(JsonUtil.toJson(response.requirements()));
        result.setDeliverablesJson(JsonUtil.toJson(response.deliverables()));
        result.setMissingInformationJson(JsonUtil.toJson(response.missingInformation()));
        result.setComplexity(response.complexity());
        result.setEstimatedHours(adjustedHours);
        result.setBudgetAssessment(budget);
        result.setDeadlineAssessment(deadline);
        result.setSummary(response.summary());
        result.setAiUsed(response.aiUsed());
        result.setWarning(response.warning());
        analysisResultRepository.save(result);

        project.setComplexity(response.complexity());
        project.setEstimatedHours(adjustedHours);
        project.setBudgetAssessment(budget);
        project.setDeadlineAssessment(deadline);
        return response;
    }

    public FeasibilityResponse evaluateFeasibility(Project project, Freelancer freelancer) {
        double estimated = project.getEstimatedHours() == null ? 4 : project.getEstimatedHours();
        double committed = digitalTwinService.committedHours(freelancer);
        double available = freelancer.getAvailableHoursPerWeek();
        SkillLevel skill = digitalTwinService.matchingSkill(freelancer, project.getServiceType());
        Complexity complexity = project.getComplexity() == null ? Complexity.MEDIUM : project.getComplexity();

        int workloadScore = FeasibilityCalculator.workloadCapacityScore(committed + estimated, available);
        int deadlineScore = FeasibilityCalculator.deadlineScore(estimated, committed, available, project.getDeadline());
        int skillScore = FeasibilityCalculator.skillMatchScore(skill);
        int budgetScore = FeasibilityCalculator.budgetScore(project.getBudget(), estimated);
        int complexityScore = FeasibilityCalculator.complexityScore(complexity, skill);
        int score = FeasibilityCalculator.score(committed, estimated, available, project.getDeadline(), skill, project.getBudget(), complexity);
        FeasibilityRecommendation recommendation = FeasibilityCalculator.recommendation(score);

        double currentWorkload = FeasibilityCalculator.workloadPercent(committed, available);
        double projectedWorkload = FeasibilityCalculator.workloadPercent(committed + estimated, available);
        BudgetAssessment budget = FeasibilityCalculator.budgetAssessment(project.getBudget(), estimated);
        DeadlineAssessment deadline = FeasibilityCalculator.deadlineAssessment(estimated, committed, available, project.getDeadline());

        List<String> risks = FeasibilityCalculator.risks(currentWorkload, projectedWorkload, deadline, budget, skill, complexity);
        List<String> suggestions = FeasibilityCalculator.suggestions(recommendation, deadline, budget, projectedWorkload, project.getDeadline());
        List<String> reasons = FeasibilityCalculator.reasons(score, workloadScore, deadlineScore, skillScore, budgetScore, complexityScore);

        FeasibilityResponse response = new FeasibilityResponse(
                score,
                recommendation,
                currentWorkload,
                projectedWorkload,
                estimated,
                FeasibilityCalculator.round(committed),
                available,
                risks,
                suggestions,
                reasons
        );

        AnalysisResult result = new AnalysisResult();
        result.setProject(project);
        result.setAnalysisType(AnalysisType.FEASIBILITY);
        result.setEstimatedHours(estimated);
        result.setFeasibilityScore(score);
        result.setRecommendation(recommendation);
        result.setCurrentWorkload(currentWorkload);
        result.setProjectedWorkload(projectedWorkload);
        result.setRisksJson(JsonUtil.toJson(risks));
        result.setSuggestionsJson(JsonUtil.toJson(suggestions));
        result.setSummary(String.join(" | ", reasons));
        result.setAiUsed(false);
        analysisResultRepository.save(result);

        project.setFeasibilityScore(score);
        project.setFeasibilityRecommendation(recommendation);
        return response;
    }

    private ExtractedBrief extract(Project project) {
        String prompt = """
                Project title: %s
                Client: %s
                Service type: %s
                Budget: %s
                Deadline: %s
                Revision limit: %s
                Concept limit: %s
                Expected deliverables: %s
                Notes: %s

                Client brief:
                %s
                """.formatted(
                project.getTitle(),
                project.getClientName(),
                project.getServiceType(),
                project.getBudget(),
                project.getDeadline(),
                project.getRevisionLimit(),
                project.getConceptLimit(),
                project.getExpectedDeliverables(),
                project.getNotes(),
                project.getOriginalBrief()
        );

        Optional<JsonNode> ai = geminiService.generateJson(SYSTEM, prompt);
        if (ai.isPresent()) {
            try {
                return fromJson(ai.get(), true, null);
            } catch (Exception ignored) {
                ExtractedBrief fallback = heuristic(project);
                return new ExtractedBrief(
                        fallback.requirements(),
                        fallback.deliverables(),
                        fallback.missingInformation(),
                        fallback.complexity(),
                        fallback.estimatedHours(),
                        fallback.budgetAssessment(),
                        fallback.deadlineAssessment(),
                        fallback.summary(),
                        false,
                        "Gemini returned invalid JSON. A heuristic extraction was used instead."
                );
            }
        }
        ExtractedBrief fallback = heuristic(project);
        String warning = geminiService.isConfigured()
                ? "Gemini was unavailable. A heuristic extraction was used so the workflow can continue."
                : "GEMINI_API_KEY is not configured. A heuristic extraction was used so the workflow can continue.";
        return new ExtractedBrief(
                fallback.requirements(),
                fallback.deliverables(),
                fallback.missingInformation(),
                fallback.complexity(),
                fallback.estimatedHours(),
                fallback.budgetAssessment(),
                fallback.deadlineAssessment(),
                fallback.summary(),
                false,
                warning
        );
    }

    private ExtractedBrief fromJson(JsonNode node, boolean aiUsed, String warning) {
        List<String> requirements = readList(node, "requirements");
        List<String> deliverables = readList(node, "deliverables");
        List<String> missing = readList(node, "missingInformation");
        Complexity complexity = parseComplexity(node.path("complexity").asText("MEDIUM"));
        double hours = node.path("estimatedHours").asDouble(6);
        hours = Math.max(1, Math.min(80, hours));
        BudgetAssessment budget = parseBudget(node.path("budgetAssessment").asText("REASONABLE"));
        DeadlineAssessment deadline = parseDeadline(node.path("deadlineAssessment").asText("FEASIBLE"));
        String summary = node.path("summary").asText("Brief analyzed.");
        return new ExtractedBrief(requirements, deliverables, missing, complexity, hours, budget, deadline, summary, aiUsed, warning);
    }

    ExtractedBrief heuristic(Project project) {
        String brief = (project.getOriginalBrief() == null ? "" : project.getOriginalBrief())
                + " " + (project.getExpectedDeliverables() == null ? "" : project.getExpectedDeliverables())
                + " " + (project.getNotes() == null ? "" : project.getNotes());
        String lower = brief.toLowerCase(Locale.ROOT);

        List<String> requirements = new ArrayList<>();
        if (lower.contains("minimal")) {
            requirements.add("Minimalist visual style");
        }
        if (lower.contains("black") && lower.contains("gold")) {
            requirements.add("Black and gold color theme");
        }
        if (lower.contains("wordmark") || lower.contains("icon")) {
            requirements.add("Wordmark and icon");
        }
        if (lower.contains("cafe") || lower.contains("coffee")) {
            requirements.add("Cafe / coffee brand identity");
        }
        if (requirements.isEmpty()) {
            String snippet = project.getOriginalBrief() == null ? project.getTitle() : project.getOriginalBrief();
            requirements.add(snippet.length() > 180 ? snippet.substring(0, 180) + "…" : snippet);
        }

        List<String> deliverables = new ArrayList<>();
        for (String format : List.of("PNG", "JPG", "JPEG", "SVG", "PDF", "WEBP")) {
            if (lower.contains(format.toLowerCase(Locale.ROOT))
                    || (project.getExpectedDeliverables() != null
                    && project.getExpectedDeliverables().toUpperCase(Locale.ROOT).contains(format))) {
                deliverables.add(format.equals("JPEG") ? "JPG" : format);
            }
        }
        if (project.getExpectedDeliverables() != null && !project.getExpectedDeliverables().isBlank()) {
            for (String part : project.getExpectedDeliverables().split("[,\\n]")) {
                String value = part.trim();
                if (!value.isBlank() && deliverables.stream().noneMatch(d -> d.equalsIgnoreCase(value))) {
                    deliverables.add(value);
                }
            }
        }
        if (deliverables.isEmpty()) {
            deliverables.add("Final design files");
        }

        List<String> missing = new ArrayList<>();
        if (!lower.contains("font") && !lower.contains("typeface")) {
            missing.add("Preferred fonts / typeface");
        }
        if (!lower.contains("audience") && !lower.contains("target")) {
            missing.add("Target audience");
        }
        if (!lower.contains("size") && !lower.contains("dimension")) {
            missing.add("Required dimensions or usage sizes");
        }

        Complexity complexity = Complexity.MEDIUM;
        if (lower.contains("brand system") || lower.contains("website") || lower.contains("full identity")) {
            complexity = Complexity.HIGH;
        } else if (lower.contains("icon only") || lower.contains("simple") || lower.contains("minimal")) {
            complexity = Complexity.LOW;
        }

        double hours = switch (project.getServiceType()) {
            case LOGO_DESIGN -> complexity == Complexity.HIGH ? 10 : complexity == Complexity.LOW ? 5 : 6;
            case GRAPHIC_DESIGN -> 8;
            case WEB_DEVELOPMENT -> 16;
            case UI_UX_DESIGN -> 12;
            case OTHER -> 8;
        };

        String summary = "Extracted core requirements and deliverables from the client brief for " + project.getTitle() + ".";
        return new ExtractedBrief(
                requirements,
                deliverables.stream().distinct().toList(),
                missing,
                complexity,
                hours,
                BudgetAssessment.REASONABLE,
                DeadlineAssessment.FEASIBLE,
                summary,
                false,
                null
        );
    }

    private List<String> readList(JsonNode node, String field) {
        List<String> values = new ArrayList<>();
        JsonNode array = node.path(field);
        if (array.isArray()) {
            array.forEach(item -> {
                if (!item.asText().isBlank()) {
                    values.add(item.asText());
                }
            });
        }
        return values;
    }

    private Complexity parseComplexity(String value) {
        try {
            return Complexity.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return Complexity.MEDIUM;
        }
    }

    private BudgetAssessment parseBudget(String value) {
        try {
            return BudgetAssessment.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return BudgetAssessment.REASONABLE;
        }
    }

    private DeadlineAssessment parseDeadline(String value) {
        try {
            return DeadlineAssessment.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return DeadlineAssessment.FEASIBLE;
        }
    }

    record ExtractedBrief(
            List<String> requirements,
            List<String> deliverables,
            List<String> missingInformation,
            Complexity complexity,
            double estimatedHours,
            BudgetAssessment budgetAssessment,
            DeadlineAssessment deadlineAssessment,
            String summary,
            boolean aiUsed,
            String warning
    ) {
    }
}
