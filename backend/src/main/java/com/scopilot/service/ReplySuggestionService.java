package com.scopilot.service;

import com.scopilot.entity.enums.RequestClassification;
import com.scopilot.service.ai.GeminiService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ReplySuggestionService {

    private static final String SYSTEM = """
            You write a short professional freelance client reply.
            Return JSON only:
            { "reply": "string" }
            Rules:
            - Do not send or claim the message was sent.
            - Keep it polite, clear, and 2-4 sentences.
            - Do not use emojis.
            """;

    private final GeminiService geminiService;

    public ReplySuggestionService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public String suggest(
            RequestClassification classification,
            String clientMessage,
            String explanation,
            String projectTitle
    ) {
        String prompt = """
                Project: %s
                Classification: %s
                Explanation: %s
                Client message: %s
                """.formatted(projectTitle, classification, explanation, clientMessage);

        Optional<String> ai = geminiService.generateJson(SYSTEM, prompt)
                .map(node -> node.path("reply").asText(null))
                .filter(value -> value != null && !value.isBlank());
        return ai.orElseGet(() -> fallback(classification));
    }

    public String fallback(RequestClassification classification) {
        if (classification == null) {
            return "Thank you for the message. I will review this against the agreed project scope and follow up shortly.";
        }
        return switch (classification) {
            case NORMAL_REVISION ->
                    "Sure, I can make that adjustment as part of the current revision.";
            case NEW_SCOPE ->
                    "This looks like an additional deliverable outside the originally agreed package. I can add it to the project with an adjusted delivery time and additional cost.";
            case REVISION_LIMIT_EXCEEDED ->
                    "The agreed revision limit has been completed. I can continue with this additional revision as extra work.";
            case CLARIFICATION_REQUIRED ->
                    "Could you please clarify what specific changes you would like to see?";
        };
    }
}
